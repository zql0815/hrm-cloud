package com.hrm.client.config;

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

    @Bean("clientOpenAPI")
    public OpenAPI clientOpenAPI() {
        Contact contact = new Contact();
        contact.setName("和序 Hrmony");
        contact.setEmail("3501716197@qq.com");

        return new OpenAPI()
                .info(new Info()
                        .title("和序 Hrmony · 员工端 API")
                        .version("1.0")
                        .description("面向员工的客户端接口")
                        .contact(contact));
    }
}
