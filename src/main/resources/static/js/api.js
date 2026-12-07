// Funções compartilhadas pelas telas que consomem a API.

// Faz a requisição e, em caso de recusa, lança um Error com o motivo devolvido pela API.
async function api(url, metodo = 'GET', corpo) {
    const headers = { Accept: 'application/json' };
    const temCorpo = corpo != null;
    if (temCorpo) headers['Content-Type'] = 'application/json';
    if (!['GET', 'HEAD', 'OPTIONS'].includes(metodo.toUpperCase())) {
        const token = document.querySelector('meta[name="_csrf"]')?.content;
        const cabecalho = document.querySelector('meta[name="_csrf_header"]')?.content;
        if (token && cabecalho) headers[cabecalho] = token;
    }

    let resposta;
    try {
        resposta = await fetch(url, {
            method: metodo,
            headers,
            body: temCorpo ? JSON.stringify(corpo) : undefined
        });
    } catch (erro) {
        throw new Error('Não foi possível conectar à API.', { cause: erro });
    }

    if (resposta.status === 401) window.location.reload();
    if (resposta.status === 204) return null;
    const dados = await resposta.json().catch(() => null);
    if (!resposta.ok) {
        const detalhes = Array.isArray(dados?.detalhes) ? dados.detalhes : [];
        const motivo = dados?.mensagem || 'Falha na requisição';
        const mensagem = [motivo, ...detalhes.map(d => d.mensagem)].join('. ');
        const erro = new Error(`${mensagem} (HTTP ${resposta.status})`);
        erro.status = resposta.status;
        erro.detalhes = detalhes;
        throw erro;
    }
    if (dados === null) throw new Error('Resposta inválida da API.');
    return dados;
}

async function listarTodos(url) {
    const rota = new URL(url, window.location.origin);
    rota.searchParams.set('page', '0');
    const primeira = await api(rota.pathname + rota.search);
    if (Array.isArray(primeira)) return primeira;

    const itens = [...primeira.content];
    const totalPaginas = primeira.page?.totalPages ?? primeira.totalPages ?? 1;
    for (let pagina = 1; pagina < totalPaginas; pagina++) {
        rota.searchParams.set('page', pagina);
        const resultado = await api(rota.pathname + rota.search);
        itens.push(...resultado.content);
    }
    return itens;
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
