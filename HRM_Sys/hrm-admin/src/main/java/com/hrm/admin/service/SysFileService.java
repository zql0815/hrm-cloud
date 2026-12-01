package com.hrm.admin.service;

import com.github.pagehelper.PageInfo;
import com.hrm.common.entity.SysFile;
import org.springframework.web.multipart.MultipartFile;

public interface SysFileService {

    PageInfo<SysFile> pageFiles(int pageNum, int pageSize, String fileName, String fileType, Long uploadUserId);

    SysFile getById(Long id);

    SysFile upload(MultipartFile multipartFile, Long uploadUserId);

    void updateFileName(Long id, String fileName);

    void delete(Long id, Long currentUserId);
}