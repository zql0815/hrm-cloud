package com.hrm.backend.config;

//这里的包容易引用错误，需要仔细核对

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration // 必须有
public class SwaggerConfig {

    @Bean("customOpenAPI") // 加上名字，防止冲突
    public OpenAPI customOpenAPI() {
        System.out.println(">>> Swagger 配置加载成功 <<<"); // 添加打印，重启看控制台有没有这句话

        Contact contact = new Contact();
        contact.setName("作者的名字");
        contact.setEmail("1366394889@qq.com");

        return new OpenAPI()
                .info(new Info()
                        .title("人事管理")
                        .version("1.0")
                        .description("API接口描述 - 测试版")
                        .contact(contact)
                );
    }
}
