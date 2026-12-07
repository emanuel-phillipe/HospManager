package com.praticamodular.HospManager.model.enums;

public enum PerfilUsuario {
    ADMINISTRACAO("administracao", "Administração"),
    RECEPCAO("recepcao", "Recepção"),
    PROFISSIONAL("profissional", "Profissional de saúde");

    private final String rota;
    private final String rotulo;

    PerfilUsuario(String rota, String rotulo) {
        this.rota = rota;
        this.rotulo = rotulo;
    }

    public String getRota() { return rota; }
    public String getRotulo() { return rotulo; }
}
