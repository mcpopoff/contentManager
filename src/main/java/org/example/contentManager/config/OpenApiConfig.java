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
                        .description("REST API системы управления контентом для мультиформатного медиапортала (статьи, видео, подкасты и эпизоды)")
                        .contact(new Contact()
                                .name("Медиапортал")
                                .url("https://example.com")));
    }
}
