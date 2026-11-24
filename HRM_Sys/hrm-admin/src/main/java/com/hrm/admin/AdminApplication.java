package com.hrm.admin;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 后台模块（管理员端）启动类
 * <p>
 * scanBasePackages 指定为 com.hrm，才能把通用模块（com.hrm.common）里的 JwtTemplate、全局异常处理等组件扫描进来。
 */
@SpringBootApplication(scanBasePackages = "com.hrm")
@MapperScan("com.hrm.common.mapper")
public class AdminApplication {

    public static void main(String[] args) {
        SpringApplication.run(AdminApplication.class, args);
    }
}
