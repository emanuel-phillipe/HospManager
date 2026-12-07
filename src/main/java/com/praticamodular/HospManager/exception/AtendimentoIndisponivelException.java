package com.praticamodular.HospManager.exception;

/** Profissional, paciente ou recurso sem disponibilidade no horário pedido (HTTP 409). */
public class AtendimentoIndisponivelException extends ConflitoException {
    public AtendimentoIndisponivelException(String mensagem) { super(mensagem); }
}
