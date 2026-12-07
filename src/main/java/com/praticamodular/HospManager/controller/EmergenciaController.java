package com.praticamodular.HospManager.controller;
import java.util.List;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import jakarta.validation.Valid;
import com.praticamodular.HospManager.dto.*;
import com.praticamodular.HospManager.service.ModalidadeAtendimentoService;
@io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "basicAuth")
@RestController
@RequestMapping("/emergencias")
public class EmergenciaController {
    private final ModalidadeAtendimentoService service;
    public EmergenciaController(ModalidadeAtendimentoService service) { this.service = service; }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public AtendimentoResumoResponse receber(@Valid @RequestBody EmergenciaRequest dados) { return service.receber(dados); }
    @GetMapping
    public List<AtendimentoResumoResponse> listar() { return service.listarEmergencias(); }
    @GetMapping("/{id}")
    public AtendimentoResumoResponse buscar(@PathVariable String id) { return service.buscarEmergencia(id); }
    @PostMapping("/chamar-proximo")
    public AtendimentoResumoResponse chamar(@Valid @RequestBody ResponsavelRequest dados) { return service.chamarProximo(dados.profissionalId()); }
    @PatchMapping("/{id}/concluir")
    public AtendimentoResumoResponse concluir(@PathVariable String id, @Valid @RequestBody ConclusaoConsultaRequest dados) {
        return service.concluirEmergencia(id, dados.observacoes());
    }
}
