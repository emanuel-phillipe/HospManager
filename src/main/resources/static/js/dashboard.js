const filtroDashboard = document.getElementById('filtroDashboard');
const estadoDashboard = document.getElementById('estadoDashboard');
const modalidades = {
    CONSULTA: 'Consultas',
    EMERGENCIA: 'Emergências',
    PROCEDIMENTO_CIRURGICO: 'Procedimentos cirúrgicos'
};
const indicadores = [
    'consultasRealizadas', 'pacientesAtivos', 'profissionaisAtivos', 'internacoesAtivas',
    'quartosDisponiveis', 'quartosOcupados', 'leitosDisponiveis', 'leitosOcupados'
];
const numeroDashboard = new Intl.NumberFormat('pt-BR');
let ultimaConsultaDashboard = 0;

function desenharDashboard(dados) {
    const valores = dados && {
        ...dados,
        quartosDisponiveis: dados.quartos.disponiveis,
        quartosOcupados: dados.quartos.ocupados,
        leitosDisponiveis: dados.quartos.leitosDisponiveis,
        leitosOcupados: dados.quartos.leitosOcupados
    };

    for (const id of indicadores) {
        document.getElementById(id).textContent = valores ? numeroDashboard.format(valores[id]) : '—';
    }

    document.getElementById('porModalidade').innerHTML = dados ? Object.entries(modalidades)
        .map(([chave, nome]) => `<div class="flex justify-between gap-3 py-2 text-sm">
            <dt>${nome}</dt><dd>${numeroDashboard.format(dados.atendimentosPorModalidade[chave])}</dd>
        </div>`).join('') : '';

    const linhas = dados?.atendimentosPorProfissional ?? [];
    document.getElementById('porProfissional').innerHTML = linhas.length ? linhas.map(linha =>
        `<tr><td class="py-2">${escapar(linha.nome)} <span class="text-xs text-slate-500">(${escapar(linha.profissionalId)})</span></td>
        <td class="py-2 text-right">${numeroDashboard.format(linha.total)}</td></tr>`).join('')
        : dados ? '<tr><td colspan="2" class="py-3 text-slate-500">Nenhum atendimento concluído com profissional no período.</td></tr>' : '';
}

async function carregarDashboard() {
    const consulta = ++ultimaConsultaDashboard;
    const parametros = new URLSearchParams();
    for (const [campo, valor] of new FormData(filtroDashboard)) {
        if (valor) parametros.set(campo, valor);
    }

    mostrarErro('erroDashboard', '');
    desenharDashboard(null);
    estadoDashboard.textContent = 'Carregando indicadores…';
    try {
        const dados = await api('/api/dashboard?' + parametros);
        if (consulta !== ultimaConsultaDashboard) return;
        desenharDashboard(dados);
        estadoDashboard.textContent = '';
    } catch (erro) {
        if (consulta !== ultimaConsultaDashboard) return;
        estadoDashboard.textContent = '';
        mostrarErro('erroDashboard', erro.message);
    }
}

filtroDashboard.addEventListener('submit', evento => {
    evento.preventDefault();
    carregarDashboard();
});
filtroDashboard.addEventListener('reset', () => queueMicrotask(carregarDashboard));
carregarDashboard();
