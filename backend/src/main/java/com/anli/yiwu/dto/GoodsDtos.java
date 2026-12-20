package com.anli.yiwu.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

public class GoodsDtos {

    public record GoodsReq(
            @NotBlank(message = "标题不能为空") @Size(max = 50, message = "标题最长 50 个字符") String title,
            @Size(max = 1000, message = "描述最长 1000 个字符") String description,
            @NotNull(message = "价格不能为空") @DecimalMin(value = "0.01", message = "价格必须大于 0") BigDecimal price,
            BigDecimal originalPrice,
            @NotNull(message = "请选择分类") Long categoryId,
            @NotBlank(message = "请选择校区") String campus,
            String conditionLevel,
            Integer stock,
            String coverUrl,
            List<String> images
    ) {
    }

    public record GoodsVO(
            Long id, String title, String description, BigDecimal price, BigDecimal originalPrice,
            Long categoryId, String categoryName, String campus, String conditionLevel,
            Integer stock, String coverUrl, List<String> images, Long sellerId,
            String sellerName, String sellerAvatar, boolean sellerVerified, Integer sellerCredit,
            Integer viewCount, Integer favoriteCount, String status, boolean favorited, String createdAt
    ) {
    }

    public record CommentReq(
            @NotBlank(message = "留言内容不能为空") @Size(max = 300, message = "留言最长 300 字") String content
    ) {
    }

    public record CommentVO(Long id, Long userId, String username, String avatar, String content, String createdAt) {
    }

    public record ReportReq(
            @NotBlank(message = "请选择举报原因") String reason,
            @Size(max = 300, message = "补充说明最长 300 字") String detail
    ) {
    }

    public record ReviewVO(
            Long id, Long orderId, Long goodsId, Long reviewerId, String reviewerName,
            Long revieweeId, String revieweeName, Integer rating, String content, String createdAt
    ) {
    }
}
