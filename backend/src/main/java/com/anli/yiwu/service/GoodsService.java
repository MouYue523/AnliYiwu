package com.anli.yiwu.service;

import com.anli.yiwu.common.BizException;
import com.anli.yiwu.common.PageResult;
import com.anli.yiwu.dto.AuthDtos;
import com.anli.yiwu.dto.GoodsDtos;
import com.anli.yiwu.entity.Category;
import com.anli.yiwu.entity.Favorite;
import com.anli.yiwu.entity.Goods;
import com.anli.yiwu.entity.GoodsComment;
import com.anli.yiwu.entity.Report;
import com.anli.yiwu.entity.Review;
import com.anli.yiwu.entity.User;
import com.anli.yiwu.mapper.CategoryMapper;
import com.anli.yiwu.mapper.FavoriteMapper;
import com.anli.yiwu.mapper.GoodsCommentMapper;
import com.anli.yiwu.mapper.GoodsMapper;
import com.anli.yiwu.mapper.ReportMapper;
import com.anli.yiwu.mapper.ReviewMapper;
import com.anli.yiwu.mapper.UserMapper;
import com.anli.yiwu.security.SecurityUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class GoodsService {

    private static final String HOT_KEY = "anli:goods:hot:";

    private final GoodsMapper goodsMapper;
    private final CategoryMapper categoryMapper;
    private final UserMapper userMapper;
    private final FavoriteMapper favoriteMapper;
    private final GoodsCommentMapper commentMapper;
    private final ReviewMapper reviewMapper;
    private final ReportMapper reportMapper;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public PageResult<GoodsDtos.GoodsVO> page(int page, int size, String keyword, Long categoryId, String campus, String sort) {
        LambdaQueryWrapper<Goods> qw = new LambdaQueryWrapper<Goods>().eq(Goods::getStatus, "ON_SALE");
        if (categoryId != null) {
            qw.eq(Goods::getCategoryId, categoryId);
        }
        if (campus != null && !campus.isBlank()) {
            qw.eq(Goods::getCampus, campus);
        }
        if (keyword != null && !keyword.isBlank()) {
            qw.and(w -> w.like(Goods::getTitle, keyword.trim()).or().like(Goods::getDescription, keyword.trim()));
        }
        switch (sort == null ? "latest" : sort) {
            case "hot" -> qw.orderByDesc(Goods::getViewCount);
            case "priceAsc" -> qw.orderByAsc(Goods::getPrice);
            case "priceDesc" -> qw.orderByDesc(Goods::getPrice);
            default -> qw.orderByDesc(Goods::getCreatedAt);
        }
        Page<Goods> p = goodsMapper.selectPage(new Page<>(Math.max(1, page), Math.min(50, Math.max(1, size))), qw);
        Set<Long> favIds = favoriteIdsOfCurrentUser();
        List<GoodsDtos.GoodsVO> list = p.getRecords().stream()
                .map(g -> toVO(g, favIds.contains(g.getId())))
                .collect(Collectors.toList());
        return new PageResult<>(list, p.getTotal(), p.getCurrent(), p.getSize());
    }

    /**
     * 热门商品列表：优先读 Redis（TTL 3 分钟），缓存未命中回源 MySQL 并回填。
     */
    public List<GoodsDtos.GoodsVO> hot(int limit) {
        int n = Math.min(12, Math.max(1, limit));
        String key = HOT_KEY + n;
        try {
            String cached = redisTemplate.opsForValue().get(key);
            if (cached != null) {
                return objectMapper.readValue(cached, new TypeReference<List<GoodsDtos.GoodsVO>>() {
                });
            }
        } catch (Exception ignored) {
            // 缓存异常时降级查库
        }
        List<Goods> goods = goodsMapper.selectList(new LambdaQueryWrapper<Goods>()
                .eq(Goods::getStatus, "ON_SALE")
                .orderByDesc(Goods::getViewCount)
                .last("limit " + n));
        Set<Long> favIds = favoriteIdsOfCurrentUser();
        List<GoodsDtos.GoodsVO> list = goods.stream()
                .map(g -> toVO(g, favIds.contains(g.getId())))
                .collect(Collectors.toList());
        try {
            redisTemplate.opsForValue().set(key, objectMapper.writeValueAsString(list), Duration.ofMinutes(3));
        } catch (Exception ignored) {
        }
        return list;
    }

    public GoodsDtos.GoodsVO detail(Long id) {
        Goods g = goodsMapper.selectById(id);
        if (g == null) {
            throw new BizException(404, "商品不存在或已被删除");
        }
        Long uid = SecurityUtil.currentUserIdOrNull();
        boolean hidden = "OFF_SHELF".equals(g.getStatus()) || "BLOCKED".equals(g.getStatus());
        if (hidden && !g.getSellerId().equals(uid)) {
            throw new BizException(404, "商品已下架");
        }
        goodsMapper.update(null, new UpdateWrapper<Goods>().eq("id", id)
                .setSql("view_count = view_count + 1"));
        g.setViewCount((g.getViewCount() == null ? 0 : g.getViewCount()) + 1);
        boolean fav = uid != null && favoriteMapper.selectCount(new LambdaQueryWrapper<Favorite>()
                .eq(Favorite::getUserId, uid).eq(Favorite::getGoodsId, id)) > 0;
        return toVO(g, fav);
    }

    public Long publish(Long uid, GoodsDtos.GoodsReq req) {
        validateCategory(req.categoryId());
        Goods g = new Goods();
        applyReq(g, req);
        g.setSellerId(uid);
        g.setStock(req.stock() == null ? 1 : Math.max(1, req.stock()));
        g.setStatus("ON_SALE");
        g.setViewCount(0);
        g.setFavoriteCount(0);
        g.setCreatedAt(LocalDateTime.now());
        g.setUpdatedAt(LocalDateTime.now());
        goodsMapper.insert(g);
        evictHotCache();
        return g.getId();
    }

    public void update(Long uid, Long id, GoodsDtos.GoodsReq req) {
        Goods g = goodsMapper.selectById(id);
        if (g == null) {
            throw new BizException(404, "商品不存在");
        }
        if (!g.getSellerId().equals(uid)) {
            throw new BizException(403, "只能修改自己发布的商品");
        }
        if ("RESERVED".equals(g.getStatus()) || "SOLD".equals(g.getStatus())) {
            throw new BizException("交易中的商品不能修改");
        }
        validateCategory(req.categoryId());
        applyReq(g, req);
        if (req.stock() != null) {
            g.setStock(Math.max(1, req.stock()));
        }
        g.setUpdatedAt(LocalDateTime.now());
        goodsMapper.updateById(g);
        evictHotCache();
    }

    public void offShelf(Long uid, Long id) {
        Goods g = goodsMapper.selectById(id);
        if (g == null) {
            throw new BizException(404, "商品不存在");
        }
        if (!g.getSellerId().equals(uid)) {
            throw new BizException(403, "只能下架自己发布的商品");
        }
        if ("RESERVED".equals(g.getStatus())) {
            throw new BizException("商品正在交易中，暂不能下架");
        }
        g.setStatus("OFF_SHELF");
        g.setUpdatedAt(LocalDateTime.now());
        goodsMapper.updateById(g);
        evictHotCache();
    }

    @Transactional
    public void favorite(Long uid, Long goodsId) {
        if (goodsMapper.selectById(goodsId) == null) {
            throw new BizException(404, "商品不存在");
        }
        long exists = favoriteMapper.selectCount(new LambdaQueryWrapper<Favorite>()
                .eq(Favorite::getUserId, uid).eq(Favorite::getGoodsId, goodsId));
        if (exists > 0) {
            return;
        }
        Favorite f = new Favorite();
        f.setUserId(uid);
        f.setGoodsId(goodsId);
        f.setCreatedAt(LocalDateTime.now());
        favoriteMapper.insert(f);
        goodsMapper.update(null, new UpdateWrapper<Goods>().eq("id", goodsId)
                .setSql("favorite_count = favorite_count + 1"));
        evictHotCache();
    }

    @Transactional
    public void unfavorite(Long uid, Long goodsId) {
        int deleted = favoriteMapper.delete(new LambdaQueryWrapper<Favorite>()
                .eq(Favorite::getUserId, uid).eq(Favorite::getGoodsId, goodsId));
        if (deleted > 0) {
            goodsMapper.update(null, new UpdateWrapper<Goods>().eq("id", goodsId).gt("favorite_count", 0)
                    .setSql("favorite_count = favorite_count - 1"));
            evictHotCache();
        }
    }

    public List<GoodsDtos.CommentVO> comments(Long goodsId) {
        List<GoodsComment> list = commentMapper.selectList(new LambdaQueryWrapper<GoodsComment>()
                .eq(GoodsComment::getGoodsId, goodsId).orderByAsc(GoodsComment::getCreatedAt));
        List<GoodsDtos.CommentVO> result = new ArrayList<>();
        for (GoodsComment c : list) {
            User u = userMapper.selectById(c.getUserId());
            result.add(new GoodsDtos.CommentVO(c.getId(), c.getUserId(),
                    u != null ? u.getUsername() : "已注销用户", u != null ? u.getAvatar() : null,
                    c.getContent(), c.getCreatedAt() == null ? null : c.getCreatedAt().format(AuthService.DATE_FMT)));
        }
        return result;
    }

    public GoodsDtos.CommentVO addComment(Long uid, Long goodsId, String content) {
        if (goodsMapper.selectById(goodsId) == null) {
            throw new BizException(404, "商品不存在");
        }
        GoodsComment c = new GoodsComment();
        c.setGoodsId(goodsId);
        c.setUserId(uid);
        c.setContent(content.trim());
        c.setCreatedAt(LocalDateTime.now());
        commentMapper.insert(c);
        User u = userMapper.selectById(uid);
        return new GoodsDtos.CommentVO(c.getId(), uid, u.getUsername(), u.getAvatar(),
                c.getContent(), c.getCreatedAt().format(AuthService.DATE_FMT));
    }

    public void report(Long uid, Long goodsId, GoodsDtos.ReportReq req) {
        Goods g = goodsMapper.selectById(goodsId);
        if (g == null) {
            throw new BizException(404, "商品不存在");
        }
        if (g.getSellerId().equals(uid)) {
            throw new BizException("不能举报自己发布的商品");
        }
        long pending = reportMapper.selectCount(new LambdaQueryWrapper<Report>()
                .eq(Report::getGoodsId, goodsId).eq(Report::getReporterId, uid).eq(Report::getStatus, "PENDING"));
        if (pending > 0) {
            throw new BizException("你已举报过该商品，请等待管理员处理");
        }
        Report r = new Report();
        r.setGoodsId(goodsId);
        r.setReporterId(uid);
        r.setReason(req.reason().trim());
        r.setDetail(req.detail() == null ? null : req.detail().trim());
        r.setStatus("PENDING");
        r.setCreatedAt(LocalDateTime.now());
        reportMapper.insert(r);
    }

    public List<GoodsDtos.ReviewVO> reviews(Long goodsId) {
        List<Review> list = reviewMapper.selectList(new LambdaQueryWrapper<Review>()
                .eq(Review::getGoodsId, goodsId).orderByDesc(Review::getCreatedAt));
        return list.stream().map(this::toReviewVO).collect(Collectors.toList());
    }

    public List<GoodsDtos.GoodsVO> myGoods(Long uid) {
        List<Goods> list = goodsMapper.selectList(new LambdaQueryWrapper<Goods>()
                .eq(Goods::getSellerId, uid).orderByDesc(Goods::getCreatedAt));
        return list.stream().map(g -> toVO(g, false)).collect(Collectors.toList());
    }

    public List<GoodsDtos.GoodsVO> myFavorites(Long uid) {
        List<Favorite> favorites = favoriteMapper.selectList(new LambdaQueryWrapper<Favorite>()
                .eq(Favorite::getUserId, uid).orderByDesc(Favorite::getCreatedAt));
        List<GoodsDtos.GoodsVO> result = new ArrayList<>();
        for (Favorite f : favorites) {
            Goods g = goodsMapper.selectById(f.getGoodsId());
            if (g != null) {
                result.add(toVO(g, true));
            }
        }
        return result;
    }

    public void evictHotCache() {
        try {
            Set<String> keys = redisTemplate.keys(HOT_KEY + "*");
            if (keys != null && !keys.isEmpty()) {
                redisTemplate.delete(keys);
            }
        } catch (Exception ignored) {
        }
    }

    public GoodsDtos.GoodsVO toVO(Goods g, boolean favorited) {
        Category category = categoryMapper.selectById(g.getCategoryId());
        User seller = userMapper.selectById(g.getSellerId());
        List<String> images = new ArrayList<>();
        if (g.getImages() != null && !g.getImages().isBlank()) {
            try {
                images = objectMapper.readValue(g.getImages(), new TypeReference<List<String>>() {
                });
            } catch (Exception ignored) {
            }
        }
        if (images.isEmpty() && g.getCoverUrl() != null) {
            images.add(g.getCoverUrl());
        }
        return new GoodsDtos.GoodsVO(
                g.getId(), g.getTitle(), g.getDescription(), g.getPrice(), g.getOriginalPrice(),
                g.getCategoryId(), category != null ? category.getName() : "其他",
                g.getCampus(), g.getConditionLevel(), g.getStock(), g.getCoverUrl(), images, g.getSellerId(),
                seller != null ? seller.getUsername() : "已注销用户",
                seller != null ? seller.getAvatar() : null,
                seller != null && seller.getVerified() != null && seller.getVerified() == 1,
                seller != null ? seller.getCreditScore() : 100,
                g.getViewCount(), g.getFavoriteCount(), g.getStatus(), favorited,
                g.getCreatedAt() == null ? null : g.getCreatedAt().format(AuthService.DATE_FMT));
    }

    public GoodsDtos.ReviewVO toReviewVO(Review r) {
        User reviewer = userMapper.selectById(r.getReviewerId());
        User reviewee = userMapper.selectById(r.getRevieweeId());
        return new GoodsDtos.ReviewVO(r.getId(), r.getOrderId(), r.getGoodsId(),
                r.getReviewerId(), reviewer != null ? reviewer.getUsername() : "匿名用户",
                r.getRevieweeId(), reviewee != null ? reviewee.getUsername() : "已注销用户",
                r.getRating(), r.getContent(),
                r.getCreatedAt() == null ? null : r.getCreatedAt().format(AuthService.DATE_FMT));
    }

    private Set<Long> favoriteIdsOfCurrentUser() {
        Long uid = SecurityUtil.currentUserIdOrNull();
        if (uid == null) {
            return Set.of();
        }
        return favoriteMapper.selectList(new LambdaQueryWrapper<Favorite>().eq(Favorite::getUserId, uid))
                .stream().map(Favorite::getGoodsId).collect(Collectors.toSet());
    }

    private void validateCategory(Long categoryId) {
        Category c = categoryMapper.selectById(categoryId);
        if (c == null || c.getStatus() == null || c.getStatus() != 1) {
            throw new BizException("商品分类不存在");
        }
    }

    private void applyReq(Goods g, GoodsDtos.GoodsReq req) {
        g.setTitle(req.title().trim());
        g.setDescription(req.description() == null ? null : req.description().trim());
        g.setPrice(req.price());
        g.setOriginalPrice(req.originalPrice());
        g.setCategoryId(req.categoryId());
        g.setCampus(req.campus().trim());
        g.setConditionLevel(req.conditionLevel() == null || req.conditionLevel().isBlank() ? "九成新" : req.conditionLevel().trim());
        g.setCoverUrl(req.coverUrl());
        List<String> images = req.images() == null ? new ArrayList<>() : req.images();
        if (images.isEmpty() && req.coverUrl() != null) {
            images.add(req.coverUrl());
        }
        try {
            g.setImages(objectMapper.writeValueAsString(images));
        } catch (Exception e) {
            g.setImages("[]");
        }
        if (g.getCoverUrl() == null && !images.isEmpty()) {
            g.setCoverUrl(images.get(0));
        }
    }
}
