
let quartos = [];
let internacoes = [];
let quartoSelecionado = null;

const listaQuartos = document.getElementById("listaQuartos");
const formQuarto = document.getElementById("formQuarto");
const filtroAndar = document.getElementById("filtroAndar");
const filtroSituacao = document.getElementById("filtroSituacao");

// Funções auxiliares

function escapar(valor) {
    const elemento = document.createElement("div");
    elemento.textContent = valor ?? "-";

    return elemento.innerHTML
        .replace(/"/g, "&quot;")
        .replace(/'/g, "&#39;");
}

function formatarTipo(tipo) {
    const tipos = {
        ENFERMARIA: "Enfermaria",
        APARTAMENTO: "Apartamento",
        UTI: "UTI"
    };

    return tipos[tipo] || tipo;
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

// Carregamento dos quartos

async function carregarQuartos() {
    try {
        [quartos, internacoes] = await Promise.all([
            requisicao("/quartos"),
            requisicao("/internacoes?status=ATIVA")
        ]);

        quartos.sort((a, b) =>
            a.andar - b.andar || a.numero - b.numero
        );

        atualizarIndicadores();
        atualizarFiltroAndar();
        renderizarQuartos();

    } catch (erro) {
        listaQuartos.replaceChildren();

        const mensagem = document.createElement("p");

        mensagem.className =
            "col-span-full text-center text-sm text-rose-600 p-6";

        mensagem.textContent = erro.message;

        listaQuartos.appendChild(mensagem);
    }
}

// Indicadores

function atualizarIndicadores() {
    const capacidade = quartos.reduce(
        (total, quarto) => total + quarto.capacidadeMaxima,
        0
    );

    const ocupados = quartos.reduce(
        (total, quarto) => total + quarto.pacientesInternados,
        0
    );

    const disponiveis = quartos.reduce(
        (total, quarto) => total + quarto.vagasDisponiveis,
        0
    );

    const lotados = quartos.filter(
        quarto => quarto.vagasDisponiveis === 0
    ).length;

    const percentual = capacidade > 0
        ? Math.round((ocupados / capacidade) * 100)
        : 0;

    document.getElementById("totalCapacidade").textContent =
        capacidade + " Leitos";

    document.getElementById("totalQuartos").textContent =
        "Distribuídos em " + quartos.length + " quartos";

    document.getElementById("totalOcupados").textContent =
        ocupados + " Leitos";

    document.getElementById("percentualOcupacao").textContent =
        percentual + "% de ocupação";

    document.getElementById("totalDisponiveis").textContent =
        disponiveis + " Vagas";

    document.getElementById("totalLotados").textContent =
        lotados + " Quartos";

    document.getElementById("iconeCapacidade").textContent =
        capacidade;

    document.getElementById("iconeOcupados").textContent =
        ocupados;

    document.getElementById("iconeDisponiveis").textContent =
        disponiveis;

    document.getElementById("iconeLotados").textContent =
        lotados;
}

// Filtros

function atualizarFiltroAndar() {
    const valorAnterior = filtroAndar.value;

    const andares = [...new Set(
        quartos.map(quarto => quarto.andar)
    )].sort((a, b) => a - b);

    filtroAndar.replaceChildren();

    filtroAndar.add(new Option("Todos os andares", ""));

    andares.forEach(andar => {
        filtroAndar.add(
            new Option(andar + "º Andar", andar)
        );
    });

    if (andares.some(andar => String(andar) === valorAnterior)) {
        filtroAndar.value = valorAnterior;
    }
}

function renderizarQuartos() {
    const andar = filtroAndar.value;
    const situacao = filtroSituacao.value;

    const filtrados = quartos.filter(quarto => {
        const correspondeAndar =
            !andar || String(quarto.andar) === andar;

        const correspondeSituacao =
            !situacao || quarto.situacao === situacao;

        return correspondeAndar && correspondeSituacao;
    });

    listaQuartos.replaceChildren();

    if (filtrados.length === 0) {
        listaQuartos.innerHTML = `
            <p class="col-span-full text-center text-sm text-slate-500 p-6">
                Nenhum quarto encontrado.
            </p>
        `;
        return;
    }

    filtrados.forEach(quarto => {
        listaQuartos.appendChild(criarCardQuarto(quarto));
    });
}

// Cards dos quartos

function criarCardQuarto(quarto) {
    const ocupados = quarto.pacientesInternados;
    const capacidade = quarto.capacidadeMaxima;
    const vagas = quarto.vagasDisponiveis;

    const percentual = capacidade > 0
        ? Math.round((ocupados / capacidade) * 100)
        : 0;

    const lotado = vagas === 0;

    let corBarra;
    let corTexto;
    let corStatus;
    let textoStatus;

    if (lotado) {
        corBarra = "bg-rose-500";
        corTexto = "text-rose-600";
        corStatus = "bg-rose-100 text-rose-800";
        textoStatus = "Lotado";

    } else if (percentual >= 75) {
        corBarra = "bg-amber-500";
        corTexto = "text-amber-600";
        corStatus = "bg-amber-100 text-amber-800";
        textoStatus = vagas + " Vaga(s) Livre(s)";

    } else {
        corBarra = "bg-emerald-500";
        corTexto = "text-emerald-600";
        corStatus = "bg-emerald-100 text-emerald-800";
        textoStatus = vagas + " Vaga(s) Livre(s)";
    }

    const pacientes = internacoes.filter(
        internacao =>
            internacao.quartoId === quarto.id &&
            internacao.status === "ATIVA"
    );

    const card = document.createElement("div");

    card.className =
        "bg-white rounded-xl border border-slate-200 " +
        "shadow-sm p-5";

    card.innerHTML = `
        <div class="flex items-start justify-between gap-2 mb-4">
            <div>
                <span class="text-[11px] font-semibold uppercase text-slate-400">
                    ${escapar(quarto.andar)}º Andar •
                    ${escapar(formatarTipo(quarto.tipo))}
                </span>

                <h3 class="text-lg font-bold text-slate-900">
                    Quarto ${escapar(quarto.numero)}
                </h3>
            </div>

            <span class="inline-flex items-center px-2.5 py-1 rounded-full text-xs font-semibold ${corStatus}">
                ${textoStatus}
            </span>
        </div>

        <div class="mt-2 mb-4">
            <div class="flex justify-between text-xs text-slate-600 mb-1">
                <span>
                    Ocupação atual:
                    <strong class="text-slate-900">
                        ${ocupados} / ${capacidade} leitos
                    </strong>
                </span>

                <span class="font-bold ${corTexto}">
                    ${percentual}%
                </span>
            </div>

            <div class="w-full bg-slate-100 rounded-full h-2.5">
                <div class="${corBarra} h-2.5 rounded-full"
                     style="width: ${Math.max(0, Math.min(100, percentual))}%">
                </div>
            </div>
        </div>

        <div class="p-3 bg-slate-50 rounded-lg border border-slate-200/80 mb-4">
            <span class="text-[11px] font-bold uppercase tracking-wider text-slate-400 block mb-1">
                Pacientes Internados:
            </span>

            <div class="lista-pacientes space-y-1 text-xs text-slate-700"></div>
        </div>

        <div class="pt-3 border-t border-slate-100 flex flex-wrap items-center justify-between gap-2">
            <span class="text-xs text-slate-400">
                Capacidade Máxima: ${capacidade}
            </span>

            <div class="acoes-quarto flex items-center gap-2"></div>
        </div>
    `;

    const listaPacientes = card.querySelector(".lista-pacientes");

    if (pacientes.length === 0) {
        listaPacientes.textContent = "Nenhum paciente internado.";
    } else {
        pacientes.forEach(internacao => {
            const nome = document.createElement("p");

            nome.className = "font-medium text-slate-700";

            nome.textContent =
                internacao.nomePaciente ??
                internacao.pacienteNome ??
                internacao.pacienteId;

            listaPacientes.appendChild(nome);
        });
    }

    const acoes = card.querySelector(".acoes-quarto");

    const botaoEditar = document.createElement("button");

    botaoEditar.textContent = "Editar";

    botaoEditar.className =
        "text-xs font-semibold text-blue-600 hover:text-blue-800";

    botaoEditar.addEventListener("click", () => {
        editarQuarto(quarto);
    });

    acoes.appendChild(botaoEditar);

    const botaoExcluir = document.createElement("button");

    botaoExcluir.textContent = "Excluir";

    botaoExcluir.className =
        "text-xs font-semibold text-rose-600 hover:text-rose-800";

    botaoExcluir.addEventListener("click", () => {
        excluirQuarto(quarto, botaoExcluir);
    });

    acoes.appendChild(botaoExcluir);

    if (!lotado) {
        const linkInternacao = document.createElement("a");

        linkInternacao.href = "internacoes.html";

        linkInternacao.textContent = "Admitir →";

        linkInternacao.className =
            "text-xs font-semibold text-emerald-600 hover:text-emerald-800";

        acoes.appendChild(linkInternacao);
    }

    return card;
}

// Cadastro de quarto

function novoQuarto() {
    quartoSelecionado = null;

    formQuarto.reset();

    document.getElementById("capacidadeMaxima").min = 1;

    document.getElementById("tituloModal").textContent =
        "Cadastrar Novo Quarto Hospitalar";

    openModal("roomModal");
}

// Edição de quarto

function editarQuarto(quarto) {
    quartoSelecionado = quarto.id;

    document.getElementById("tituloModal").textContent =
        "Editar Quarto Hospitalar";

    document.getElementById("numero").value =
        quarto.numero;

    document.getElementById("andar").value =
        quarto.andar;

    document.getElementById("capacidadeMaxima").value =
        quarto.capacidadeMaxima;

    document.getElementById("capacidadeMaxima").min =
        Math.max(1, quarto.pacientesInternados);

    document.getElementById("tipo").value =
        quarto.tipo;

    openModal("roomModal");
}

// Salvar cadastro ou edição

async function salvarQuarto(evento) {
    evento.preventDefault();

    const botao = formQuarto.querySelector('[type="submit"]');

    const dados = {
        numero: Number(
            document.getElementById("numero").value
        ),

        andar: Number(
            document.getElementById("andar").value
        ),

        capacidadeMaxima: Number(
            document.getElementById("capacidadeMaxima").value
        ),

        tipo: document.getElementById("tipo").value
    };

    botao.disabled = true;

    try {
        if (quartoSelecionado) {
            await requisicao(
                "/quartos/" + encodeURIComponent(quartoSelecionado),
                "PUT",
                dados
            );

            alert("Quarto atualizado com sucesso!");

        } else {
            await requisicao("/quartos", "POST", dados);

            alert("Quarto cadastrado com sucesso!");
        }

        closeModal("roomModal");

        quartoSelecionado = null;

        await carregarQuartos();

    } catch (erro) {
        alert(erro.message);

    } finally {
        botao.disabled = false;
    }
}

// Exclusão de quarto

async function excluirQuarto(quarto, botao) {
    const confirmou = confirm(
        "Deseja excluir o quarto " + quarto.numero + "?"
    );

    if (!confirmou) return;

    botao.disabled = true;

    try {
        await requisicao(
            "/quartos/" + encodeURIComponent(quarto.id),
            "DELETE"
        );

        alert("Quarto excluído com sucesso!");

        await carregarQuartos();

    } catch (erro) {
        alert(erro.message);

    } finally {
        botao.disabled = false;
    }
}

// Inicialização da tela

function inicializar() {
    document.getElementById("btnNovoQuarto")
        .addEventListener("click", novoQuarto);

    formQuarto.addEventListener(
        "submit", salvarQuarto
    );

    filtroAndar.addEventListener(
        "change", renderizarQuartos
    );

    filtroSituacao.addEventListener(
        "change", renderizarQuartos
    );

    document.querySelectorAll("[data-fechar]").forEach(botao => {
        botao.addEventListener("click", () => {
            closeModal(botao.dataset.fechar);
        });
    });

    window.addEventListener("pageshow", evento => {
        if (evento.persisted) {
            carregarQuartos();
        }
    });

    carregarQuartos();
}

inicializar();
