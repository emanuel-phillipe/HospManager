package com.praticamodular.HospManager.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.praticamodular.HospManager.dto.QuartoRequest;
import com.praticamodular.HospManager.dto.QuartoResponse;
import com.praticamodular.HospManager.service.QuartoService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "basicAuth")
@RestController
@RequestMapping("/quartos")
@Tag(name = "Quartos", description = "Cadastro de quartos e controle de vagas")
public class QuartoController {
    private final QuartoService service;

    public QuartoController(QuartoService service) {
        this.service = service;
    }

    @PostMapping
    @Operation(summary = "Cadastrar quarto")
    public ResponseEntity<QuartoResponse> criar(@Valid @RequestBody QuartoRequest dados) {
        QuartoResponse quarto = service.criar(dados);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}")
                .buildAndExpand(quarto.id()).toUri();
        return ResponseEntity.created(location).body(quarto);
    }

    @GetMapping
    @Operation(summary = "Listar quartos e ocupação atual")
    public List<QuartoResponse> listar() {
        return service.listar();
    }

    @GetMapping("/disponiveis")
    @Operation(summary = "Listar quartos que possuem vagas")
    public List<QuartoResponse> listarDisponiveis() {
        return service.listarDisponiveis();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Buscar quarto e verificar vagas")
    public QuartoResponse buscar(@PathVariable String id) {
        return service.buscar(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualizar quarto")
    public QuartoResponse atualizar(@PathVariable String id, @Valid @RequestBody QuartoRequest dados) {
        return service.atualizar(id, dados);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Excluir quarto sem histórico de internações")
    public ResponseEntity<Void> excluir(@PathVariable String id) {
        service.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
