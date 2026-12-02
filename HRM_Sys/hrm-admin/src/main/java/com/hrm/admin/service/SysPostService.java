package com.hrm.admin.service;

import com.github.pagehelper.PageInfo;
import com.hrm.common.entity.SysPost;
import com.hrm.common.entity.SysUser;

import java.util.List;

public interface SysPostService {

    PageInfo<SysPost> pagePosts(int pageNum, int pageSize, Long deptId, String postName, Integer status);

    List<SysPost> listPosts();

    SysPost getById(Long id);

    void add(SysPost post);

    void update(SysPost post);

    void delete(Long id);

    void updateStatus(Long id, Integer status);

    List<SysUser> getUsersByPostId(Long postId);
}