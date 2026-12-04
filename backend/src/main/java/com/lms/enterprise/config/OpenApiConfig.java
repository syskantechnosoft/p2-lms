package com.lms.enterprise.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    private static final String BEARER_AUTH = "bearerAuth";

    @Bean
    public OpenAPI enterpriseLmsOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Enterprise LMS API")
                        .version("1.0.0")
                        .description("Enterprise Spring Boot 4.2.0 Learning Management System API covering Authentication & Authorization, User Management, Course Management, Learner Management, Content Management, Assessments & Reporting, and Administration.")
                        .contact(new Contact().name("Enterprise LMS Team").email("support@enterpriselms.local")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER_AUTH))
                .components(new Components()
                        .addSecuritySchemes(BEARER_AUTH, new SecurityScheme()
                                .name(BEARER_AUTH)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Provide the JWT access token obtained from /api/v1/auth/login")));
    }
}
