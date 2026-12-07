package com.praticamodular.HospManager.config;

import java.util.Arrays;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.AuthenticationTrustResolverImpl;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.savedrequest.HttpSessionRequestCache;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.AndRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.web.servlet.HandlerExceptionResolver;

import com.praticamodular.HospManager.model.enums.PerfilUsuario;

@Configuration
public class SecurityConfig {
    private static final String[] PAGINAS = {
            "/", "/index.html", "/pacientes.html", "/profissionais.html", "/consultas.html",
            "/internacoes.html", "/quartos.html", "/historico-medico.html", "/emergencias.html",
            "/procedimentos.html", "/administracao/acessos", "/docs", "/swagger-ui/index.html", "/logout"
    };

    @Bean
    PasswordEncoder senhas() {
        return Pbkdf2PasswordEncoder.defaultsForSpringSecurity_v5_8();
    }

    @Bean
    public SecurityFilterChain seguranca(HttpSecurity http,
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver erros) throws Exception {
        var caminhos = PathPatternRequestMatcher.withDefaults();
        var paginas = new OrRequestMatcher(Arrays.stream(PAGINAS)
                .map(caminhos::matcher).toList());
        var cache = new HttpSessionRequestCache();
        cache.setRequestMatcher(new AndRequestMatcher(paginas, caminhos.matcher(HttpMethod.GET, "/**")));
        cache.setMatchingRequestParameterName(null);

        var login = new LoginUrlAuthenticationEntryPoint("/login");
        AuthenticationEntryPoint semSessao = (request, response, erro) -> {
            if (paginas.matches(request)) {
                login.commence(request, response, erro);
            } else {
                erros.resolveException(request, response, null, erro);
            }
        };
        var sessoes = new AuthenticationTrustResolverImpl();
        return http
                .requestCache(config -> config.requestCache(cache))
                .formLogin(form -> form.loginPage("/login").usernameParameter("email")
                        .failureHandler((request, response, erro) -> {
                            String origem = request.getParameter("origemPerfil");
                            String rota = Arrays.stream(PerfilUsuario.values())
                                    .filter(perfil -> perfil.getRota().equals(origem))
                                    .findFirst().map(perfil -> "/" + perfil.getRota()).orElse("");
                            response.sendRedirect(request.getContextPath() + "/login" + rota + "?erro");
                        })
                        .defaultSuccessUrl("/", false))
                .logout(saida -> saida.logoutSuccessUrl("/login?saiu"))
                .exceptionHandling(config -> config.authenticationEntryPoint(semSessao)
                        .accessDeniedHandler((request, response, erro) -> {
                            var autenticacao = SecurityContextHolder.getContext().getAuthentication();
                            if (!sessoes.isAuthenticated(autenticacao)
                                    && !caminhos.matcher("/login/**").matches(request)
                                    && !caminhos.matcher("/cadastro/**").matches(request)) {
                                semSessao.commence(request, response,
                                        new AuthenticationCredentialsNotFoundException("Autenticação necessária"));
                            } else {
                                erros.resolveException(request, response, null, erro);
                            }
                        }))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/login", "/login/**", "/cadastro", "/cadastro/**",
                                "/js/**", "/css/**", "/error").permitAll()
                        .requestMatchers("/administracao/**").hasRole("ADMINISTRACAO")
                        .anyRequest().authenticated())
                .build();
    }
}
