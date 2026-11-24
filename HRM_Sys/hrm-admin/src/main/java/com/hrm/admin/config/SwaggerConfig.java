package com.hrm.admin.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 接口文档配置（访问 /doc.html）
 */
@Configuration
public class SwaggerConfig {

    @Bean("adminOpenAPI")
    public OpenAPI adminOpenAPI() {
        Contact contact = new Contact();
        contact.setName("HRM_Sys");
        contact.setEmail("3501716197@qq.com");

        return new OpenAPI()
                .info(new Info()
                        .title("HRM_Sys 后台模块（管理员端）API")
                        .version("1.0")
                        .description("面向管理员的管理端接口")
                        .contact(contact));
    }
}
