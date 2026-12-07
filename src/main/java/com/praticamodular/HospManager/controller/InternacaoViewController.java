package com.praticamodular.HospManager.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class InternacaoViewController {

    @GetMapping("/internacoes.html")
    public String internacoes() {
        return "internacoes";
    }

    @GetMapping("/quartos.html")
    public String quartos() {
        return "quartos";
    }

    @GetMapping("/pacientes.html")
    public String pacientes() {
        return "pacientes";
    }
}