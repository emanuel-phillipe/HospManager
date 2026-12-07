package com.praticamodular.HospManager.service;

import java.util.List;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;

import com.praticamodular.HospManager.model.ContaUsuario;
import com.praticamodular.HospManager.model.enums.PerfilUsuario;

public final class UsuarioAutenticado extends User {
    private final String nome;
    private final PerfilUsuario perfil;

    public UsuarioAutenticado(ContaUsuario conta) {
        super(conta.email(), conta.senhaHash(), List.of(new SimpleGrantedAuthority("ROLE_" + conta.perfil().name())));
        this.nome = conta.nome();
        this.perfil = conta.perfil();
    }

    public String getNome() { return nome; }
    public PerfilUsuario getPerfil() { return perfil; }
}
