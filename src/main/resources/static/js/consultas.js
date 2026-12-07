const STATUS = {
    AGENDADA: { nome: 'Agendada', cor: 'bg-blue-100 text-blue-800' },
    CONFIRMADA: { nome: 'Confirmada', cor: 'bg-indigo-100 text-indigo-800' },
    EM_ATENDIMENTO: { nome: 'Em Atendimento', cor: 'bg-amber-100 text-amber-800' },
    CONCLUIDA: { nome: 'Concluída', cor: 'bg-emerald-100 text-emerald-800' },
    CANCELADA: { nome: 'Cancelada', cor: 'bg-rose-100 text-rose-800' },
    NAO_COMPARECEU: { nome: 'Não Compareceu', cor: 'bg-slate-200 text-slate-700' }
};
// Ações que a API aceita em cada status; o rótulo vira botão na linha.
const ACOES = {
    AGENDADA: { confirmar: 'Confirmar', 'nao-compareceu': 'Não compareceu', cancelar: 'Cancelar' },
    CONFIRMADA: { iniciar: 'Iniciar', 'nao-compareceu': 'Não compareceu', cancelar: 'Cancelar' },
    EM_ATENDIMENTO: { concluir: 'Concluir' }
};

let consultas = [];
let pacientes = [];
let medicos = [];
let filtro = '';
let concluindo = null; // id da consulta aberta no modal de conclusão

async function carregar() {
    try {
        const [paginaConsultas, paginaPacientes, paginaMedicos] = await Promise.all([
            api('/consultas?size=200&sort=data,desc&sort=horario,desc'),
            api('/pacientes?size=200&sort=nome'),
            api('/profissionais?size=200&sort=nome')
        ]);
        consultas = paginaConsultas.content;
        pacientes = paginaPacientes.content;
        medicos = paginaMedicos.content;
        desenharOpcoes();
    } catch (erro) {
        mostrarErro('erroLista', erro.message);
    }
    desenharLista();
}

function desenharOpcoes() {
    const preencher = (id, vazio, opcoes) => {
        const select = document.getElementById(id);
        const atual = select.value;
        select.innerHTML = `<option value="">${vazio}</option>` + opcoes.join('');
        select.value = atual;
    };
    preencher('pacienteId', 'Selecione o paciente...', pacientes.map(p =>
        `<option value="${escapar(p.id)}">${escapar(p.nome)} (CPF: ${escapar(p.cpf)})</option>`));
    preencher('medicoId', 'Selecione o profissional...', medicos.map(m =>
        `<option value="${escapar(m.id)}">${escapar(m.nome)} - ${ESPECIALIDADES[m.especialidade]}</option>`));
}

