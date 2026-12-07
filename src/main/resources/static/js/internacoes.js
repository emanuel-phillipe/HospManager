
let internacoes = [];
let pacientes = [];
let profissionais = [];
let quartos = [];

let filtroAtual = "";
let internacaoSelecionada = null;

const tabela = document.getElementById("tabelaInternacoes");
const formAdmissao = document.getElementById("formAdmissao");
const formAlta = document.getElementById("formAlta");

// Funções auxiliares

function hoje() {
    return new Date().toLocaleDateString("sv-SE");
}

function formatarData(data) {
    return data ? data.split("-").reverse().join("/") : "-";
}

function escapar(valor) {
    const elemento = document.createElement("div");
    elemento.textContent = valor ?? "-";

    return elemento.innerHTML
        .replace(/"/g, "&quot;")
        .replace(/'/g, "&#39;");
}

function formatarEnum(valor) {
    if (!valor) return "-";

    return valor.toLowerCase()
        .replace(/_/g, " ")
        .replace(/^\w/, letra => letra.toUpperCase());
}

function openModal(id) {
    document.getElementById(id).classList.remove("hidden");
}

function closeModal(id) {
    document.getElementById(id).classList.add("hidden");
}

// Comunicação com a API

async function requisicao(url, metodo = "GET", dados = null) {
    const opcoes = {
        method: metodo,
        headers: {
            "Content-Type": "application/json",
            "Accept": "application/json"
        }
    };

    if (dados !== null) {
        opcoes.body = JSON.stringify(dados);
    }

    const resposta = await fetch(url, opcoes);
    const resultado = await resposta.json().catch(() => null);

    if (!resposta.ok) {
        throw new Error(
            resultado?.mensagem ||
            "Erro na operação: " + resposta.status
        );
    }

    if (resultado === null && resposta.status !== 204) {
        throw new Error("Resposta inválida da API.");
    }

    return resultado;
}

async function listarTodos(url) {
    const resultado = await requisicao(url);

    if (Array.isArray(resultado)) {
        return resultado;
    }

    const itens = [...(resultado.content || [])];

    const totalPaginas =
        resultado.totalPages ??
        resultado.page?.totalPages ??
        1;

    for (let pagina = 1; pagina < totalPaginas; pagina++) {
        const separador = url.includes("?") ? "&" : "?";

        const proximaPagina = await requisicao(
            url + separador + "page=" + pagina
        );

        itens.push(...(proximaPagina.content || []));
    }

    return itens;
}

// Listagem de internações

async function carregarInternacoes() {
    try {
        [
            internacoes,
            pacientes,
            profissionais,
            quartos
        ] = await Promise.all([
            listarTodos("/internacoes"),
            listarTodos("/pacientes"),
            listarTodos("/profissionais"),
            listarTodos("/quartos")
        ]);

        renderizarInternacoes();
        atualizarIndicadores();

    } catch (erro) {
        exibirMensagemTabela(erro.message, true);

        document.getElementById("totalAtivas").textContent = "--";
        document.getElementById("totalAltasHoje").textContent = "--";
        document.getElementById("totalVagas").textContent = "--";
        document.getElementById("capacidadeTotal").textContent =
            "Capacidade total: --";
        document.getElementById("permanenciaMedia").textContent =
            "-- dias";
    }
}

function exibirMensagemTabela(mensagem, erro = false) {
    tabela.replaceChildren();

    const linha = tabela.insertRow();
    const celula = linha.insertCell();

    celula.colSpan = 8;

    celula.className = erro
        ? "px-4 py-6 text-center text-rose-600"
        : "px-4 py-6 text-center text-slate-500";

    celula.textContent = mensagem;
}

function renderizarInternacoes() {
    const lista = internacoes.filter(internacao =>
        !filtroAtual || internacao.status === filtroAtual
    );

    tabela.replaceChildren();

    if (lista.length === 0) {
        exibirMensagemTabela("Nenhuma internação encontrada.");
        return;
    }

    lista.forEach(internacao => {
        tabela.appendChild(criarLinha(internacao));
    });
}

function criarLinha(internacao) {
    const paciente = pacientes.find(
        p => p.id === internacao.pacienteId
    );

    const profissional = profissionais.find(
        p => p.id === internacao.profissionalId
    );

    const quarto = quartos.find(
        q => q.id === internacao.quartoId
    );

    const ativa = internacao.status === "ATIVA";

    const altaHoje =
        ativa && internacao.dataPrevistaAlta === hoje();

    const nomePaciente =
        internacao.nomePaciente ??
        internacao.pacienteNome ??
        paciente?.nome ??
        internacao.pacienteId;

    const numeroQuarto =
        internacao.numeroQuarto ??
        internacao.quartoNumero ??
        quarto?.numero ??
        "-";

    const nomeProfissional =
        profissional?.nome ??
        internacao.profissionalId;

    const especialidade =
        profissional?.especialidade ??
        profissional?.especialidades;

    const textoEspecialidade = Array.isArray(especialidade)
        ? especialidade.map(formatarEnum).join(", ")
        : formatarEnum(especialidade);

    const observacoes = escapar(internacao.observacoes || "-");

    let textoStatus;
    let classeStatus;

    if (!ativa) {
        textoStatus = "Alta Hospitalar";
        classeStatus = "bg-slate-200 text-slate-700";
    } else if (altaHoje) {
        textoStatus = "Alta Prevista Hoje";
        classeStatus = "bg-amber-100 text-amber-800";
    } else {
        textoStatus = "Internação Ativa";
        classeStatus = "bg-emerald-100 text-emerald-800";
    }

    const linha = document.createElement("tr");

    linha.className = ativa
        ? "hover:bg-slate-50 transition"
        : "hover:bg-slate-50 transition bg-slate-50/40";

    linha.innerHTML = `
        <td class="px-4 py-3.5">
            <div class="font-bold ${ativa
                ? "text-indigo-700"
                : "text-slate-500"}">
                #${escapar(internacao.id.substring(0, 8))}
            </div>
            <div class="text-[11px] ${ativa
                ? "text-slate-600 font-medium"
                : "text-slate-500"}">
                ${formatarData(internacao.dataEntrada)}
            </div>
        </td>

        <td class="px-4 py-3.5">
            <div class="font-bold ${ativa
                ? "text-slate-900"
                : "text-slate-800"}">
                ${escapar(nomePaciente)}
            </div>
            <div class="text-[11px] text-slate-400">
                CPF: ${escapar(paciente?.cpf)}
            </div>
        </td>

        <td class="px-4 py-3.5">
            <div class="font-semibold ${ativa
                ? "text-slate-800"
                : "text-slate-600"}">
                Quarto ${escapar(numeroQuarto)}
            </div>
            <div class="text-[11px] ${ativa
                ? "text-slate-500"
                : "text-slate-400"}">
                ${quarto
                    ? escapar(quarto.andar) + "º Andar • " +
                      escapar(formatarEnum(quarto.tipo))
                    : "-"}
            </div>
        </td>

        <td class="px-4 py-3.5">
            <div class="font-medium ${ativa
                ? "text-slate-800"
                : "text-slate-700"}">
                ${escapar(nomeProfissional)}
            </div>
            <div class="text-[11px] ${ativa
                ? "text-blue-600 font-medium"
                : "text-slate-500"}">
                ${escapar(textoEspecialidade)}
            </div>
        </td>

        <td class="px-4 py-3.5">
            <div class="${ativa
                ? "text-slate-800 font-medium"
                : "text-[11px] text-slate-500"}">
                Prevista: ${formatarData(internacao.dataPrevistaAlta)}
                ${altaHoje ? "(Hoje)" : ""}
            </div>
            <div class="${ativa
                ? "text-amber-600 font-semibold text-[11px]"
                : "text-emerald-700 font-bold text-[11px]"}">
                ${ativa
                    ? "Efetiva: Em internação"
                    : "Alta: " + formatarData(internacao.dataEfetivaAlta)}
            </div>
        </td>

        <td class="px-4 py-3.5">
            <span class="inline-flex items-center px-2 py-0.5 rounded-full text-[11px] font-semibold ${classeStatus}">
                ${textoStatus}
            </span>
        </td>

        <td class="px-4 py-3.5 text-[11px] text-slate-500 max-w-xs truncate"
            title="${observacoes}">
            ${observacoes}
        </td>

        <td class="px-4 py-3.5 text-right space-x-1 whitespace-nowrap">
        </td>
    `;

    const acoes = linha.lastElementChild;

    if (ativa) {
        const botaoAlta = document.createElement("button");

        botaoAlta.textContent = "Alta";

        botaoAlta.className =
            "inline-flex items-center px-2 py-1 rounded " +
            "bg-amber-500 hover:bg-amber-600 text-white " +
            "text-[11px] font-semibold transition";

        botaoAlta.addEventListener("click", () => {
            abrirAlta(internacao);
        });

        acoes.appendChild(botaoAlta);
    }

    const linkHistorico = document.createElement("a");

    linkHistorico.href =
        "historico-medico.html?pacienteId=" +
        encodeURIComponent(internacao.pacienteId);

    linkHistorico.textContent = ativa
        ? "Prontuário"
        : "Histórico";

    linkHistorico.className = ativa
        ? "inline-flex items-center px-2 py-1 rounded bg-blue-50 text-blue-700 hover:bg-blue-100 text-[11px] font-semibold transition"
        : "inline-flex items-center px-2 py-1 rounded bg-slate-100 text-slate-700 hover:bg-slate-200 text-[11px] font-semibold transition";

    acoes.appendChild(linkHistorico);

    return linha;
}

// Indicadores

function atualizarIndicadores() {
    const ativas = internacoes.filter(
        i => i.status === "ATIVA"
    );

    const altasHoje = ativas.filter(
        i => i.dataPrevistaAlta === hoje()
    );

    const vagas = quartos.reduce(
        (total, quarto) =>
            total + quarto.vagasDisponiveis,
        0
    );

    const capacidade = quartos.reduce(
        (total, quarto) =>
            total + quarto.capacidadeMaxima,
        0
    );

    const encerradas = internacoes.filter(
        i => i.status === "ENCERRADA" &&
            i.dataEntrada &&
            i.dataEfetivaAlta
    );

    const totalDias = encerradas.reduce((total, i) => {
        const entrada = new Date(i.dataEntrada);
        const alta = new Date(i.dataEfetivaAlta);

        return total + (alta - entrada) / 86400000;
    }, 0);

    const media = encerradas.length
        ? (totalDias / encerradas.length).toFixed(1)
        : "0";

    document.getElementById("totalAtivas").textContent =
        ativas.length;

    document.getElementById("totalAltasHoje").textContent =
        altasHoje.length;

    document.getElementById("totalVagas").textContent =
        vagas;

    document.getElementById("capacidadeTotal").textContent =
        "Capacidade total: " + capacidade;

    document.getElementById("permanenciaMedia").textContent =
        media + " dias";
}

// Admissão de pacientes

function preencherSelect(id, itens, textoInicial, rotulo) {
    const select = document.getElementById(id);

    select.replaceChildren();
    select.add(new Option(textoInicial, ""));

    itens.forEach(item => {
        select.add(new Option(rotulo(item), item.id));
    });
}

async function abrirAdmissao() {
    const botao = document.getElementById("btnNovaInternacao");

    botao.disabled = true;

    try {
        const [
            pacientesDisponiveis,
            profissionaisDisponiveis,
            quartosDisponiveis
        ] = await Promise.all([
            listarTodos("/pacientes"),
            listarTodos("/profissionais"),
            listarTodos("/quartos/disponiveis")
        ]);

        formAdmissao.reset();

        preencherSelect(
            "pacienteId",
            pacientesDisponiveis.filter(p => p.ativo !== false),
            "Selecione o paciente...",
            p => p.nome + (p.cpf ? " (CPF: " + p.cpf + ")" : "")
        );

        preencherSelect(
            "profissionalId",
            profissionaisDisponiveis.filter(p => p.ativo !== false),
            "Selecione o médico...",
            p => p.nome
        );

        preencherSelect(
            "quartoId",
            quartosDisponiveis,
            "Selecione o quarto com vaga...",
            q => `Quarto ${q.numero} - ${q.andar}º Andar (${q.pacientesInternados} de ${q.capacidadeMaxima} leitos ocupados • ${q.vagasDisponiveis} vaga(s) livre(s))`
        );

        document.getElementById("dataEntrada").value = hoje();
        document.getElementById("dataPrevistaAlta").value = hoje();
        document.getElementById("dataPrevistaAlta").min = hoje();

        openModal("admissionModal");

    } catch (erro) {
        alert(erro.message);

    } finally {
        botao.disabled = false;
    }
}

async function cadastrarInternacao(evento) {
    evento.preventDefault();

    const botao = formAdmissao.querySelector('[type="submit"]');

    const dados = {
        pacienteId: document.getElementById("pacienteId").value,
        profissionalId: document.getElementById("profissionalId").value,
        quartoId: document.getElementById("quartoId").value,
        dataEntrada: document.getElementById("dataEntrada").value,
        dataPrevistaAlta: document.getElementById("dataPrevistaAlta").value,
        observacoes: document.getElementById("observacoes").value
    };

    botao.disabled = true;

    try {
        await requisicao("/internacoes", "POST", dados);

        closeModal("admissionModal");

        alert("Internação admitida com sucesso!");

        await carregarInternacoes();

    } catch (erro) {
        alert(erro.message);

    } finally {
        botao.disabled = false;
    }
}

// Registro de alta

function abrirAlta(internacao) {
    internacaoSelecionada = internacao.id;

    formAlta.reset();

    const campoData = document.getElementById("dataEfetivaAlta");

    campoData.value = hoje();
    campoData.min = internacao.dataEntrada;

    openModal("dischargeModal");
}

async function registrarAlta(evento) {
    evento.preventDefault();

    if (!internacaoSelecionada) {
        alert("Selecione uma internação.");
        return;
    }

    const botao = formAlta.querySelector('[type="submit"]');

    const dados = {
        dataEfetivaAlta:
            document.getElementById("dataEfetivaAlta").value
    };

    botao.disabled = true;

    try {
        await requisicao(
            "/internacoes/" +
            encodeURIComponent(internacaoSelecionada) +
            "/alta",
            "PATCH",
            dados
        );

        closeModal("dischargeModal");

        internacaoSelecionada = null;

        alert("Alta registrada e vaga no quarto liberada com sucesso!");

        await carregarInternacoes();

    } catch (erro) {
        alert(erro.message);

    } finally {
        botao.disabled = false;
    }
}

// Filtros

function configurarFiltros() {
    const filtros = document.querySelectorAll("[data-filtro]");

    filtros.forEach(botao => {
        botao.addEventListener("click", () => {
            filtroAtual = botao.dataset.filtro;

            filtros.forEach(item => {
                item.className =
                    "px-3 py-1 bg-slate-100 hover:bg-slate-200 " +
                    "text-slate-700 text-xs font-medium rounded-lg";
            });

            botao.className =
                "px-3 py-1 bg-blue-600 text-white " +
                "text-xs font-semibold rounded-lg";

            renderizarInternacoes();
        });
    });
}

// Inicialização da tela

function inicializar() {
    document.getElementById("btnNovaInternacao")
        .addEventListener("click", abrirAdmissao);

    formAdmissao.addEventListener(
        "submit", cadastrarInternacao
    );

    formAlta.addEventListener(
        "submit", registrarAlta
    );

    document.querySelectorAll("[data-fechar]").forEach(botao => {
        botao.addEventListener("click", () => {
            closeModal(botao.dataset.fechar);
        });
    });

    document.getElementById("dataEntrada")
        .addEventListener("change", evento => {
            const previsao = document.getElementById("dataPrevistaAlta");

            previsao.min = evento.target.value;

            if (previsao.value < evento.target.value) {
                previsao.value = evento.target.value;
            }
        });

    configurarFiltros();
    carregarInternacoes();
}

inicializar();
