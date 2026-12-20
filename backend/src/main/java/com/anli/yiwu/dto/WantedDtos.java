package com.anli.yiwu.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

public class WantedDtos {

    public record WantedReq(
            @NotBlank(message = "标题不能为空") @Size(max = 50, message = "标题最长 50 个字符") String title,
            @Size(max = 1000, message = "描述最长 1000 字") String description,
            BigDecimal budgetMin,
            BigDecimal budgetMax,
            Long categoryId,
            @NotBlank(message = "请选择校区") String campus
    ) {
    }

    public record ReplyReq(
            @NotBlank(message = "应征内容不能为空") @Size(max = 300, message = "应征内容最长 300 字") String content,
            BigDecimal offeredPrice
    ) {
    }

    public record WantedVO(
            Long id, Long userId, String username, String avatar, String userCampus, boolean userVerified,
            String title, String description, BigDecimal budgetMin, BigDecimal budgetMax,
            Long categoryId, String categoryName, String campus, String status,
            Integer replyCount, String createdAt, List<ReplyVO> replies
    ) {
    }

    public record ReplyVO(
            Long id, Long wantedId, Long userId, String username, String avatar, boolean userVerified,
            String content, BigDecimal offeredPrice, String status, String createdAt
    ) {
    }
}
