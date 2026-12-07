package com.praticamodular.HospManager.model;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.annotation.Transient;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import com.praticamodular.HospManager.model.enums.Especialidade;

@Document("profissionais")
public abstract class ProfissionalSaude extends Pessoa {

    @Indexed(unique = true)
    protected String registroProfissional;
    private Especialidade especialidade;
    protected List<Disponibilidade> disponibilidades = new ArrayList<>();
    private boolean ativo = true;

    public String getRegistroProfissional() {
        return registroProfissional;
    }

    public void setRegistroProfissional(String registroProfissional) {
        this.registroProfissional = registroProfissional;
    }

    public Especialidade getEspecialidade() {
        return especialidade;
    }

    public void setEspecialidade(Especialidade especialidade) {
        this.especialidade = especialidade;
    }

    public List<Disponibilidade> getDisponibilidades() {
        return disponibilidades;
    }

    public void setDisponibilidades(List<Disponibilidade> disponibilidades) {
        this.disponibilidades = disponibilidades;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public void setAtivo(boolean ativo) {
        this.ativo = ativo;
    }

    public boolean estaDisponivel(Disponibilidade disponibilidade) {
        if (disponibilidades == null) {
            return false;
        }

        return disponibilidades.contains(disponibilidade);
    }

    public boolean possuiConflito() {
        if (disponibilidades == null) {
            return false;
        }

        for (int i = 0; i < disponibilidades.size(); i++) {
            for (int j = i + 1; j < disponibilidades.size(); j++) {

                if (disponibilidades.get(i)
                        .conflitaCom(disponibilidades.get(j))) {
                    return true;
                }
            }
        }

        return false;
    }

    public abstract String getAtuacao();

    public boolean estaDisponivel(LocalDate data, LocalTime horario) {
        return disponibilidades != null && disponibilidades.stream().anyMatch(d -> d.cobre(data, horario));
    }

    /** O atendimento inteiro precisa caber no expediente, não apenas o horário de início. */
    public boolean estaDisponivel(LocalDate data, LocalTime horario, int duracaoMinutos) {
        return disponibilidades != null
                && disponibilidades.stream().anyMatch(d -> d.cobre(data, horario, duracaoMinutos));
    }

    @Transient
    private final List<Atendimento> atendimentos = new ArrayList<>();

    public List<Atendimento> getAtendimentos() { return List.copyOf(atendimentos); }

    public void carregarAgenda(List<? extends Atendimento> agenda) {
        atendimentos.clear();
        atendimentos.addAll(agenda);
    }

    public void registrarAtendimento(Atendimento atendimento) {
        if (atendimento == null) {
            throw new IllegalArgumentException("Atendimento é obrigatório");
        }
        if (!atendimentos.contains(atendimento)) atendimentos.add(atendimento);
    }

    public boolean possuiAtendimentoEmAndamento(String ignorarId) {
        return atendimentos.stream().filter(a -> ignorarId == null || !ignorarId.equals(a.getId()))
                .anyMatch(Atendimento::estaEmAndamento);
    }

    public boolean possuiConflito(LocalDate data, LocalTime horario) {
        return possuiConflito(data, horario, null);
    }

    public boolean possuiConflito(LocalDate data, LocalTime horario, String ignorarId) {
        return possuiConflito(data, horario, Atendimento.DURACAO_PADRAO_MINUTOS, ignorarId);
    }

    public boolean possuiConflito(LocalDate data, LocalTime horario, int duracaoMinutos, String ignorarId) {
        return atendimentos.stream().filter(a -> ignorarId == null || !ignorarId.equals(a.getId()))
                .anyMatch(a -> a.ocupa(data, horario, duracaoMinutos));
    }
}
