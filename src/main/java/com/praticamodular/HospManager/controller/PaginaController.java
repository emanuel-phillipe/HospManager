package com.praticamodular.HospManager.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Rotas das páginas Thymeleaf do sistema. As APIs permanecem nos controllers REST. */
@Controller
public class PaginaController {
    @GetMapping({"/", "/index.html"}) public String inicio() { return "index"; }
    @GetMapping("/pacientes.html") public String pacientes() { return "pacientes"; }
    @GetMapping("/profissionais.html") public String profissionais() { return "profissionais"; }
    @GetMapping("/consultas.html") public String consultas() { return "consultas"; }
    @GetMapping("/internacoes.html") public String internacoes() { return "internacoes"; }
    @GetMapping("/quartos.html") public String quartos() { return "quartos"; }
    @GetMapping("/historico-medico.html") public String historico() { return "historico-medico"; }
    @GetMapping("/emergencias.html") public String emergencias() { return "emergencias"; }
    @GetMapping("/procedimentos.html") public String procedimentos() { return "procedimentos"; }
}
