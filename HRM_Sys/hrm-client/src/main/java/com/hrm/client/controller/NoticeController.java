package com.hrm.client.controller;

import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.SysNotice;
import com.hrm.common.mapper.SysNoticeMapper;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/notice")
public class NoticeController {

    private final SysNoticeMapper noticeMapper;

    public NoticeController(SysNoticeMapper noticeMapper) {
        this.noticeMapper = noticeMapper;
    }

    @GetMapping("/published")
    public ResponseResult<List<SysNotice>> published() {
        return ResponseResult.success(noticeMapper.selectPublished());
    }

    /** 公告详情：消息里只带 bizId，弹面板时用它取标题/正文/发布人 */
    @GetMapping("/{id}")
    public ResponseResult<SysNotice> detail(@PathVariable("id") Long id) {
        SysNotice notice = noticeMapper.selectById(id);
        if (notice == null || notice.getPublishStatus() == null || notice.getPublishStatus() != 1) {
            return ResponseResult.failure(null, "公告不存在或已下线");
        }
        return ResponseResult.success(notice);
    }
}
