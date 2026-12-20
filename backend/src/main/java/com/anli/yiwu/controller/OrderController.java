package com.anli.yiwu.controller;

import com.anli.yiwu.common.Result;
import com.anli.yiwu.dto.GoodsDtos;
import com.anli.yiwu.dto.OrderDtos;
import com.anli.yiwu.security.SecurityUtil;
import com.anli.yiwu.service.OrderService;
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

import java.util.List;

@Tag(name = "订单（状态机）")
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @Operation(summary = "下单（原子扣减库存，商品置为 RESERVED）")
    @PostMapping
    public Result<OrderDtos.OrderVO> create(@Valid @RequestBody OrderDtos.CreateOrderReq req) {
        return Result.ok(orderService.create(SecurityUtil.currentUserId(), req));
    }

    @Operation(summary = "我的订单（role=buyer / seller，status 可选）")
    @GetMapping
    public Result<List<OrderDtos.OrderVO>> list(
            @RequestParam(required = false, defaultValue = "buyer") String role,
            @RequestParam(required = false) String status) {
        return Result.ok(orderService.list(SecurityUtil.currentUserId(), role, status));
    }

    @Operation(summary = "订单详情")
    @GetMapping("/{id}")
    public Result<OrderDtos.OrderVO> detail(@PathVariable Long id) {
        return Result.ok(orderService.detail(SecurityUtil.currentUserId(), id));
    }

    @Operation(summary = "模拟支付：PENDING_PAYMENT -> PAID")
    @PostMapping("/{id}/pay")
    public Result<OrderDtos.OrderVO> pay(@PathVariable Long id) {
        return Result.ok(orderService.pay(SecurityUtil.currentUserId(), id));
    }

    @Operation(summary = "卖家发货：PAID -> SHIPPED")
    @PostMapping("/{id}/ship")
    public Result<OrderDtos.OrderVO> ship(@PathVariable Long id) {
        return Result.ok(orderService.ship(SecurityUtil.currentUserId(), id));
    }

    @Operation(summary = "买家确认收货：SHIPPED -> COMPLETED，商品置为 SOLD")
    @PostMapping("/{id}/confirm")
    public Result<OrderDtos.OrderVO> confirm(@PathVariable Long id) {
        return Result.ok(orderService.confirm(SecurityUtil.currentUserId(), id));
    }

    @Operation(summary = "取消订单：PENDING_PAYMENT / PAID -> CANCELLED，归还库存")
    @PostMapping("/{id}/cancel")
    public Result<OrderDtos.OrderVO> cancel(@PathVariable Long id) {
        return Result.ok(orderService.cancel(SecurityUtil.currentUserId(), id));
    }

    @Operation(summary = "买家评价（订单完成后，每单一次）")
    @PostMapping("/{id}/review")
    public Result<GoodsDtos.ReviewVO> review(@PathVariable Long id, @Valid @RequestBody OrderDtos.ReviewReq req) {
        return Result.ok(orderService.review(SecurityUtil.currentUserId(), id, req));
    }
}
