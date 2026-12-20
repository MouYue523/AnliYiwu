package com.anli.yiwu.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public class OrderDtos {

    public record CreateOrderReq(
            @NotNull(message = "商品不能为空") Long goodsId,
            @NotBlank(message = "请填写自提地点") @Size(max = 80, message = "自提地点最长 80 字") String pickupLocation,
            @Size(max = 120, message = "备注最长 120 字") String remark
    ) {
    }

    public record ReviewReq(
            @NotNull(message = "请选择评分") @Min(value = 1, message = "评分最低 1 星") @Max(value = 5, message = "评分最高 5 星") Integer rating,
            @Size(max = 300, message = "评价最长 300 字") String content
    ) {
    }

    public record OrderVO(
            Long id, String orderNo, Long goodsId, String goodsTitle, String goodsCover,
            Long buyerId, String buyerName, Long sellerId, String sellerName,
            BigDecimal amount, String campus, String pickupLocation, String remark,
            String status, String paidAt, String shippedAt, String completedAt,
            String cancelledAt, String createdAt, boolean reviewed
    ) {
    }
}
