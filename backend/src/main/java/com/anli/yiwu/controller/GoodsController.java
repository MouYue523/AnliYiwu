package com.anli.yiwu.controller;

import com.anli.yiwu.common.PageResult;
import com.anli.yiwu.common.Result;
import com.anli.yiwu.dto.GoodsDtos;
import com.anli.yiwu.security.SecurityUtil;
import com.anli.yiwu.service.GoodsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "闲置商品")
@RestController
@RequestMapping("/api/goods")
@RequiredArgsConstructor
public class GoodsController {

    private final GoodsService goodsService;

    @Operation(summary = "分页检索商品（关键词 / 分类 / 校区 / 排序）")
    @GetMapping
    public Result<PageResult<GoodsDtos.GoodsVO>> page(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "12") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String campus,
            @RequestParam(required = false) String sort) {
        return Result.ok(goodsService.page(page, size, keyword, categoryId, campus, sort));
    }

    @Operation(summary = "热门商品（Redis 缓存）")
    @GetMapping("/hot")
    public Result<List<GoodsDtos.GoodsVO>> hot(@RequestParam(defaultValue = "8") int limit) {
        return Result.ok(goodsService.hot(limit));
    }

    @Operation(summary = "商品详情")
    @GetMapping("/{id}")
    public Result<GoodsDtos.GoodsVO> detail(@PathVariable Long id) {
        return Result.ok(goodsService.detail(id));
    }

    @Operation(summary = "发布闲置")
    @PostMapping
    public Result<Long> publish(@Valid @RequestBody GoodsDtos.GoodsReq req) {
        return Result.ok(goodsService.publish(SecurityUtil.currentUserId(), req));
    }

    @Operation(summary = "修改自己发布的闲置")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody GoodsDtos.GoodsReq req) {
        goodsService.update(SecurityUtil.currentUserId(), id, req);
        return Result.ok();
    }

    @Operation(summary = "下架自己发布的闲置")
    @DeleteMapping("/{id}")
    public Result<Void> offShelf(@PathVariable Long id) {
        goodsService.offShelf(SecurityUtil.currentUserId(), id);
        return Result.ok();
    }

    @Operation(summary = "收藏")
    @PostMapping("/{id}/favorite")
    public Result<Void> favorite(@PathVariable Long id) {
        goodsService.favorite(SecurityUtil.currentUserId(), id);
        return Result.ok();
    }

    @Operation(summary = "取消收藏")
    @DeleteMapping("/{id}/favorite")
    public Result<Void> unfavorite(@PathVariable Long id) {
        goodsService.unfavorite(SecurityUtil.currentUserId(), id);
        return Result.ok();
    }

    @Operation(summary = "商品留言列表")
    @GetMapping("/{id}/comments")
    public Result<List<GoodsDtos.CommentVO>> comments(@PathVariable Long id) {
        return Result.ok(goodsService.comments(id));
    }

    @Operation(summary = "发表留言")
    @PostMapping("/{id}/comments")
    public Result<GoodsDtos.CommentVO> addComment(@PathVariable Long id, @Valid @RequestBody GoodsDtos.CommentReq req) {
        return Result.ok(goodsService.addComment(SecurityUtil.currentUserId(), id, req.content()));
    }

    @Operation(summary = "商品成交评价列表")
    @GetMapping("/{id}/reviews")
    public Result<List<GoodsDtos.ReviewVO>> reviews(@PathVariable Long id) {
        return Result.ok(goodsService.reviews(id));
    }

    @Operation(summary = "举报商品")
    @PostMapping("/{id}/report")
    public Result<Void> report(@PathVariable Long id, @Valid @RequestBody GoodsDtos.ReportReq req) {
        goodsService.report(SecurityUtil.currentUserId(), id, req);
        return Result.ok();
    }
}
