package com.hrm.admin.controller;

import com.github.pagehelper.PageInfo;
import com.hrm.admin.service.SysFileService;
import com.hrm.common.config.GlobalConstant;
import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.SysFile;
import com.hrm.common.utils.JwtTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

@RestController
@RequestMapping("/system/file")
public class SysFileController {

    private final SysFileService sysFileService;
    private final JwtTemplate jwtTemplate;

    @Value("${file.upload-dir:./upload}")
    private String uploadDir;

    public SysFileController(SysFileService sysFileService, JwtTemplate jwtTemplate) {
        this.sysFileService = sysFileService;
        this.jwtTemplate = jwtTemplate;
    }

    @GetMapping("/list")
    public ResponseResult<PageInfo<SysFile>> list(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String fileName,
            @RequestParam(required = false) String fileType,
            @RequestParam(required = false) Long uploadUserId) {
        return ResponseResult.success(sysFileService.pageFiles(pageNum, pageSize, fileName, fileType, uploadUserId));
    }

    @GetMapping("/{id}")
    public ResponseResult<SysFile> getById(@PathVariable Long id) {
        return ResponseResult.success(sysFileService.getById(id));
    }

    @PostMapping("/upload")
    public ResponseResult<SysFile> upload(@RequestPart("file") MultipartFile file,
                                          @RequestHeader("token") String token) {
        Map<String, Object> payload = jwtTemplate.parseToken(token);
        Long userId = Long.valueOf(payload.get(GlobalConstant.USER_ID).toString());
        return ResponseResult.success(sysFileService.upload(file, userId));
    }

    @GetMapping("/download/{id}")
    public ResponseEntity<Resource> download(@PathVariable Long id) {
        SysFile fileInfo = sysFileService.getById(id);
        File file = new File(new File(uploadDir).getAbsoluteFile(), fileInfo.getFileUrl().substring("/upload/".length()));
        if (!file.exists()) {
            return ResponseEntity.notFound().build();
        }
        String encodedName = URLEncoder.encode(fileInfo.getFileName(), StandardCharsets.UTF_8).replace("+", "%20");
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + encodedName + "\"; filename*=UTF-8''" + encodedName)
                .body(new FileSystemResource(file));
    }

    @PutMapping("/{id}/name")
    public ResponseResult<Void> updateFileName(@PathVariable Long id,
                                               @RequestBody Map<String, String> body) {
        sysFileService.updateFileName(id, body.get("fileName"));
        return ResponseResult.success(null);
    }

    @DeleteMapping("/{id}")
    public ResponseResult<Void> delete(@PathVariable Long id,
                                       @RequestHeader("token") String token) {
        Map<String, Object> payload = jwtTemplate.parseToken(token);
        Long userId = Long.valueOf(payload.get(GlobalConstant.USER_ID).toString());
        sysFileService.delete(id, userId);
        return ResponseResult.success(null);
    }
}