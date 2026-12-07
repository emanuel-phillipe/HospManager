package com.praticamodular.HospManager.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import com.praticamodular.HospManager.model.enums.PerfilUsuario;

@Document("contas_usuarios")
public record ContaUsuario(@Id String email, String nome, String senhaHash, PerfilUsuario perfil) {}
