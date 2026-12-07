package com.praticamodular.HospManager.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.praticamodular.HospManager.service.ContaUsuarioService;

@Configuration
public class PrimeiroAcessoConfig {
    @Bean
    ApplicationRunner conviteDaAdministracao(ContaUsuarioService contas,
            @Value("${hospmanager.admin.email:}") String email,
            @Value("${hospmanager.admin.convite:}") String convite) {
        return args -> {
            if (email.isBlank() && convite.isBlank()) return;
            if (email.isBlank() || convite.length() < 32 || convite.length() > 128 || !convite.equals(convite.strip())) {
                throw new IllegalStateException("Configure o e-mail da administração e um código de convite de 32 a 128 caracteres.");
            }
            contas.prepararPrimeiroAdmin(email, convite);
        };
    }
}
