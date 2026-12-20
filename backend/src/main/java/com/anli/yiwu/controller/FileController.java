package com.anli.yiwu.controller;

import com.anli.yiwu.common.BizException;
import com.anli.yiwu.common.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Tag(name = "文件上传")
@RestController
@RequestMapping("/api/files")
public class FileController {

    @Value("${app.upload-dir:./uploads}")
    private String uploadDir;

    @Operation(summary = "上传商品图片（jpg/png/gif/webp，最大 5MB）")
    @PostMapping("/upload")
    public Result<Map<String, String>> upload(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException("请选择要上传的图片");
        }
        if (file.getSize() > 5 * 1024 * 1024) {
            throw new BizException("图片不能超过 5MB");
        }
        String original = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        String ext = original.contains(".")
                ? original.substring(original.lastIndexOf('.') + 1).toLowerCase()
                : "";
        if (!List.of("jpg", "jpeg", "png", "gif", "webp").contains(ext)) {
            throw new BizException("仅支持 jpg / png / gif / webp 格式图片");
        }
        String month = YearMonth.now().format(DateTimeFormatter.ofPattern("yyyyMM"));
        File dir = new File(uploadDir, month).getAbsoluteFile();
        if (!dir.exists() && !dir.mkdirs()) {
            throw new BizException(500, "创建上传目录失败");
        }
        String name = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        try {
            file.transferTo(new File(dir, name));
        } catch (IOException e) {
            throw new BizException(500, "文件保存失败");
        }
        return Result.ok(Map.of("url", "/uploads/" + month + "/" + name));
    }
}
