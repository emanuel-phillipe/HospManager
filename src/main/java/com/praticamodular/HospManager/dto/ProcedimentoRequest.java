package com.praticamodular.HospManager.dto;
import java.time.LocalDate;
import java.time.LocalTime;
import jakarta.validation.constraints.*;
import com.praticamodular.HospManager.model.enums.TipoCirurgia;
public record ProcedimentoRequest(@NotBlank String pacienteId, @NotBlank String cirurgiaoId,
        @NotNull LocalDate data, @NotNull LocalTime horario, @NotBlank String descricao,
        @NotNull TipoCirurgia tipoCirurgia, String observacoes, String observacoesPreOperatorias,
        @NotBlank String sala, @NotNull LocalTime horarioFim) {}
