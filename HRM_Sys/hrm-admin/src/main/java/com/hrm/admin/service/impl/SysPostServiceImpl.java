package com.hrm.admin.service.impl;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.hrm.admin.service.SysPostService;
import com.hrm.common.entity.SysDept;
import com.hrm.common.entity.SysPost;
import com.hrm.common.entity.SysUser;
import com.hrm.common.exception.ErrorCodeEnum;
import com.hrm.common.mapper.SysDeptMapper;
import com.hrm.common.mapper.SysPostMapper;
import com.hrm.common.mapper.SysUserMapper;
import com.hrm.common.utils.AssertUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SysPostServiceImpl implements SysPostService {

    private final SysPostMapper sysPostMapper;
    private final SysDeptMapper sysDeptMapper;
    private final SysUserMapper sysUserMapper;

    public SysPostServiceImpl(SysPostMapper sysPostMapper,
                              SysDeptMapper sysDeptMapper,
                              SysUserMapper sysUserMapper) {
        this.sysPostMapper = sysPostMapper;
        this.sysDeptMapper = sysDeptMapper;
        this.sysUserMapper = sysUserMapper;
    }

    @Override
    public PageInfo<SysPost> pagePosts(int pageNum, int pageSize, Long deptId, String postName, Integer status) {
        PageHelper.startPage(pageNum, pageSize);
        List<SysPost> list = sysPostMapper.selectList(deptId, postName, status);
        return new PageInfo<>(list);
    }

    @Override
    public List<SysPost> listPosts() {
        return sysPostMapper.selectAll();
    }

    @Override
    public SysPost getById(Long id) {
        SysPost post = sysPostMapper.selectById(id);
        AssertUtil.throwTf(post == null, ErrorCodeEnum.POST_NOT_FOUND);
        return post;
    }

    @Override
    @Transactional
    public void add(SysPost post) {
        AssertUtil.throwTf(post.getDeptId() == null, ErrorCodeEnum.PARAM_ERROR, "归属部门不能为空");
        AssertUtil.throwTf(post.getPostName() == null || post.getPostName().isBlank(),
                ErrorCodeEnum.PARAM_ERROR, "岗位名称不能为空");

        SysDept dept = sysDeptMapper.selectById(post.getDeptId());
        AssertUtil.throwTf(dept == null, ErrorCodeEnum.DATA_NOT_EXIST);

        if (post.getPostCode() != null && !post.getPostCode().isBlank()) {
            SysPost sameCode = sysPostMapper.selectByPostCode(post.getPostCode());
            AssertUtil.throwTf(sameCode != null, ErrorCodeEnum.POST_CODE_EXISTS);
        }

        SysPost sameDeptAndName = sysPostMapper.selectByDeptAndName(post.getDeptId(), post.getPostName());
        AssertUtil.throwTf(sameDeptAndName != null, ErrorCodeEnum.POST_NAME_EXISTS_IN_DEPT);

        if (post.getStatus() == null) {
            post.setStatus(1);
        }
        if (post.getSort() == null) {
            post.setSort(0);
        }

        sysPostMapper.insert(post);
    }

    @Override
    @Transactional
    public void update(SysPost post) {
        AssertUtil.throwTf(post.getId() == null, ErrorCodeEnum.PARAM_ERROR);

        SysPost exist = sysPostMapper.selectById(post.getId());
        AssertUtil.throwTf(exist == null, ErrorCodeEnum.POST_NOT_FOUND);

        if (post.getDeptId() != null) {
            SysDept dept = sysDeptMapper.selectById(post.getDeptId());
            AssertUtil.throwTf(dept == null, ErrorCodeEnum.DATA_NOT_EXIST);
        }

        if (post.getPostCode() != null && !post.getPostCode().equals(exist.getPostCode())) {
            SysPost sameCode = sysPostMapper.selectByPostCode(post.getPostCode());
            AssertUtil.throwTf(sameCode != null, ErrorCodeEnum.POST_CODE_EXISTS);
        }

        Long checkDeptId = post.getDeptId() != null ? post.getDeptId() : exist.getDeptId();
        String checkPostName = post.getPostName() != null ? post.getPostName() : exist.getPostName();
        SysPost sameDeptAndName = sysPostMapper.selectByDeptAndNameExcludeSelf(checkDeptId, checkPostName, post.getId());
        AssertUtil.throwTf(sameDeptAndName != null, ErrorCodeEnum.POST_NAME_EXISTS_IN_DEPT);

        sysPostMapper.update(post);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        SysPost exist = sysPostMapper.selectById(id);
        AssertUtil.throwTf(exist == null, ErrorCodeEnum.POST_NOT_FOUND);

        int userCount = sysUserMapper.countByPostId(id);
        AssertUtil.throwTf(userCount > 0, ErrorCodeEnum.POST_HAS_USER);

        sysPostMapper.softDeleteById(id);
    }

    @Override
    @Transactional
    public void updateStatus(Long id, Integer status) {
        SysPost exist = sysPostMapper.selectById(id);
        AssertUtil.throwTf(exist == null, ErrorCodeEnum.POST_NOT_FOUND);

        SysPost update = new SysPost();
        update.setId(id);
        update.setStatus(status);
        sysPostMapper.update(update);
    }

    @Override
    public List<SysUser> getUsersByPostId(Long postId) {
        SysPost exist = sysPostMapper.selectById(postId);
        AssertUtil.throwTf(exist == null, ErrorCodeEnum.POST_NOT_FOUND);
        return sysUserMapper.selectByPostId(postId);
    }
}