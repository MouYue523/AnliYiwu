package com.anli.yiwu.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("wanted_reply")
public class WantedReply {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long wantedId;
    private Long userId;
    private String content;
    private BigDecimal offeredPrice;
    private String status;
    @TableLogic
    private Integer deleted;
    private LocalDateTime createdAt;
}
