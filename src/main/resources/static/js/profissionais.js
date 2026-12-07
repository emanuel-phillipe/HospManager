const DIAS = {
    MONDAY: 'Segunda-feira',
    TUESDAY: 'Terça-feira',
    WEDNESDAY: 'Quarta-feira',
    THURSDAY: 'Quinta-feira',
    FRIDAY: 'Sexta-feira',
    SATURDAY: 'Sábado',
    SUNDAY: 'Domingo'
};
const TIPOS = { CLINICO_GERAL: 'Clínico Geral', ESPECIALISTA: 'Especialista', CIRURGIAO: 'Cirurgião' };

let profissionais = [];
let filtro = '';
let selecionado = null; // profissional cujos horários estão sendo editados

async function carregar() {
    try {
        const pagina = await api('/profissionais?size=200&sort=nome');
        profissionais = pagina.content;
        mostrarErro('erroLista', '');
    } catch (erro) {
        mostrarErro('erroLista', erro.message);
    }
    desenharLista();
}

function periodo(d) {
    return d.horaInicio.slice(0, 5) + ' às ' + d.horaFim.slice(0, 5);
}

function ordenados(disponibilidades) {
    const dias = Object.keys(DIAS);
    return [...disponibilidades].sort((a, b) =>
        dias.indexOf(a.diaSemana) - dias.indexOf(b.diaSemana) || a.horaInicio.localeCompare(b.horaInicio));
}

function desenharLista() {
    const busca = document.getElementById('busca').value.trim().toLowerCase();
    const visiveis = profissionais.filter(p => (!filtro || p.especialidade === filtro)
        && (p.nome + ' ' + p.registroProfissional + ' ' + ESPECIALIDADES[p.especialidade]).toLowerCase().includes(busca));

    document.getElementById('lista').innerHTML = visiveis.map(p => `
        <div class="bg-white rounded-xl border border-slate-200 shadow-sm p-6">
            <h3 class="text-base font-bold text-slate-900">${escapar(p.nome)}</h3>
            <p class="text-xs text-blue-600 font-bold uppercase tracking-wide">${ESPECIALIDADES[p.especialidade]} · ${TIPOS[p.tipo]}</p>
            <p class="text-xs text-slate-500 font-mono mt-0.5">Registro: ${escapar(p.registroProfissional)}</p>
            <p class="text-xs text-slate-600 mt-3">${escapar(p.telefone)} · ${escapar(p.email)}</p>
            <div class="mt-4 bg-slate-50 rounded-lg p-3 border border-slate-200 space-y-1 text-xs">
                ${p.disponibilidades.length
                    ? ordenados(p.disponibilidades).map(d => `<div class="flex justify-between text-slate-600">
                        <span>${DIAS[d.diaSemana]}:</span><span class="font-mono font-medium text-slate-900">${periodo(d)}</span></div>`).join('')
                    : '<p class="text-amber-700">Sem disponibilidade cadastrada: não recebe agendamentos.</p>'}
            </div>
            <div class="mt-5 flex justify-end space-x-2 pt-3 border-t border-slate-100">
                <button data-id="${escapar(p.id)}" class="gerenciar px-3 py-1.5 text-xs font-semibold text-slate-700 bg-slate-100 hover:bg-slate-200 rounded-lg">Gerenciar Horários</button>
                <a href="consultas.html" class="px-3 py-1.5 text-xs font-semibold text-white bg-blue-600 hover:bg-blue-700 rounded-lg">Agendar Consulta</a>
            </div>
        </div>`).join('') || '<p class="text-sm text-slate-500">Nenhum profissional encontrado.</p>';

    document.querySelectorAll('.gerenciar').forEach(botao =>
        botao.addEventListener('click', () => abrirHorarios(botao.dataset.id)));
}

