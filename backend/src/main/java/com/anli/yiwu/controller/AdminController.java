package com.anli.yiwu.controller;

import com.anli.yiwu.common.PageResult;
import com.anli.yiwu.common.Result;
import com.anli.yiwu.dto.AdminDtos;
import com.anli.yiwu.dto.AuthDtos;
import com.anli.yiwu.dto.GoodsDtos;
import com.anli.yiwu.entity.Carousel;
import com.anli.yiwu.security.SecurityUtil;
import com.anli.yiwu.service.AdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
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

@Tag(name = "管理后台")
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;

    @Operation(summary = "数据概览")
    @GetMapping("/stats")
    public Result<AdminDtos.StatsVO> stats() {
        return Result.ok(adminService.stats());
    }

    @Operation(summary = "用户列表")
    @GetMapping("/users")
    public Result<PageResult<AuthDtos.UserVO>> users(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword) {
        return Result.ok(adminService.users(page, size, keyword));
    }

    @Operation(summary = "启用 / 禁用用户")
    @PutMapping("/users/{id}/status")
    public Result<Void> updateUserStatus(@PathVariable Long id, @Valid @RequestBody AdminDtos.StatusReq req) {
        adminService.updateUserStatus(id, req.status());
        return Result.ok();
    }

    @Operation(summary = "商品列表（全部状态）")
    @GetMapping("/goods")
    public Result<PageResult<GoodsDtos.GoodsVO>> goods(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword) {
        return Result.ok(adminService.goods(page, size, status, keyword));
    }

    @Operation(summary = "修改商品状态（ON_SALE / OFF_SHELF / BLOCKED）")
    @PutMapping("/goods/{id}/status")
    public Result<Void> updateGoodsStatus(@PathVariable Long id, @Valid @RequestBody AdminDtos.GoodsStatusReq req) {
        adminService.updateGoodsStatus(id, req.status());
        return Result.ok();
    }

    @Operation(summary = "举报列表")
    @GetMapping("/reports")
    public Result<PageResult<AdminDtos.ReportVO>> reports(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String status) {
        return Result.ok(adminService.reports(page, size, status));
    }

    @Operation(summary = "处理举报：ACCEPT 通过并下架商品 / REJECT 驳回")
    @PutMapping("/reports/{id}/handle")
    public Result<Void> handleReport(@PathVariable Long id, @Valid @RequestBody AdminDtos.HandleReportReq req) {
        adminService.handleReport(SecurityUtil.currentUserId(), id, req);
        return Result.ok();
    }

    @Operation(summary = "轮播图列表（含停用）")
    @GetMapping("/carousel")
    public Result<List<Carousel>> listCarousel() {
        return Result.ok(adminService.listCarousel());
    }

    @Operation(summary = "新增轮播图")
    @PostMapping("/carousel")
    public Result<Long> addCarousel(@Valid @RequestBody AdminDtos.CarouselReq req) {
        return Result.ok(adminService.addCarousel(req));
    }

    @Operation(summary = "修改轮播图")
    @PutMapping("/carousel/{id}")
    public Result<Void> updateCarousel(@PathVariable Long id, @Valid @RequestBody AdminDtos.CarouselReq req) {
        adminService.updateCarousel(id, req);
        return Result.ok();
    }

    @Operation(summary = "删除轮播图")
    @DeleteMapping("/carousel/{id}")
    public Result<Void> deleteCarousel(@PathVariable Long id) {
        adminService.deleteCarousel(id);
        return Result.ok();
    }
}
