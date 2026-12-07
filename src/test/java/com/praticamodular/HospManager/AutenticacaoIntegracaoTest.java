package com.praticamodular.HospManager;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.bson.Document;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest(properties = {
        "hospmanager.admin.email=admin@example.test",
        "hospmanager.admin.convite=primeiro-convite-administrativo-de-teste"
})
@AutoConfigureMockMvc
@EnabledIfSystemProperty(named = "hospmanager.mongo.integracao", matches = "true")
class AutenticacaoIntegracaoTest {
    private static final String BASE = "hospmanager_auth_" + UUID.randomUUID().toString().replace("-", "");
    private static final String ADMIN = "admin@example.test";
    private static final String SENHA = "Senha-nova-123";
    private static final String CONVITE_ADMIN = "primeiro-convite-administrativo-de-teste";

    @DynamicPropertySource
    static void baseLocal(DynamicPropertyRegistry propriedades) {
        propriedades.add("spring.mongodb.uri", () -> "mongodb://127.0.0.1:"
                + Integer.getInteger("hospmanager.mongo.porta", 27017) + "/" + BASE + "?serverSelectionTimeoutMS=3000");
        propriedades.add("spring.mongodb.database", () -> BASE);
    }

    @Autowired private MockMvc http;
    @Autowired private MongoTemplate mongo;
    @Autowired private PasswordEncoder encoder;

    @AfterAll
    static void removerBaseTemporaria(@Autowired MongoTemplate mongo) {
        mongo.getDb().drop();
    }

    @Test
    void redirecionaPaginasEPreservaErrosJsonParaChamadasDaApi() throws Exception {
        http.perform(get("/pacientes.html")).andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
        http.perform(get("/pacientes")).andExpect(status().isUnauthorized())
                .andExpect(header().doesNotExist("WWW-Authenticate"))
                .andExpect(jsonPath("$.mensagem").value("Autenticação necessária"));
        http.perform(post("/quartos")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
        http.perform(post("/administracao/acessos")).andExpect(redirectedUrl("/login"));
        http.perform(get("/login/profissional")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Profissional de saúde")))
                .andExpect(content().string(containsString("name=\"_csrf\"")));
        http.perform(get("/cadastro")).andExpect(status().isOk())
                .andExpect(content().string(containsString("/cadastro/administracao")))
                .andExpect(content().string(containsString("/cadastro/recepcao")))
                .andExpect(content().string(containsString("/cadastro/profissional")));
        http.perform(post("/cadastro/administracao")).andExpect(status().isForbidden());
        http.perform(post("/cadastro/administracao").with(csrf())).andExpect(status().isOk())
                .andExpect(content().string(containsString("Informe seu nome.")));
    }

    @Test
    void cadastraPerfisComConviteUsaSessaoEEncerraAcessoNoLogout() throws Exception {
        http.perform(cadastro("recepcao", ADMIN, "Administrador", CONVITE_ADMIN))
                .andExpect(content().string(containsString("Convite inválido")));
        http.perform(cadastro("administracao", ADMIN, "Administrador", CONVITE_ADMIN))
                .andExpect(redirectedUrl("/login/administracao?cadastro"));
        http.perform(cadastro("administracao", ADMIN, "Administrador", CONVITE_ADMIN))
                .andExpect(content().string(containsString("Convite inválido")));

        Document conta = mongo.getCollection("contas_usuarios").find(new Document("_id", ADMIN)).first();
        assertThat(conta).isNotNull();
        assertThat(conta.getString("senhaHash")).isNotEqualTo(SENHA);
        assertThat(encoder.matches(SENHA, conta.getString("senhaHash"))).isTrue();
        assertThat(conta).doesNotContainKeys("conviteHash", "conviteExpiraEm");

        MockHttpSession destino = (MockHttpSession) http.perform(get("/quartos.html"))
                .andReturn().getRequest().getSession(false);
        http.perform(post("/login").with(csrf()).session(destino).param("email", ADMIN)
                        .param("password", "incorreta").param("origemPerfil", "administracao"))
                .andExpect(redirectedUrl("/login/administracao?erro"));
        MockHttpSession admin = (MockHttpSession) http.perform(post("/login").with(csrf()).session(destino)
                        .param("email", "ADMIN@EXAMPLE.TEST").param("password", SENHA))
                .andExpect(redirectedUrl("http://localhost/quartos.html"))
                .andReturn().getRequest().getSession(false);
        http.perform(get("/quartos.html").session(admin)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Administrador")))
                .andExpect(content().string(containsString("Gerenciar acessos")))
                .andExpect(content().string(containsString("name=\"_csrf_header\"")))
                .andExpect(content().string(not(containsString("Dra. Maria Fernanda"))));
        http.perform(post("/quartos").session(admin)).andExpect(status().isForbidden());

        MockHttpSession recepcao = convidarECadastrar(admin, "RECEPCAO", "recepcao", "Rafael Recepção");
        MockHttpSession profissional = convidarECadastrar(admin, "PROFISSIONAL", "profissional", "Ana Clínica");
        http.perform(get("/administracao/acessos").session(recepcao)).andExpect(status().isForbidden());
        http.perform(get("/administracao/acessos").session(profissional)).andExpect(status().isForbidden());
        http.perform(get("/").session(recepcao)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Rafael Recepção")))
                .andExpect(content().string(not(containsString("Gerenciar acessos"))));
        http.perform(get("/api/dashboard").session(profissional)).andExpect(status().isOk());

        http.perform(post("/logout").session(profissional).with(csrf()))
                .andExpect(redirectedUrl("/login?saiu"));
        assertThat(profissional.isInvalid()).isTrue();
        http.perform(get("/")).andExpect(redirectedUrl("/login"));
    }

    private MockHttpSession convidarECadastrar(MockHttpSession admin, String perfil, String rota, String nome)
            throws Exception {
        String email = rota + "@example.test";
        String convite = (String) http.perform(post("/administracao/acessos").session(admin).with(csrf())
                        .param("email", email).param("perfil", perfil))
                .andExpect(redirectedUrl("/administracao/acessos"))
                .andReturn().getFlashMap().get("codigo");
        assertThat(convite).hasSize(43);
        http.perform(cadastro(rota, email, nome, convite)).andExpect(redirectedUrl("/login/" + rota + "?cadastro"));
        return (MockHttpSession) http.perform(post("/login").with(csrf()).param("email", email).param("password", SENHA))
                .andExpect(redirectedUrl("/")).andReturn().getRequest().getSession(false);
    }

    private MockHttpServletRequestBuilder cadastro(String perfil, String email, String nome, String convite) {
        return post("/cadastro/" + perfil).with(csrf()).param("nome", nome).param("email", email)
                .param("senha", SENHA).param("confirmacaoSenha", SENHA).param("convite", convite);
    }
}
