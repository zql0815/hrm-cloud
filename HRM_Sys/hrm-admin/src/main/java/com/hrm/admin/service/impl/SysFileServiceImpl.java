package com.hrm.admin.service.impl;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.hrm.admin.service.SysFileService;
import com.hrm.common.entity.SysFile;
import com.hrm.common.exception.ErrorCodeEnum;
import com.hrm.common.mapper.SysFileMapper;
import com.hrm.common.utils.AssertUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.UUID;

@Service
public class SysFileServiceImpl implements SysFileService {

    private final SysFileMapper sysFileMapper;

    @Value("${file.upload-dir:./upload}")
    private String uploadDir;

    public SysFileServiceImpl(SysFileMapper sysFileMapper) {
        this.sysFileMapper = sysFileMapper;
    }

    @Override
    public PageInfo<SysFile> pageFiles(int pageNum, int pageSize, String fileName, String fileType, Long uploadUserId) {
        PageHelper.startPage(pageNum, pageSize);
        return new PageInfo<>(sysFileMapper.selectList(fileName, fileType, uploadUserId));
    }

    @Override
    public SysFile getById(Long id) {
        SysFile file = sysFileMapper.selectById(id);
        AssertUtil.throwTf(file == null, ErrorCodeEnum.FILE_NOT_FOUND);
        return file;
    }

    @Override
    @Transactional
    public SysFile upload(MultipartFile multipartFile, Long uploadUserId) {
        AssertUtil.throwTf(multipartFile == null || multipartFile.isEmpty(),
                ErrorCodeEnum.PARAM_ERROR, "文件不能为空");

        String originalFilename = multipartFile.getOriginalFilename();
        AssertUtil.throwTf(originalFilename == null || originalFilename.isBlank(),
                ErrorCodeEnum.PARAM_ERROR, "文件名为空");

        File dir = new File(uploadDir).getAbsoluteFile();
        if (!dir.exists()) {
            dir.mkdirs();
        }

        String ext = originalFilename.contains(".")
                ? originalFilename.substring(originalFilename.lastIndexOf("."))
                : "";
        String savedName = UUID.randomUUID().toString().replace("-", "") + ext;
        File dest = new File(dir, savedName);

        try {
            multipartFile.transferTo(dest.toPath());
        } catch (IOException e) {
            throw new RuntimeException("文件保存失败: " + e.getMessage());
        }

        String contentType = multipartFile.getContentType();
        if (contentType == null) {
            contentType = ext.replace(".", "").toUpperCase();
        }

        SysFile file = new SysFile();
        file.setFileName(originalFilename);
        file.setFileUrl("/upload/" + savedName);
        file.setFileSize(multipartFile.getSize());
        file.setFileType(contentType);
        file.setUploadUserId(uploadUserId);

        sysFileMapper.insert(file);

        return sysFileMapper.selectById(file.getId());
    }

    @Override
    @Transactional
    public void updateFileName(Long id, String fileName) {
        SysFile exist = sysFileMapper.selectById(id);
        AssertUtil.throwTf(exist == null, ErrorCodeEnum.FILE_NOT_FOUND);

        SysFile update = new SysFile();
        update.setId(id);
        update.setFileName(fileName);
        sysFileMapper.update(update);
    }

    @Override
    @Transactional
    public void delete(Long id, Long currentUserId) {
        SysFile exist = sysFileMapper.selectById(id);
        AssertUtil.throwTf(exist == null, ErrorCodeEnum.FILE_NOT_FOUND);

        AssertUtil.throwTf(!exist.getUploadUserId().equals(currentUserId),
                ErrorCodeEnum.FAIL, "只能删除自己上传的文件");

        String fileUrl = exist.getFileUrl();
        if (fileUrl != null && fileUrl.startsWith("/upload/")) {
            File file = new File(new File(uploadDir).getAbsoluteFile(), fileUrl.substring("/upload/".length()));
            if (file.exists()) {
                file.delete();
            }
        }

        sysFileMapper.deleteById(id);
    }
}