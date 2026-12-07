package com.praticamodular.HospManager.dto;
import jakarta.validation.constraints.*;
import com.praticamodular.HospManager.model.enums.PrioridadeEmergencia;
public record EmergenciaRequest(@NotBlank String pacienteId, @NotNull PrioridadeEmergencia prioridade, String observacoes) {}
