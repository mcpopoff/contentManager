package org.example.contentManager.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Content Management System API")
                        .version("1.0")
                        .description("Система управления контентом для мультиформатного медиапортала")
                        .contact(new Contact()
                                .name("Медиапортал")
                                .email("79048458745@ya.ru")
                        )
                );
    }
}
