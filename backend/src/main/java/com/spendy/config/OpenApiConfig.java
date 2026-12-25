package com.spendy.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** D5: springdoc-openapi. */
@Configuration
public class OpenApiConfig {
    @Bean
    public OpenAPI spendyOpenApi() {
        return new OpenAPI().info(new Info()
            .title("SPENDY API")
            .version("v1.1")
            .description("Personal expense management API. Bearer access token (15 min); "
                + "refresh via httpOnly cookie. Amounts are integer paisa."));
    }
}
