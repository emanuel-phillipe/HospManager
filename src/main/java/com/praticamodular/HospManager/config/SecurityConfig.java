
package com.praticamodular.HospManager.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain seguranca(HttpSecurity http) throws Exception {
        return http
                .httpBasic(Customizer.withDefaults())
                .csrf(csrf -> csrf.ignoringRequestMatchers(
                        "/pacientes", "/pacientes/**",
                        "/profissionais", "/profissionais/**",
                        "/consultas", "/consultas/**",
                        "/internacoes", "/internacoes/**",
                        "/quartos", "/quartos/**",
                        "/procedimentos", "/procedimentos/**",
                        "/emergencias", "/emergencias/**"))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/", "/index.html",
                                "/pacientes", "/pacientes/**",
                                "/pacientes.html",
                                "/profissionais.html",
                                "/consultas.html",
                                "/internacoes.html",
                                "/quartos.html",
                                "/historico-medico.html",
                                "/emergencias.html",
                                "/procedimentos.html",
                                "/docs", "/swagger-ui/**",
                                "/v3/api-docs", "/v3/api-docs/**",
                                "/error"
                        ).permitAll()
                        .anyRequest().authenticated())
                .build();
    }
}
