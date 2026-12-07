package com.praticamodular.HospManager.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.praticamodular.HospManager.service.UsuarioAutenticado;

@ControllerAdvice(assignableTypes = {PaginaController.class, AutenticacaoController.class})
public class UsuarioNasPaginas {
    @ModelAttribute("usuarioAtual")
    public UsuarioAutenticado usuarioAtual(@AuthenticationPrincipal UsuarioAutenticado usuario) {
        return usuario;
    }
}