function desenharLista() {
    const busca = document.getElementById('busca').value.trim().toLowerCase();
    const linhas = consultas.map(c => ({
        ...c,
        paciente: pacientes.find(p => p.id === c.pacienteId),
        medico: medicos.find(m => m.id === c.medicoId)
    })).filter(c => (!filtro || c.status === filtro)
        && ((c.paciente?.nome || '') + ' ' + (c.medico?.nome || '')).toLowerCase().includes(busca));

    document.getElementById('linhas').innerHTML = linhas.map(c => `
        <tr class="hover:bg-slate-50">
            <td class="px-5 py-4 text-xs font-medium">${c.data.split('-').reverse().join('/')} • ${c.horario.slice(0, 5)}</td>
            <td class="px-5 py-4 font-bold text-slate-900">${escapar(c.paciente?.nome || 'Paciente inativo')}</td>
            <td class="px-5 py-4">
                <div class="font-medium text-slate-800">${escapar(c.medico?.nome || 'Profissional inativo')}</div>
                <div class="text-xs text-blue-600">${c.tipo === 'ROTINA' ? 'Rotina' : ESPECIALIDADES[c.especialidade]}</div>
            </td>
            <td class="px-5 py-4 text-xs max-w-xs">${escapar(c.motivo)}</td>
            <td class="px-5 py-4"><span class="px-2.5 py-1 rounded-full text-xs font-semibold ${STATUS[c.status].cor}">${STATUS[c.status].nome}</span></td>
            <td class="px-5 py-4 text-xs max-w-xs">${escapar(c.observacoes || '-')}</td>
            <td class="px-5 py-4 text-right whitespace-nowrap">
                ${Object.entries(ACOES[c.status] || {}).map(([acao, rotulo]) =>
                    `<button data-id="${escapar(c.id)}" data-acao="${acao}" class="acao px-2 py-1 rounded text-xs font-semibold ${acao === 'cancelar'
                        ? 'text-rose-600 hover:text-rose-800' : 'text-blue-700 hover:bg-blue-50'}">${rotulo}</button>`).join('')}
            </td>
        </tr>`).join('')
        || '<tr><td colspan="7" class="px-5 py-6 text-center text-slate-500">Nenhuma consulta encontrada.</td></tr>';

    document.querySelectorAll('.acao').forEach(botao =>
        botao.addEventListener('click', () => executar(botao.dataset.id, botao.dataset.acao)));
}

function desenharFiltros() {
    const area = document.getElementById('filtros');
    const opcoes = [['', 'Todas'], ...Object.entries(STATUS).map(([valor, s]) => [valor, s.nome])];
    area.innerHTML = opcoes.map(([valor, nome]) =>
        `<button data-valor="${valor}" class="px-3 py-1.5 text-xs font-semibold rounded-lg ${valor === filtro
            ? 'bg-blue-600 text-white' : 'bg-slate-100 hover:bg-slate-200 text-slate-700'}">${nome}</button>`).join('');
    area.querySelectorAll('button').forEach(botao => botao.addEventListener('click', () => {
        filtro = botao.dataset.valor;
        desenharFiltros();
        desenharLista();
    }));
}

async function executar(id, acao) {
    mostrarErro('erroLista', '');
    if (acao === 'concluir') {
        concluindo = id;
        mostrarErro('erroConclusao', '');
        document.getElementById('formConclusao').reset();
        openModal('concludeModal');
        return;
    }
    try {
        await api('/consultas/' + id + '/' + acao, 'PATCH');
    } catch (erro) {
        mostrarErro('erroLista', erro.message);
    }
    await carregar();
}

// A especialidade só é pedida na consulta especializada.
function ajustarTipo() {
    const especializada = document.getElementById('tipo').value === 'ESPECIALIZADA';
    document.getElementById('campoEspecialidade').classList.toggle('hidden', !especializada);
    document.getElementById('especialidade').required = especializada;
}

async function agendar(evento) {
    evento.preventDefault();
    const form = evento.target;
    mostrarErro('erroAgendamento', '');
    try {
        await api('/consultas', 'POST', {
            tipo: form.tipo.value,
            pacienteId: form.pacienteId.value,
            medicoId: form.medicoId.value,
            data: form.data.value,
            horario: form.horario.value,
            motivo: form.motivo.value,
            especialidade: form.tipo.value === 'ESPECIALIZADA' ? form.especialidade.value : null
        });
        form.reset();
        ajustarTipo();
        closeModal('appointmentModal');
        await carregar();
    } catch (erro) {
        // O formulário continua aberto e preenchido para o usuário corrigir.
        mostrarErro('erroAgendamento', erro.message);
    }
}

async function concluir(evento) {
    evento.preventDefault();
    try {
        await api('/consultas/' + concluindo + '/concluir', 'PATCH', { observacoes: evento.target.observacoes.value });
        closeModal('concludeModal');
        await carregar();
    } catch (erro) {
        mostrarErro('erroConclusao', erro.message);
    }
}

document.getElementById('especialidade').innerHTML = Object.entries(ESPECIALIDADES)
    .filter(([valor]) => valor !== 'CLINICA_GERAL')
    .map(([valor, nome]) => `<option value="${valor}">${nome}</option>`).join('');
document.getElementById('busca').addEventListener('input', desenharLista);
document.getElementById('tipo').addEventListener('change', ajustarTipo);
document.getElementById('formAgendamento').addEventListener('submit', agendar);
document.getElementById('formConclusao').addEventListener('submit', concluir);
desenharFiltros();
ajustarTipo();
carregar();
