package com.anli.yiwu.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Map;

public class AdminDtos {

    public record StatsVO(
            long userCount, long goodsCount, long orderCount, long wantedCount, long pendingReportCount,
            Map<String, Long> orderStatus, List<Map<String, Object>> categoryGoods
    ) {
    }

    public record StatusReq(@NotNull(message = "状态不能为空") Integer status) {
    }

    public record GoodsStatusReq(@NotBlank(message = "状态不能为空") String status) {
    }

    public record HandleReportReq(
            @NotBlank(message = "请选择处理结果") String action,
            @Size(max = 200, message = "处理说明最长 200 字") String note
    ) {
    }

    public record ReportVO(
            Long id, Long goodsId, String goodsTitle, String goodsCover,
            Long reporterId, String reporterName, String reason, String detail, String status,
            String handleNote, String createdAt, String handledAt
    ) {
    }

    public record CarouselReq(
            @NotBlank(message = "标题不能为空") String title,
            @NotBlank(message = "图片地址不能为空") String imageUrl,
            String linkUrl,
            Integer sort,
            Integer status
    ) {
    }
}
