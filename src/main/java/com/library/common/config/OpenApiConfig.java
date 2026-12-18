package com.library.common.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configures OpenAPI / Swagger UI metadata for the Library Management API.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI libraryOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Library Management System API")
                        .version("v1")
                        .description("API Hệ thống Quản lý Thư viện nhỏ (Small Library Management System) "
                                + "xây dựng bằng Java 25 & Spring Boot."));
    }
}
