package com.anli.yiwu.controller;

import com.anli.yiwu.common.PageResult;
import com.anli.yiwu.common.Result;
import com.anli.yiwu.dto.WantedDtos;
import com.anli.yiwu.security.SecurityUtil;
import com.anli.yiwu.service.WantedService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "求购墙")
@RestController
@RequestMapping("/api/wanted")
@RequiredArgsConstructor
public class WantedController {

    private final WantedService wantedService;

    @Operation(summary = "求购列表")
    @GetMapping
    public Result<PageResult<WantedDtos.WantedVO>> page(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "12") int size,
            @RequestParam(required = false) String campus,
            @RequestParam(required = false) String keyword) {
        return Result.ok(wantedService.page(page, size, campus, keyword));
    }

    @Operation(summary = "求购详情（含应征列表）")
    @GetMapping("/{id}")
    public Result<WantedDtos.WantedVO> detail(@PathVariable Long id) {
        return Result.ok(wantedService.detail(id));
    }

    @Operation(summary = "发布求购")
    @PostMapping
    public Result<Long> create(@Valid @RequestBody WantedDtos.WantedReq req) {
        return Result.ok(wantedService.create(SecurityUtil.currentUserId(), req));
    }

    @Operation(summary = "应征（我来出闲置）")
    @PostMapping("/{id}/replies")
    public Result<WantedDtos.ReplyVO> reply(@PathVariable Long id, @Valid @RequestBody WantedDtos.ReplyReq req) {
        return Result.ok(wantedService.reply(SecurityUtil.currentUserId(), id, req));
    }

    @Operation(summary = "发布者接受某条应征")
    @PostMapping("/replies/{replyId}/accept")
    public Result<Void> accept(@PathVariable Long replyId) {
        wantedService.accept(SecurityUtil.currentUserId(), replyId);
        return Result.ok();
    }

    @Operation(summary = "关闭自己的求购")
    @PostMapping("/{id}/close")
    public Result<Void> close(@PathVariable Long id) {
        wantedService.close(SecurityUtil.currentUserId(), id);
        return Result.ok();
    }
}
