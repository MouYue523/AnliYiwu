package com.anli.yiwu.service;

import com.anli.yiwu.common.BizException;
import com.anli.yiwu.dto.GoodsDtos;
import com.anli.yiwu.dto.OrderDtos;
import com.anli.yiwu.entity.Goods;
import com.anli.yiwu.entity.Review;
import com.anli.yiwu.entity.TradeOrder;
import com.anli.yiwu.entity.User;
import com.anli.yiwu.mapper.GoodsMapper;
import com.anli.yiwu.mapper.ReviewMapper;
import com.anli.yiwu.mapper.TradeOrderMapper;
import com.anli.yiwu.mapper.UserMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

/**
 * 订单状态机：
 * PENDING_PAYMENT --(买家支付)--> PAID --(卖家发货)--> SHIPPED --(买家确认收货)--> COMPLETED
 * PENDING_PAYMENT / PAID --(买家或卖家取消)--> CANCELLED（归还库存，PAID 状态视为模拟退款）
 */
@Service
@RequiredArgsConstructor
public class OrderService {

    private static final DateTimeFormatter NO_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final TradeOrderMapper orderMapper;
    private final GoodsMapper goodsMapper;
    private final UserMapper userMapper;
    private final ReviewMapper reviewMapper;
    private final GoodsService goodsService;

    @Transactional
    public OrderDtos.OrderVO create(Long uid, OrderDtos.CreateOrderReq req) {
        Goods g = goodsMapper.selectById(req.goodsId());
        if (g == null) {
            throw new BizException(404, "商品不存在或已被删除");
        }
        if (g.getSellerId().equals(uid)) {
            throw new BizException("不能购买自己发布的商品");
        }
        if (!"ON_SALE".equals(g.getStatus())) {
            throw new BizException("商品已被订购、售出或下架");
        }
        // 原子扣减库存：仅当仍在售且库存大于 0 时成功，避免并发超卖
        int updated = goodsMapper.update(null, new UpdateWrapper<Goods>()
                .eq("id", g.getId()).eq("status", "ON_SALE").gt("stock", 0)
                .setSql("stock = stock - 1, status = if(stock = 0, 'RESERVED', status)"));
        if (updated == 0) {
            throw new BizException("手慢了，商品已被抢购或已下架");
        }
        TradeOrder o = new TradeOrder();
        o.setOrderNo(LocalDateTime.now().format(NO_FMT)
                + String.format("%04d", ThreadLocalRandom.current().nextInt(10000)));
        o.setGoodsId(g.getId());
        o.setBuyerId(uid);
        o.setSellerId(g.getSellerId());
        o.setAmount(g.getPrice());
        o.setCampus(g.getCampus());
        o.setPickupLocation(req.pickupLocation().trim());
        o.setRemark(req.remark() == null ? null : req.remark().trim());
        o.setStatus("PENDING_PAYMENT");
        o.setCreatedAt(LocalDateTime.now());
        o.setUpdatedAt(LocalDateTime.now());
        orderMapper.insert(o);
        goodsService.evictHotCache();
        return toVO(o);
    }

    @Transactional
    public OrderDtos.OrderVO pay(Long uid, Long id) {
        TradeOrder o = requireOrder(id);
        if (!o.getBuyerId().equals(uid)) {
            throw new BizException(403, "只有买家可以支付订单");
        }
        requireStatus(o, "PENDING_PAYMENT", "支付");
        o.setStatus("PAID");
        o.setPaidAt(LocalDateTime.now());
        o.setUpdatedAt(LocalDateTime.now());
        orderMapper.updateById(o);
        return toVO(o);
    }

    @Transactional
    public OrderDtos.OrderVO ship(Long uid, Long id) {
        TradeOrder o = requireOrder(id);
        if (!o.getSellerId().equals(uid)) {
            throw new BizException(403, "只有卖家可以发货");
        }
        requireStatus(o, "PAID", "发货");
        o.setStatus("SHIPPED");
        o.setShippedAt(LocalDateTime.now());
        o.setUpdatedAt(LocalDateTime.now());
        orderMapper.updateById(o);
        return toVO(o);
    }

    @Transactional
    public OrderDtos.OrderVO confirm(Long uid, Long id) {
        TradeOrder o = requireOrder(id);
        if (!o.getBuyerId().equals(uid)) {
            throw new BizException(403, "只有买家可以确认收货");
        }
        requireStatus(o, "SHIPPED", "确认收货");
        o.setStatus("COMPLETED");
        o.setCompletedAt(LocalDateTime.now());
        o.setUpdatedAt(LocalDateTime.now());
        orderMapper.updateById(o);
        goodsMapper.update(null, new UpdateWrapper<Goods>().eq("id", o.getGoodsId()).set("status", "SOLD"));
        goodsService.evictHotCache();
        return toVO(o);
    }