function desenharFiltros() {
    const opcoes = { '': 'Todas', ...ESPECIALIDADES };
    const area = document.getElementById('filtros');
    area.innerHTML = Object.entries(opcoes).map(([valor, nome]) =>
        `<button data-valor="${valor}" class="px-2.5 py-1.5 text-xs font-semibold rounded-lg ${valor === filtro
            ? 'bg-blue-600 text-white' : 'bg-slate-100 hover:bg-slate-200 text-slate-700'}">${nome}</button>`).join('');
    area.querySelectorAll('button').forEach(botao => botao.addEventListener('click', () => {
        filtro = botao.dataset.valor;
        desenharFiltros();
        desenharLista();
    }));
}

// Clínico geral e cirurgião têm especialidade fixa; o especialista escolhe entre as demais.
function ajustarEspecialidades() {
    const tipo = document.getElementById('tipo').value;
    const permitidas = tipo === 'CLINICO_GERAL' ? ['CLINICA_GERAL']
        : tipo === 'CIRURGIAO' ? ['CIRURGIA_GERAL']
        : Object.keys(ESPECIALIDADES).filter(e => e !== 'CLINICA_GERAL' && e !== 'CIRURGIA_GERAL');
    document.getElementById('especialidade').innerHTML =
        permitidas.map(e => `<option value="${e}">${ESPECIALIDADES[e]}</option>`).join('');
}

async function cadastrar(evento) {
    evento.preventDefault();
    const form = evento.target;
    try {
        await api('/profissionais', 'POST', {
            nome: form.nome.value,
            registroProfissional: form.registroProfissional.value,
            telefone: form.telefone.value,
            email: form.email.value,
            tipo: form.tipo.value,
            especialidade: form.especialidade.value,
            disponibilidades: []
        });
        form.reset();
        ajustarEspecialidades();
        mostrarErro('erroCadastro', '');
        closeModal('doctorModal');
        await carregar();
    } catch (erro) {
        mostrarErro('erroCadastro', erro.message);
    }
}

function abrirHorarios(id) {
    selecionado = profissionais.find(p => p.id === id);
    mostrarErro('erroHorario', '');
    desenharHorarios();
    openModal('availabilityModal');
}

function desenharHorarios() {
    document.getElementById('nomeHorarios').textContent = selecionado.nome;
    const area = document.getElementById('horarios');
    const lista = ordenados(selecionado.disponibilidades);
    area.innerHTML = lista.map((d, i) => `<div class="flex justify-between items-center">
            <span>${DIAS[d.diaSemana]}: <span class="font-mono">${periodo(d)}</span></span>
            <button type="button" data-indice="${i}" class="text-rose-600 hover:text-rose-800 font-medium">Remover</button>
        </div>`).join('') || '<p class="text-slate-500">Nenhum período cadastrado.</p>';
    area.querySelectorAll('button').forEach(botao => botao.addEventListener('click', () =>
        salvarHorarios(lista.filter((_, i) => i !== Number(botao.dataset.indice)))));
}

// A API não tem rota só de disponibilidade: envia o cadastro completo com a nova lista.
async function salvarHorarios(disponibilidades) {
    const { id, ativo, ...cadastro } = selecionado;
    try {
        selecionado = await api('/profissionais/' + id, 'PUT', { ...cadastro, disponibilidades });
        mostrarErro('erroHorario', '');
        desenharHorarios();
        await carregar();
    } catch (erro) {
        mostrarErro('erroHorario', erro.message);
    }
}

function adicionarHorario(evento) {
    evento.preventDefault();
    const form = evento.target;
    salvarHorarios([...selecionado.disponibilidades, {
        diaSemana: form.diaSemana.value,
        horaInicio: form.horaInicio.value,
        horaFim: form.horaFim.value
    }]);
}

document.getElementById('busca').addEventListener('input', desenharLista);
document.getElementById('tipo').addEventListener('change', ajustarEspecialidades);
document.getElementById('formCadastro').addEventListener('submit', cadastrar);
document.getElementById('formHorario').addEventListener('submit', adicionarHorario);
desenharFiltros();
ajustarEspecialidades();
carregar();
