package com.praticamodular.HospManager.controller;
import java.util.List;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import jakarta.validation.Valid;
import com.praticamodular.HospManager.dto.*;
import com.praticamodular.HospManager.service.ModalidadeAtendimentoService;
@io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "basicAuth")
@RestController
@RequestMapping("/procedimentos")
public class ProcedimentoController {
    private final ModalidadeAtendimentoService service;
    public ProcedimentoController(ModalidadeAtendimentoService service) { this.service = service; }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public AtendimentoResumoResponse criar(@Valid @RequestBody ProcedimentoRequest dados) { return service.agendar(dados); }
    @GetMapping
    public List<AtendimentoResumoResponse> listar() { return service.listarProcedimentos(); }
    @GetMapping("/{id}")
    public AtendimentoResumoResponse buscar(@PathVariable String id) { return service.buscarProcedimento(id); }
    @PatchMapping("/{id}/iniciar")
    public AtendimentoResumoResponse iniciar(@PathVariable String id) { return service.iniciarProcedimento(id); }
    @PatchMapping("/{id}/cancelar")
    public AtendimentoResumoResponse cancelar(@PathVariable String id) { return service.cancelarProcedimento(id); }
    @PatchMapping("/{id}/pre-operatorio")
    public AtendimentoResumoResponse pre(@PathVariable String id, @Valid @RequestBody ConclusaoConsultaRequest dados) {
        return service.preOperatorio(id, dados.observacoes());
    }
    @PatchMapping("/{id}/concluir")
    public AtendimentoResumoResponse concluir(@PathVariable String id, @Valid @RequestBody ConclusaoConsultaRequest dados) {
        return service.concluirProcedimento(id, dados.observacoes());
    }
}
