package com.praticamodular.HospManager.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Publica as telas já integradas à API. */
@Configuration
public class PaginasConfig implements WebMvcConfigurer {
    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addViewController("/profissionais.html").setViewName("profissionais");
        registry.addViewController("/consultas.html").setViewName("consultas");
    }
}
