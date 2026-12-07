
let pacientes = [];
let internacoes = [];
let quartos = [];

let pacienteSelecionado = null;
let filtroAtual = "TODOS";
let paginaAtual = 1;

const itensPorPagina = 5;

const tabelaPacientes = document.getElementById("tabelaPacientes");
const formPaciente = document.getElementById("formPaciente");
const buscaPaciente = document.getElementById("buscaPaciente");

// Funções auxiliares

function campo(id) {
    return document.getElementById(id);
}

function valor(id) {
    return campo(id).value.trim();
}

function somenteNumeros(texto) {
    return String(texto ?? "").replace(/\D/g, "");
}

function normalizar(texto) {
    return String(texto ?? "")
        .normalize("NFD")
        .replace(/[\u0300-\u036f]/g, "")
        .toLowerCase();
}

function escapar(valor) {
    const elemento = document.createElement("div");
    elemento.textContent = valor ?? "-";

    return elemento.innerHTML
        .replace(/"/g, "&quot;")
        .replace(/'/g, "&#39;");
}

function formatarData(data) {
    if (!data) return "-";

    return data.split("-").reverse().join("/");
}

function formatarCpf(cpf) {
    const numeros = somenteNumeros(cpf);

    if (numeros.length !== 11) return cpf;

    return numeros.replace(
        /(\d{3})(\d{3})(\d{3})(\d{2})/,
        "$1.$2.$3-$4"
    );
}

function formatarCep(cep) {
    const numeros = somenteNumeros(cep);

    if (numeros.length !== 8) return cep;

    return numeros.replace(
        /(\d{5})(\d{3})/,
        "$1-$2"
    );
}

function iniciais(nome) {
    return String(nome ?? "")
        .trim()
        .split(/\s+/)
        .slice(0, 2)
        .map(palavra => palavra.charAt(0).toUpperCase())
        .join("");
}

function openModal(id) {
    campo(id).classList.remove("hidden");
}

function closeModal(id) {
    campo(id).classList.add("hidden");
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

// Carregar todos os pacientes ativos

async function listarPacientes() {
    const primeiraPagina = await requisicao(
        "/pacientes?page=0&size=100&sort=nome,asc"
    );

    if (Array.isArray(primeiraPagina)) {
        return primeiraPagina;
    }

    const registros = [...(primeiraPagina.content || [])];

    const totalPaginas =
        primeiraPagina.totalPages ??
        primeiraPagina.page?.totalPages ??
        1;

    for (let pagina = 1; pagina < totalPaginas; pagina++) {
        const resultado = await requisicao(
            "/pacientes?page=" + pagina + "&size=100&sort=nome,asc"
        );

        registros.push(...(resultado.content || []));
    }

    return registros;
}

async function carregarPacientes() {
    try {
        [pacientes, internacoes, quartos] = await Promise.all([
            listarPacientes(),
            requisicao("/internacoes?status=ATIVA"),
            requisicao("/quartos")
        ]);

        campo("totalPacientes").textContent =
            pacientes.length + " Registros Ativos";

        renderizarPacientes();

    } catch (erro) {
        tabelaPacientes.innerHTML = `
            <tr>
                <td colspan="6" class="p-6 text-center text-rose-600">
                    ${escapar(erro.message)}
                </td>
            </tr>
        `;

        campo("infoPaginacao").textContent =
            "Não foi possível carregar os registros.";

        campo("btnAnterior").disabled = true;
        campo("btnProximo").disabled = true;
    }
}

// Situação do paciente

function internacaoAtiva(pacienteId) {
    return internacoes.find(internacao =>
        internacao.pacienteId === pacienteId &&
        internacao.status === "ATIVA"
    );
}

function obterStatus(paciente) {
    const internacao = internacaoAtiva(paciente.id);

    if (internacao) {
        const quarto = quartos.find(
            quarto => quarto.id === internacao.quartoId
        );

        const numeroQuarto =
            quarto?.numero ??
            internacao.numeroQuarto ??
            internacao.quartoNumero;

        return {
            texto: numeroQuarto != null
                ? "Internado (Quarto " + numeroQuarto + ")"
                : "Internado",

            classe: "bg-indigo-100 text-indigo-800"
        };
    }

    if (!paciente.ativo) {
        return {
            texto: "Inativo",
            classe: "bg-slate-100 text-slate-600"
        };
    }

    return {
        texto: "Não Internado",
        classe: "bg-emerald-100 text-emerald-800"
    };
}

// Pesquisa e filtros

function filtrarPacientes() {
    const busca = normalizar(buscaPaciente.value.trim());
    const numerosBusca = somenteNumeros(busca);

    return pacientes.filter(paciente => {
        const internado = Boolean(
            internacaoAtiva(paciente.id)
        );

        const buscaNumerica =
            numerosBusca.length > 0 &&
            /^[0-9+().\s-]+$/.test(busca);

        const correspondeBusca =
            !busca ||
            normalizar(paciente.nome).includes(busca) ||
            (
                buscaNumerica &&
                (
                    somenteNumeros(paciente.cpf)
                        .includes(numerosBusca) ||

                    somenteNumeros(paciente.telefone)
                        .includes(numerosBusca)
                )
            );

        const correspondeFiltro =
            filtroAtual === "TODOS" ||
            (filtroAtual === "INTERNADOS" && internado) ||
            (filtroAtual === "NAO_INTERNADOS" && !internado);

        return correspondeBusca && correspondeFiltro;
    });
}

// Renderização e paginação

function renderizarPacientes() {
    const filtrados = filtrarPacientes();

    const totalPaginas = Math.max(
        1,
        Math.ceil(filtrados.length / itensPorPagina)
    );

    paginaAtual = Math.min(paginaAtual, totalPaginas);

    const inicio = (paginaAtual - 1) * itensPorPagina;

    const fim = Math.min(
        inicio + itensPorPagina,
        filtrados.length
    );

    const registrosPagina = filtrados.slice(inicio, fim);

    tabelaPacientes.replaceChildren();

    if (registrosPagina.length === 0) {
        tabelaPacientes.innerHTML = `
            <tr>
                <td colspan="6" class="p-6 text-center text-slate-500">
                    Nenhum paciente encontrado.
                </td>
            </tr>
        `;
    }

    registrosPagina.forEach(paciente => {
        tabelaPacientes.appendChild(
            criarLinhaPaciente(paciente)
        );
    });

    campo("infoPaginacao").textContent =
        filtrados.length === 0
            ? "Nenhum paciente encontrado"
            : "Mostrando " + (inicio + 1) +
              " a " + fim +
              " de " + filtrados.length + " pacientes";

    campo("paginaAtual").textContent = paginaAtual;

    campo("btnAnterior").disabled = paginaAtual === 1;

    campo("btnProximo").disabled =
        paginaAtual >= totalPaginas;
}

// Construção das linhas

function criarLinhaPaciente(paciente) {
    const status = obterStatus(paciente);
    const endereco = paciente.endereco || {};

    const enderecoPrincipal = [
        endereco.logradouro,
        endereco.numero,
        endereco.complemento
    ].filter(Boolean).join(", ");

    const enderecoSecundario = [
        endereco.bairro,
        [endereco.cidade, endereco.estado]
            .filter(Boolean).join(" - "),
        formatarCep(endereco.cep)
    ].filter(Boolean).join(", ");

    const linha = document.createElement("tr");

    linha.className = "hover:bg-slate-50 transition";

    linha.innerHTML = `
        <td class="px-5 py-4">
            <div class="flex items-center space-x-3">

                <div class="w-9 h-9 rounded-full bg-blue-100 text-blue-700 font-bold flex items-center justify-center text-xs flex-shrink-0">
                    ${escapar(iniciais(paciente.nome))}
                </div>

                <div>
                    <div class="font-bold text-slate-900">
                        ${escapar(paciente.nome)}
                    </div>

                    <div class="text-xs text-slate-400">
                        ID: ${escapar(paciente.id)}
                    </div>
                </div>

            </div>
        </td>

        <td class="px-5 py-4">

            <div class="font-medium text-slate-800">
                ${escapar(formatarCpf(paciente.cpf))}
            </div>

            <div class="text-xs text-slate-500">
                ${escapar(paciente.idade)} anos •
                ${escapar(formatarData(paciente.dataNascimento))}
            </div>

        </td>

        <td class="px-5 py-4">

            <div class="text-xs text-slate-800 font-medium">
                ${escapar(paciente.telefone)}
            </div>

            <div class="text-xs text-slate-500">
                ${escapar(paciente.email)}
            </div>

        </td>

        <td class="px-5 py-4">

            <div class="text-xs text-slate-800 font-medium">
                ${escapar(enderecoPrincipal)}
            </div>

            <div class="text-xs text-slate-500">
                ${escapar(enderecoSecundario)}
            </div>

        </td>

        <td class="px-5 py-4">

            <span class="inline-flex items-center px-2.5 py-1 rounded-full text-xs font-semibold ${status.classe}">
                ${escapar(status.texto)}
            </span>

        </td>

        <td class="px-5 py-4 text-right whitespace-nowrap">

            <div class="acoes-paciente flex justify-end items-center gap-2"></div>

        </td>
    `;

    const acoes = linha.querySelector(".acoes-paciente");

    // Link para o prontuário

    const linkHistorico = document.createElement("a");

    linkHistorico.href =
        "historico-medico.html?pacienteId=" +
        encodeURIComponent(paciente.id);

    linkHistorico.textContent = "Prontuário";

    linkHistorico.className =
        "inline-flex items-center px-2.5 py-1.5 rounded " +
        "bg-blue-50 text-blue-700 hover:bg-blue-100 " +
        "text-xs font-semibold transition";

    acoes.appendChild(linkHistorico);

    // Botão de edição

    const botaoEditar = document.createElement("button");

    botaoEditar.textContent = "Editar";

    botaoEditar.className =
        "text-slate-500 hover:text-slate-800 text-xs font-medium";

    botaoEditar.addEventListener("click", () => {
        editarPaciente(paciente.id);
    });

    acoes.appendChild(botaoEditar);

    // Botão de desativação

    const botaoDesativar = document.createElement("button");

    botaoDesativar.textContent = "Desativar";

    botaoDesativar.className =
        "text-rose-600 hover:text-rose-800 text-xs font-medium";

    botaoDesativar.addEventListener("click", () => {
        desativarPaciente(paciente, botaoDesativar);
    });

    acoes.appendChild(botaoDesativar);

    return linha;
}

// Cadastro de paciente

function novoPaciente() {
    pacienteSelecionado = null;

    formPaciente.reset();

    campo("tituloModal").textContent =
        "Cadastrar Novo Paciente";

    openModal("patientModal");
}

// Edição de paciente

async function editarPaciente(id) {
    try {
        const paciente = await requisicao(
            "/pacientes/" + encodeURIComponent(id)
        );

        pacienteSelecionado = paciente.id;

        campo("tituloModal").textContent =
            "Editar Paciente";

        campo("nome").value = paciente.nome ?? "";
        campo("cpf").value = formatarCpf(paciente.cpf) ?? "";
        campo("dataNascimento").value = paciente.dataNascimento ?? "";
        campo("telefone").value = paciente.telefone ?? "";
        campo("email").value = paciente.email ?? "";

        const endereco = paciente.endereco || {};

        campo("cep").value = formatarCep(endereco.cep) ?? "";
        campo("logradouro").value = endereco.logradouro ?? "";
        campo("numero").value = endereco.numero ?? "";
        campo("complemento").value = endereco.complemento ?? "";
        campo("bairro").value = endereco.bairro ?? "";
        campo("cidade").value = endereco.cidade ?? "";
        campo("estado").value = endereco.estado ?? "MG";

        openModal("patientModal");

    } catch (erro) {
        alert(erro.message);
    }
}

// Salvar paciente

async function salvarPaciente(evento) {
    evento.preventDefault();

    const botao = formPaciente.querySelector('[type="submit"]');

    const dados = {
        nome: valor("nome"),
        cpf: somenteNumeros(valor("cpf")),
        dataNascimento: valor("dataNascimento"),
        telefone: valor("telefone"),
        email: valor("email"),

        endereco: {
            logradouro: valor("logradouro"),
            numero: valor("numero"),
            complemento: valor("complemento"),
            bairro: valor("bairro"),
            cidade: valor("cidade"),
            estado: valor("estado"),
            cep: somenteNumeros(valor("cep"))
        }
    };

    if (dados.cpf.length !== 11) {
        alert("O CPF deve possuir 11 dígitos.");
        return;
    }

    if (dados.endereco.cep.length !== 8) {
        alert("O CEP deve possuir 8 dígitos.");
        return;
    }

    const telefone = somenteNumeros(dados.telefone);

    if (telefone.length < 10 || telefone.length > 13) {
        alert("O telefone deve possuir de 10 a 13 dígitos.");
        return;
    }

    botao.disabled = true;

    try {
        if (pacienteSelecionado) {
            await requisicao(
                "/pacientes/" + encodeURIComponent(pacienteSelecionado),
                "PUT",
                dados
            );

            alert("Paciente atualizado com sucesso!");

        } else {
            await requisicao(
                "/pacientes",
                "POST",
                dados
            );

            alert("Paciente cadastrado com sucesso!");
        }

        closeModal("patientModal");

        pacienteSelecionado = null;

        await carregarPacientes();

    } catch (erro) {
        alert(erro.message);

    } finally {
        botao.disabled = false;
    }
}

// Desativação de paciente

async function desativarPaciente(paciente, botao) {
    const confirmou = confirm(
        "Deseja desativar o paciente " +
        paciente.nome +
        "? Seu histórico médico será preservado."
    );

    if (!confirmou) return;

    botao.disabled = true;

    try {
        await requisicao(
            "/pacientes/" + encodeURIComponent(paciente.id),
            "DELETE"
        );

        alert("Paciente desativado com sucesso!");

        await carregarPacientes();

    } catch (erro) {
        alert(erro.message);

    } finally {
        botao.disabled = false;
    }
}

// Configuração dos filtros

function configurarFiltros() {
    document.querySelectorAll("[data-filtro]").forEach(botao => {
        botao.addEventListener("click", () => {
            filtroAtual = botao.dataset.filtro;
            paginaAtual = 1;

            document.querySelectorAll("[data-filtro]").forEach(item => {
                const selecionado =
                    item.dataset.filtro === filtroAtual;

                item.className = selecionado
                    ? "px-3 py-1.5 bg-blue-50 text-blue-700 text-xs font-semibold rounded-lg border border-blue-200"
                    : "px-3 py-1.5 bg-slate-50 hover:bg-slate-100 text-slate-600 text-xs font-semibold rounded-lg border border-slate-200";
            });

            renderizarPacientes();
        });
    });
}

// Inicialização

function inicializar() {
    campo("dataNascimento").max =
        new Date().toLocaleDateString("sv-SE");

    campo("btnNovoPaciente").addEventListener(
        "click",
        novoPaciente
    );

    formPaciente.addEventListener(
        "submit",
        salvarPaciente
    );

    buscaPaciente.addEventListener("input", () => {
        paginaAtual = 1;
        renderizarPacientes();
    });

    campo("btnAnterior").addEventListener("click", () => {
        if (paginaAtual > 1) {
            paginaAtual--;
            renderizarPacientes();
        }
    });

    campo("btnProximo").addEventListener("click", () => {
        const totalPaginas = Math.ceil(
            filtrarPacientes().length / itensPorPagina
        );

        if (paginaAtual < totalPaginas) {
            paginaAtual++;
            renderizarPacientes();
        }
    });

    document.querySelectorAll("[data-fechar]").forEach(botao => {
        botao.addEventListener("click", () => {
            closeModal(botao.dataset.fechar);
        });
    });

    window.addEventListener("pageshow", evento => {
        if (evento.persisted) {
            carregarPacientes();
        }
    });

    configurarFiltros();

    carregarPacientes();
}

inicializar();
