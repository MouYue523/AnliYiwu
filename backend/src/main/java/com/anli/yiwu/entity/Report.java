package com.anli.yiwu.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("report")
public class Report {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long goodsId;
    private Long reporterId;
    private String reason;
    private String detail;
    private String status;
    private Long handlerId;
    private String handleNote;
    private LocalDateTime createdAt;
    private LocalDateTime handledAt;
}
