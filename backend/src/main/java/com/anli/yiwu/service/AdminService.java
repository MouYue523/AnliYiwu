package com.anli.yiwu.service;

import com.anli.yiwu.common.BizException;
import com.anli.yiwu.common.PageResult;
import com.anli.yiwu.dto.AdminDtos;
import com.anli.yiwu.dto.AuthDtos;
import com.anli.yiwu.dto.GoodsDtos;
import com.anli.yiwu.entity.Carousel;
import com.anli.yiwu.entity.Category;
import com.anli.yiwu.entity.Goods;
import com.anli.yiwu.entity.Report;
import com.anli.yiwu.entity.TradeOrder;
import com.anli.yiwu.entity.User;
import com.anli.yiwu.mapper.CarouselMapper;
import com.anli.yiwu.mapper.CategoryMapper;
import com.anli.yiwu.mapper.GoodsMapper;
import com.anli.yiwu.mapper.ReportMapper;
import com.anli.yiwu.mapper.TradeOrderMapper;
import com.anli.yiwu.mapper.UserMapper;
import com.anli.yiwu.mapper.WantedMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminService {

    private static final Set<String> GOODS_STATUSES = Set.of("ON_SALE", "OFF_SHELF", "BLOCKED");

    private final UserMapper userMapper;
    private final GoodsMapper goodsMapper;
    private final TradeOrderMapper orderMapper;
    private final WantedMapper wantedMapper;
    private final ReportMapper reportMapper;
    private final CategoryMapper categoryMapper;
    private final CarouselMapper carouselMapper;
    private final AuthService authService;
    private final GoodsService goodsService;

    public AdminDtos.StatsVO stats() {
        long userCount = userMapper.selectCount(null);
        long goodsCount = goodsMapper.selectCount(null);
        long orderCount = orderMapper.selectCount(null);
        long wantedCount = wantedMapper.selectCount(null);
        long pendingReportCount = reportMapper.selectCount(new LambdaQueryWrapper<Report>().eq(Report::getStatus, "PENDING"));

        Map<String, Long> orderStatus = new LinkedHashMap<>();
        for (String s : List.of("PENDING_PAYMENT", "PAID", "SHIPPED", "COMPLETED", "CANCELLED")) {
            orderStatus.put(s, 0L);
        }
        List<Map<String, Object>> rows = orderMapper.selectMaps(
                new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<TradeOrder>()
                        .select("status", "count(*) as cnt").groupBy("status"));
        for (Map<String, Object> row : rows) {
            Object status = row.get("status");
            Object cnt = row.get("cnt");
            if (status != null && cnt instanceof Number n) {
                orderStatus.put(status.toString(), n.longValue());
            }
        }

        List<Map<String, Object>> categoryGoods = new ArrayList<>();
        for (Category c : categoryMapper.selectList(new LambdaQueryWrapper<Category>().orderByAsc(Category::getSort))) {
            long count = goodsMapper.selectCount(new LambdaQueryWrapper<Goods>().eq(Goods::getCategoryId, c.getId()));
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", c.getName());
            item.put("value", count);
            categoryGoods.add(item);
        }
        return new AdminDtos.StatsVO(userCount, goodsCount, orderCount, wantedCount, pendingReportCount,
                orderStatus, categoryGoods);
    }

    public PageResult<AuthDtos.UserVO> users(int page, int size, String keyword) {
        LambdaQueryWrapper<User> qw = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            String k = keyword.trim();
            qw.and(w -> w.like(User::getUsername, k).or().like(User::getPhone, k)
                    .or().like(User::getStudentNo, k).or().like(User::getCollege, k));
        }
        qw.orderByDesc(User::getCreatedAt);
        Page<User> p = userMapper.selectPage(new Page<>(Math.max(1, page), Math.min(50, Math.max(1, size))), qw);
        List<AuthDtos.UserVO> list = p.getRecords().stream().map(authService::toVO).collect(Collectors.toList());
        return new PageResult<>(list, p.getTotal(), p.getCurrent(), p.getSize());
    }

    public void updateUserStatus(Long id, Integer status) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BizException(404, "用户不存在");
        }
        if ("ADMIN".equals(user.getRole())) {
            throw new BizException("不能禁用管理员账号");
        }
        user.setStatus(status != null && status == 0 ? 0 : 1);
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(user);
    }

    public PageResult<GoodsDtos.GoodsVO> goods(int page, int size, String status, String keyword) {
        LambdaQueryWrapper<Goods> qw = new LambdaQueryWrapper<>();
        if (status != null && !status.isBlank()) {
            qw.eq(Goods::getStatus, status);
        }
        if (keyword != null && !keyword.isBlank()) {
            qw.like(Goods::getTitle, keyword.trim());
        }
        qw.orderByDesc(Goods::getCreatedAt);
        Page<Goods> p = goodsMapper.selectPage(new Page<>(Math.max(1, page), Math.min(50, Math.max(1, size))), qw);
        List<GoodsDtos.GoodsVO> list = p.getRecords().stream()
                .map(g -> goodsService.toVO(g, false)).collect(Collectors.toList());
        return new PageResult<>(list, p.getTotal(), p.getCurrent(), p.getSize());
    }

    public void updateGoodsStatus(Long id, String status) {
        if (!GOODS_STATUSES.contains(status)) {
            throw new BizException("不支持的商品状态");
        }
        Goods g = goodsMapper.selectById(id);
        if (g == null) {
            throw new BizException(404, "商品不存在");
        }
        g.setStatus(status);
        g.setUpdatedAt(LocalDateTime.now());
        goodsMapper.updateById(g);
        goodsService.evictHotCache();
    }

    public PageResult<AdminDtos.ReportVO> reports(int page, int size, String status) {
        LambdaQueryWrapper<Report> qw = new LambdaQueryWrapper<>();
        if (status != null && !status.isBlank()) {
            qw.eq(Report::getStatus, status);
        }
        qw.orderByDesc(Report::getCreatedAt);
        Page<Report> p = reportMapper.selectPage(new Page<>(Math.max(1, page), Math.min(50, Math.max(1, size))), qw);
        List<AdminDtos.ReportVO> list = p.getRecords().stream().map(this::toReportVO).collect(Collectors.toList());
        return new PageResult<>(list, p.getTotal(), p.getCurrent(), p.getSize());
    }

    @Transactional
    public void handleReport(Long adminId, Long id, AdminDtos.HandleReportReq req) {
        Report r = reportMapper.selectById(id);
        if (r == null) {
            throw new BizException(404, "举报记录不存在");
        }
        if (!"PENDING".equals(r.getStatus())) {
            throw new BizException("该举报已处理");
        }
        boolean accept = "ACCEPT".equalsIgnoreCase(req.action());
        r.setStatus(accept ? "ACCEPTED" : "REJECTED");
        r.setHandlerId(adminId);
        r.setHandleNote(req.note() == null ? null : req.note().trim());
        r.setHandledAt(LocalDateTime.now());
        reportMapper.updateById(r);
        if (accept) {
            Goods g = goodsMapper.selectById(r.getGoodsId());
            if (g != null) {
                g.setStatus("BLOCKED");
                g.setUpdatedAt(LocalDateTime.now());
                goodsMapper.updateById(g);
                goodsService.evictHotCache();
            }
        }
    }

    public List<Carousel> listCarousel() {
        return carouselMapper.selectList(new LambdaQueryWrapper<Carousel>()
                .orderByAsc(Carousel::getSort).orderByDesc(Carousel::getId));
    }

    public Long addCarousel(AdminDtos.CarouselReq req) {
        Carousel c = new Carousel();
        c.setTitle(req.title().trim());
        c.setImageUrl(req.imageUrl().trim());
        c.setLinkUrl(req.linkUrl());
        c.setSort(req.sort() == null ? 0 : req.sort());
        c.setStatus(req.status() == null ? 1 : req.status());
        c.setCreatedAt(LocalDateTime.now());
        carouselMapper.insert(c);
        return c.getId();
    }

    public void updateCarousel(Long id, AdminDtos.CarouselReq req) {
        Carousel c = carouselMapper.selectById(id);
        if (c == null) {
            throw new BizException(404, "轮播图不存在");
        }
        c.setTitle(req.title().trim());
        c.setImageUrl(req.imageUrl().trim());
        c.setLinkUrl(req.linkUrl());
        if (req.sort() != null) {
            c.setSort(req.sort());
        }
        if (req.status() != null) {
            c.setStatus(req.status());
        }
        carouselMapper.updateById(c);
    }

    public void deleteCarousel(Long id) {
        if (carouselMapper.selectById(id) == null) {
            throw new BizException(404, "轮播图不存在");
        }
        carouselMapper.deleteById(id);
    }

    private AdminDtos.ReportVO toReportVO(Report r) {
        Goods g = goodsMapper.selectById(r.getGoodsId());
        User reporter = userMapper.selectById(r.getReporterId());
        return new AdminDtos.ReportVO(
                r.getId(), r.getGoodsId(),
                g != null ? g.getTitle() : "商品已删除",
                g != null ? g.getCoverUrl() : null,
                r.getReporterId(), reporter != null ? reporter.getUsername() : "已注销用户",
                r.getReason(), r.getDetail(), r.getStatus(), r.getHandleNote(),
                r.getCreatedAt() == null ? null : r.getCreatedAt().format(AuthService.DATE_FMT),
                r.getHandledAt() == null ? null : r.getHandledAt().format(AuthService.DATE_FMT));
    }
}
