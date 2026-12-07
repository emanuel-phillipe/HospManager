package com.praticamodular.HospManager.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {
    @Bean
    public OpenAPI hospitalOpenApi() {
        return new OpenAPI().components(new Components().addSecuritySchemes("sessao", new SecurityScheme()
                        .type(SecurityScheme.Type.APIKEY).in(SecurityScheme.In.COOKIE).name("JSESSIONID")
                        .description("Sessão iniciada na página /login.")))
                .info(new Info().title("HospManager API").version("1.0.0")
                        .description("A API usa a sessão da aplicação. Operações de escrita exigem token CSRF."));
    }
}
