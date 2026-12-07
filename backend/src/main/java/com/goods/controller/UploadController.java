package com.goods.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** 图片上传：本地磁盘存储，生产可替换为阿里云 OSS / 腾讯云 COS */
@RestController
@RequestMapping("/api/upload")
@CrossOrigin
public class UploadController {

    @Value("${app.upload-dir:./uploads}")
    private String uploadDir;

    @Value("${app.upload-url-prefix:/uploads}")
    private String urlPrefix;

    private static final Set<String> ALLOWED = Set.of("jpg", "jpeg", "png", "gif", "webp");

    @PostMapping
    @PreAuthorize("hasAuthority('product:add') or hasAuthority('product:edit')")
    public Map<String, String> upload(@RequestParam("file") MultipartFile file) throws IOException {
        if (file.isEmpty()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "文件为空");
        String original = file.getOriginalFilename();
        String ext = original == null ? "" : original.substring(original.lastIndexOf('.') + 1).toLowerCase();
        if (!ALLOWED.contains(ext)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "仅支持 jpg/png/gif/webp 图片");

        String dir = DateTimeFormatter.ofPattern("yyyyMM").format(LocalDate.now());
        Path folder = Paths.get(uploadDir, dir);
        Files.createDirectories(folder);
        String filename = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        file.transferTo(folder.resolve(filename));

        String url = urlPrefix + "/" + dir + "/" + filename;
        return Map.of("url", url);
    }
}
