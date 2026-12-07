// Funções compartilhadas pelas telas que consomem a API.

// Faz a requisição e, em caso de recusa, lança um Error com o motivo devolvido pela API.
async function api(url, metodo = 'GET', corpo) {
    const resposta = await fetch(url, {
        method: metodo,
        headers: corpo ? { 'Content-Type': 'application/json' } : {},
        body: corpo ? JSON.stringify(corpo) : undefined
    });
    const texto = await resposta.text();
    let dados = null;
    try {
        dados = texto ? JSON.parse(texto) : null;
    } catch (e) {
        dados = null;
    }
    if (!resposta.ok) {
        const detalhes = ((dados && dados.detalhes) || []).map(d => d.mensagem).join('; ');
        const motivo = (dados && dados.mensagem) || 'Falha na requisição (HTTP ' + resposta.status + ')';
        throw new Error(detalhes ? motivo + ': ' + detalhes : motivo);
    }
    return dados;
}

// Evita que texto cadastrado seja interpretado como HTML.
function escapar(texto) {
    const div = document.createElement('div');
    div.textContent = texto == null ? '' : String(texto);
    return div.innerHTML.replace(/"/g, '&quot;');
}

// Mostra a mensagem no elemento informado; sem mensagem, esconde.
function mostrarErro(id, mensagem) {
    const caixa = document.getElementById(id);
    caixa.textContent = mensagem || '';
    caixa.classList.toggle('hidden', !mensagem);
}

const ESPECIALIDADES = {
    CLINICA_GERAL: 'Clínica Geral',
    CARDIOLOGIA: 'Cardiologia',
    DERMATOLOGIA: 'Dermatologia',
    NEUROLOGIA: 'Neurologia',
    ORTOPEDIA: 'Ortopedia',
    PEDIATRIA: 'Pediatria',
    GINECOLOGIA: 'Ginecologia',
    CIRURGIA_GERAL: 'Cirurgia Geral'
};
