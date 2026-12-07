package com.praticamodular.HospManager.dto;
import jakarta.validation.constraints.NotBlank;
public record ResponsavelRequest(@NotBlank String profissionalId) {}
