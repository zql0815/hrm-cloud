package com.hrm.client.controller;

import com.hrm.client.service.SysDeptService;
import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.SysDept;
import com.hrm.common.utils.JwtTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/system/dept")
public class SysDeptController {

    private final SysDeptService sysDeptService;
    private final JdbcTemplate jdbcTemplate;
    private final JwtTemplate jwtTemplate;

    public SysDeptController(SysDeptService sysDeptService, JdbcTemplate jdbcTemplate, JwtTemplate jwtTemplate) {
        this.sysDeptService = sysDeptService;
        this.jdbcTemplate = jdbcTemplate;
        this.jwtTemplate = jwtTemplate;
    }

    @GetMapping("/list")
    public ResponseResult<List<SysDept>> list() {
        return ResponseResult.success(sysDeptService.getAll());
    }

    /**
     * 部门概览：负责人、负责人电话、在职人数
     * 只出数字，不返回人员名册
     * 负责人和电话只给本人所在部门，其它部门一律留空
     */
    @GetMapping("/summary")
    public ResponseResult<List<Map<String, Object>>> summary(
            @RequestHeader(value = "token", required = false) String token) {
        Long myDept = currentDeptId(token);
        long mine = myDept == null ? -1L : myDept;
        String sql = "select d.id as deptId, d.dept_name as deptName, "
                + " case when d.id = ? then u.real_name else null end as leaderName, "
                + " case when d.id = ? then u.phone else null end as leaderPhone, "
                + " (select count(*) from sys_user su where su.dept_id = d.id and su.is_deleted = 0 and su.status = 1) as headcount "
                + "from sys_dept d "
                + "left join sys_user u on u.id = d.leader_id and u.is_deleted = 0 "
                + "where d.is_deleted = 0";
        return ResponseResult.success(jdbcTemplate.queryForList(sql, mine, mine));
    }

    /**
     * 从 token 里取当前登录人，再查他所在的部门
     */
    private Long currentDeptId(String token) {
        try {
            if (token == null || token.isBlank()) {
                return null;
            }
            Object userId = jwtTemplate.parseToken(token).get("userId");
            if (userId == null) {
                return null;
            }
            List<Long> deptIds = jdbcTemplate.queryForList(
                    "select dept_id from sys_user where id = ? and is_deleted = 0",
                    Long.class, Long.valueOf(userId.toString()));
            return deptIds.isEmpty() ? null : deptIds.get(0);
        } catch (Exception e) {
            return null;
        }
    }
}