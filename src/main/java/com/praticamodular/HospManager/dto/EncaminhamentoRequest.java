package com.praticamodular.HospManager.dto;
import jakarta.validation.constraints.*;
import com.praticamodular.HospManager.model.enums.Especialidade;
public record EncaminhamentoRequest(@NotBlank String pacienteId, @NotNull Especialidade especialidade) {}
