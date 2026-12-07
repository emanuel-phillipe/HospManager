package com.praticamodular.HospManager;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import com.praticamodular.HospManager.model.Atendimento;
import com.praticamodular.HospManager.model.ContaUsuario;
import com.praticamodular.HospManager.model.AtendimentoEmergencia;
import com.praticamodular.HospManager.model.ConsultaRotina;
import com.praticamodular.HospManager.model.Internacao;
import com.praticamodular.HospManager.model.MedicoClinicoGeral;
import com.praticamodular.HospManager.model.Paciente;
import com.praticamodular.HospManager.model.ProcedimentoCirurgico;
import com.praticamodular.HospManager.model.Quarto;
import com.praticamodular.HospManager.model.enums.PerfilUsuario;
import com.praticamodular.HospManager.model.enums.StatusConsulta;
import com.praticamodular.HospManager.model.enums.StatusEmergencia;
import com.praticamodular.HospManager.model.enums.StatusInternacao;
import com.praticamodular.HospManager.model.enums.StatusProcedimento;
import com.praticamodular.HospManager.service.UsuarioAutenticado;

@SpringBootTest
@AutoConfigureMockMvc
@EnabledIfSystemProperty(named = "hospmanager.mongo.integracao", matches = "true")
class DashboardIntegracaoTest {
    private static final String BASE = "hospmanager_teste_" + UUID.randomUUID().toString().replace("-", "");
    private static final UsuarioAutenticado USUARIO = new UsuarioAutenticado(
            new ContaUsuario("teste@example.com", "Usuário de teste", "senha-de-teste", PerfilUsuario.ADMINISTRACAO));
    private static final String QUARTO = """
            {"numero":101,"andar":1,"capacidadeMaxima":1,"tipo":"APARTAMENTO"}
            """;

    @DynamicPropertySource
    static void baseLocal(DynamicPropertyRegistry propriedades) {
        propriedades.add("spring.mongodb.uri", () -> "mongodb://127.0.0.1:"
                + Integer.getInteger("hospmanager.mongo.porta", 27017) + "/" + BASE + "?serverSelectionTimeoutMS=3000");
        propriedades.add("spring.mongodb.database", () -> BASE);
    }

    @Autowired private MockMvc http;
    @Autowired private MongoTemplate mongo;

    @AfterAll
    static void removerBaseTemporaria(@Autowired MongoTemplate mongo) {
        mongo.getDb().drop();
    }

    @Test
    void dadosPersistidosEAtualizacoesChegamAoDashboard() throws Exception {
        http.perform(get("/").with(user(USUARIO))).andExpect(status().isOk())
                .andExpect(content().string(containsString("id=\"consultasRealizadas\"")))
                .andExpect(content().string(containsString("/js/dashboard.js")));
        http.perform(get("/js/dashboard.js")).andExpect(status().isOk())
                .andExpect(content().string(containsString("/api/dashboard?")));

        MedicoClinicoGeral profissional = new MedicoClinicoGeral();
        profissional.setId("profissional-teste");
        profissional.setNome("Ana Teste");
        profissional.setAtivo(true);
        mongo.save(profissional);
        salvarAtendimento(new ConsultaRotina(), "consulta-inicial", "2026-10-01", StatusConsulta.CONCLUIDA, "medicoId");
        salvarAtendimento(new ConsultaRotina(), "consulta-final", "2026-10-31", StatusConsulta.CONCLUIDA, "medicoId");
        salvarAtendimento(new ConsultaRotina(), "consulta-pendente", "2026-10-17", StatusConsulta.AGENDADA, "medicoId");
        salvarAtendimento(new ConsultaRotina(), "consulta-fora", "2026-11-01", StatusConsulta.CONCLUIDA, "medicoId");
        salvarAtendimento(new AtendimentoEmergencia(), "emergencia-1", "2026-10-21", StatusEmergencia.CONCLUIDO, "medicoId");
        salvarAtendimento(new ProcedimentoCirurgico(), "procedimento-1", "2026-10-11", StatusProcedimento.CONCLUIDO, "cirurgiaoId");
        Paciente paciente = new Paciente();
        paciente.setId("paciente-teste");
        paciente.setAtivo(true);
        mongo.save(paciente);

        http.perform(post("/quartos").with(user(USUARIO)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(QUARTO))
                .andExpect(status().isCreated());
        var quarto = mongo.findAll(Quarto.class).getFirst();

        http.perform(get("/api/dashboard?inicio=2026-10-01&fim=2026-10-31").with(user(USUARIO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.consultasRealizadas").value(2))
                .andExpect(jsonPath("$.atendimentosPorModalidade.EMERGENCIA").value(1))
                .andExpect(jsonPath("$.atendimentosPorModalidade.PROCEDIMENTO_CIRURGICO").value(1))
                .andExpect(jsonPath("$.atendimentosPorProfissional[0].nome").value("Ana Teste"))
                .andExpect(jsonPath("$.atendimentosPorProfissional[0].total").value(4))
                .andExpect(jsonPath("$.pacientesAtivos").value(1))
                .andExpect(jsonPath("$.quartos.disponiveis").value(1))
                .andExpect(jsonPath("$.quartos.ocupados").value(0));

        Internacao internacao = new Internacao();
        internacao.setPacienteId(paciente.getId());
        internacao.setQuartoId(quarto.getId());
        internacao.setStatus(StatusInternacao.ATIVA);
        mongo.save(internacao);

        http.perform(get("/api/dashboard?inicio=2026-10-31&fim=2026-10-31").with(user(USUARIO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.consultasRealizadas").value(1))
                .andExpect(jsonPath("$.internacoesAtivas").value(1))
                .andExpect(jsonPath("$.quartos.disponiveis").value(0))
                .andExpect(jsonPath("$.quartos.leitosOcupados").value(1))
                .andExpect(jsonPath("$.quartos.ocupados").value(1));

        http.perform(post("/quartos").with(user(USUARIO)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(QUARTO))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.mensagem").value("Já existe um quarto com este número"));
    }

    @Test
    void errosHttpUsamOContratoCompartilhadoPelasTelas() throws Exception {
        http.perform(get("/api/dashboard"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().doesNotExist("WWW-Authenticate"))
                .andExpect(jsonPath("$.mensagem").value("Autenticação necessária"));
        http.perform(get("/quartos/inexistente").with(user(USUARIO)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensagem").value("Quarto não encontrado"));
        http.perform(get("/api/dashboard?inicio=2026-15-01").with(user(USUARIO)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("Parâmetro inválido: inicio"));
        http.perform(get("/api/dashboard?inicio=2026-10-31&fim=2026-10-01").with(user(USUARIO)))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.mensagem").value("A data inicial deve ser anterior ou igual à data final"));
        http.perform(post("/quartos").with(user(USUARIO)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(QUARTO.replace("101", "0")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalhes[0].campo").value("numero"));
    }

    private void salvarAtendimento(Atendimento item, String id, String data, Enum<?> status, String responsavel) {
        item.setId(id);
        item.setData(LocalDate.parse(data));
        ReflectionTestUtils.setField(item, "status", status);
        ReflectionTestUtils.setField(item, responsavel, "profissional-teste");
        mongo.save(item);
    }
}
