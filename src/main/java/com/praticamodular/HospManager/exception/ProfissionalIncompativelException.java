package com.praticamodular.HospManager.exception;

/** Profissional sem a especialidade ou habilitação exigida pelo atendimento (HTTP 422). */
public class ProfissionalIncompativelException extends RegraNegocioException {
    public ProfissionalIncompativelException(String mensagem) { super(mensagem); }
}