    @Transactional
    public OrderDtos.OrderVO cancel(Long uid, Long id) {
        TradeOrder o = requireOrder(id);
        if (!o.getBuyerId().equals(uid) && !o.getSellerId().equals(uid)) {
            throw new BizException(403, "无权操作该订单");
        }
        if (!"PENDING_PAYMENT".equals(o.getStatus()) && !"PAID".equals(o.getStatus())) {
            throw new BizException("当前订单状态不允许取消");
        }
        o.setStatus("CANCELLED");
        o.setCancelledAt(LocalDateTime.now());
        o.setUpdatedAt(LocalDateTime.now());
        orderMapper.updateById(o);
        // 归还库存并恢复在售状态
        goodsMapper.update(null, new UpdateWrapper<Goods>().eq("id", o.getGoodsId())
                .setSql("stock = stock + 1, status = if(status = 'RESERVED', 'ON_SALE', status)"));
        goodsService.evictHotCache();
        return toVO(o);
    }

    public List<OrderDtos.OrderVO> list(Long uid, String role, String status) {
        LambdaQueryWrapper<TradeOrder> qw = new LambdaQueryWrapper<>();
        if ("buyer".equals(role)) {
            qw.eq(TradeOrder::getBuyerId, uid);
        } else if ("seller".equals(role)) {
            qw.eq(TradeOrder::getSellerId, uid);
        } else {
            qw.and(w -> w.eq(TradeOrder::getBuyerId, uid).or().eq(TradeOrder::getSellerId, uid));
        }
        if (status != null && !status.isBlank()) {
            qw.eq(TradeOrder::getStatus, status);
        }
        qw.orderByDesc(TradeOrder::getCreatedAt);
        return orderMapper.selectList(qw).stream().map(this::toVO).collect(Collectors.toList());
    }

    public OrderDtos.OrderVO detail(Long uid, Long id) {
        TradeOrder o = requireOrder(id);
        if (!o.getBuyerId().equals(uid) && !o.getSellerId().equals(uid)) {
            throw new BizException(403, "无权查看该订单");
        }
        return toVO(o);
    }

    @Transactional
    public GoodsDtos.ReviewVO review(Long uid, Long orderId, OrderDtos.ReviewReq req) {
        TradeOrder o = requireOrder(orderId);
        if (!o.getBuyerId().equals(uid)) {
            throw new BizException(403, "只有买家可以评价");
        }
        if (!"COMPLETED".equals(o.getStatus())) {
            throw new BizException("订单完成后才能评价");
        }
        long exists = reviewMapper.selectCount(new LambdaQueryWrapper<Review>().eq(Review::getOrderId, orderId));
        if (exists > 0) {
            throw new BizException("该订单已评价过了");
        }
        Review r = new Review();
        r.setOrderId(orderId);
        r.setGoodsId(o.getGoodsId());
        r.setReviewerId(uid);
        r.setRevieweeId(o.getSellerId());
        r.setRating(req.rating());
        r.setContent(req.content() == null ? null : req.content().trim());
        r.setCreatedAt(LocalDateTime.now());
        reviewMapper.insert(r);
        // 每次评价按 好评 +1、中评 0、差评 -1 调整卖家信用分，范围 0-150
        User seller = userMapper.selectById(o.getSellerId());
        if (seller != null) {
            int score = (seller.getCreditScore() == null ? 100 : seller.getCreditScore()) + (req.rating() - 3);
            seller.setCreditScore(Math.max(0, Math.min(150, score)));
            seller.setUpdatedAt(LocalDateTime.now());
            userMapper.updateById(seller);
        }
        return goodsService.toReviewVO(r);
    }

    private TradeOrder requireOrder(Long id) {
        TradeOrder o = orderMapper.selectById(id);
        if (o == null) {
            throw new BizException(404, "订单不存在");
        }
        return o;
    }

    private void requireStatus(TradeOrder o, String expected, String action) {
        if (!expected.equals(o.getStatus())) {
            throw new BizException("当前订单状态不允许" + action);
        }
    }

    private OrderDtos.OrderVO toVO(TradeOrder o) {
        Goods g = goodsMapper.selectById(o.getGoodsId());
        User buyer = userMapper.selectById(o.getBuyerId());
        User seller = userMapper.selectById(o.getSellerId());
        boolean reviewed = reviewMapper.selectCount(new LambdaQueryWrapper<Review>().eq(Review::getOrderId, o.getId())) > 0;
        return new OrderDtos.OrderVO(
                o.getId(), o.getOrderNo(), o.getGoodsId(),
                g != null ? g.getTitle() : "商品已删除",
                g != null ? g.getCoverUrl() : null,
                o.getBuyerId(), buyer != null ? buyer.getUsername() : "已注销用户",
                o.getSellerId(), seller != null ? seller.getUsername() : "已注销用户",
                o.getAmount(), o.getCampus(), o.getPickupLocation(), o.getRemark(), o.getStatus(),
                fmt(o.getPaidAt()), fmt(o.getShippedAt()), fmt(o.getCompletedAt()),
                fmt(o.getCancelledAt()), fmt(o.getCreatedAt()), reviewed);
    }

    private String fmt(LocalDateTime t) {
        return t == null ? null : t.format(AuthService.DATE_FMT);
    }
}
