const pacienteHistorico = document.getElementById('pacienteHistorico');
const estadoHistorico = document.getElementById('estadoHistorico');
const painelHistorico = document.getElementById('historicoPaciente');
let ultimaConsultaHistorico = 0;

function dataHistorico(valor) {
    if (!valor) return '';
    const [dia, hora] = valor.split('T');
    return [dia.split('-').reverse().join('/'), hora?.slice(0, 5)].filter(Boolean).join(' às ');
}

function listaHistorico(id, itens, extrair) {
    const linhas = itens.map(item => {
        const [titulo, detalhes, descricao] = extrair(item);
        return `<li class="py-3 text-sm">
            <p class="font-semibold">${escapar(titulo)}</p>
            <p class="text-slate-600">${escapar(detalhes.filter(Boolean).join(' · '))}</p>
            <p class="whitespace-pre-wrap">${escapar(descricao)}</p>
        </li>`;
    });
    document.getElementById(id).innerHTML = linhas.join('') ||
        '<li class="py-3 text-sm text-slate-500">Nenhum registro.</li>';
}

function desenharHistorico(dados) {
    document.getElementById('nomeHistorico').textContent = dados.paciente.nome;
    const registros = [...dados.registros].sort((a, b) => (b.dataHora ?? '').localeCompare(a.dataHora ?? ''));
    listaHistorico('registrosHistorico', registros, registro => [
        registro.tipo,
        [dataHistorico(registro.dataHora), registro.atendimentoId, registro.internacaoId],
        registro.descricao
    ]);
    listaHistorico('consultasHistorico', dados.consultas, consulta => [
        consulta.motivo || 'Consulta',
        [dataHistorico(consulta.data), consulta.horario?.slice(0, 5), consulta.status, consulta.especialidade],
        consulta.observacoes
    ]);
    listaHistorico('internacoesHistorico', dados.internacoes, internacao => [
        internacao.numeroQuarto ? 'Quarto ' + internacao.numeroQuarto : 'Internação',
        [dataHistorico(internacao.dataEntrada), internacao.status,
            internacao.dataEfetivaAlta && 'Alta em ' + dataHistorico(internacao.dataEfetivaAlta)],
        internacao.observacoes
    ]);
    listaHistorico('outrosAtendimentosHistorico', dados.atendimentos.filter(item => item.modalidade), item => [
        item.descricao || (item.modalidade === 'AtendimentoEmergencia' ? 'Emergência' : 'Procedimento cirúrgico'),
        [dataHistorico(item.data), item.horario?.slice(0, 5), item.status, item.prioridade],
        item.observacoes
    ]);
    painelHistorico.classList.remove('hidden');
}

async function carregarHistorico(id) {
    const consulta = ++ultimaConsultaHistorico;
    painelHistorico.classList.add('hidden');
    mostrarErro('erroHistorico', '');
    estadoHistorico.textContent = id ? 'Carregando prontuário…' : '';
    if (!id) return;

    try {
        const dados = await api('/pacientes/' + encodeURIComponent(id) + '/historico');
        if (consulta === ultimaConsultaHistorico) desenharHistorico(dados);
    } catch (erro) {
        if (consulta === ultimaConsultaHistorico) mostrarErro('erroHistorico', erro.message);
    } finally {
        if (consulta === ultimaConsultaHistorico) estadoHistorico.textContent = '';
    }
}

async function iniciarHistorico() {
    const id = new URLSearchParams(window.location.search).get('pacienteId');
    pacienteHistorico.disabled = true;
    try {
        const pacientes = await listarTodos('/pacientes?size=100&sort=nome');
        for (const paciente of pacientes) {
            pacienteHistorico.add(new Option(paciente.nome, paciente.id));
        }
        if (id && !pacientes.some(paciente => paciente.id === id)) {
            pacienteHistorico.add(new Option('Paciente do link', id));
        }
        pacienteHistorico.value = id || '';
    } catch (erro) {
        mostrarErro('erroHistorico', erro.message);
    } finally {
        pacienteHistorico.disabled = false;
    }
    if (id) await carregarHistorico(id);
}

pacienteHistorico.addEventListener('change', () => carregarHistorico(pacienteHistorico.value));
iniciarHistorico();
