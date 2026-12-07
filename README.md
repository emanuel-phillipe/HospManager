# HospManager - Sistema de Gerenciamento Hospitalar

> **Trabalho Prático - Programação Modular**  
> **Pontifícia Universidade Católica de Minas Gerais (PUC Minas)**  
> **Bacharelado em Engenharia de Software**

---

## Integrantes da Equipe

- Emanuel Phillipe Ribeiro Ferreira Carvalho
- Gabriel Mota Valério
- Gabriel Vinícius Soares Doti
- Luiz Rithiely Barbosa Silva
- Maria Fernanda Melo e Reis

---

## Sobre o Projeto

O **HospManager** é uma solução completa desenvolvida para suprir as demandas administrativas e clínicas de um hospital de médio porte, substituindo controles manuais por um fluxo informatizado e integrado. 

O sistema centraliza e padroniza as operações diárias de gestão de saúde, com foco em:
- Redução de erros operacionais em agendamentos e ocupações;
- Controle rigoroso de regras de negócio, tais como prevenção de conflitos de horários em consultas médicas e garantia de capacidade máxima de leitos por quarto hospitalar;
- Centralização de prontuários médicos e históricos de atendimento, unificando consultas ambulatoriais, internações e evoluções clínicas por paciente.

A arquitetura e o modelo conceitual do sistema foram projetados a partir de Modelagem Orientada a Objetos (POO), apoiada por diagramas de classes UML e cartões CRC (*Classe – Responsabilidade – Colaboração*).

---

## Stack de Tecnologias Utilizada (Att. 06/09)

Até a presente etapa do projeto, a stack tecnológica compreende:

| Camada / Finalidade | Tecnologia | Descrição |
| :--- | :--- | :--- |
| **Framework Backend** | **Spring Boot 4.1.1** | Ecossistema corporativo com arquitetura em camadas (Controller, Service, Repository, Model). |
| **Template Engine** | **Thymeleaf** | Mecanismo de renderização de páginas HTML integrado ao ecossistema Spring. |
| **Módulos Spring** | **Spring Web MVC & Spring Security** | Tratamento de requisições web, roteamento e base de autenticação e autorização. |
| **Frontend & Estilização** | **HTML5 Semântico & Tailwind CSS** | Interface moderna, responsiva, padronizada e limpa baseada em design system utilitário via CDN. |

---

## 🖥️ Telas do Sistema (Screenshots)

### 1. Visão Geral (Dashboard)
Painel com indicadores operacionais em tempo real (pacientes ativos, consultas do dia, taxa de ocupação dos leitos), próximos agendamentos e médicos de plantão.

![Dashboard](screenshots/dashboard.png)

---

### 2. Gerenciamento de Pacientes
Tabela com dados pessoais, CPFs, idades calculadas, endereços formatados e status clínico atual, além de modal completo para cadastro de novos pacientes.

![Pacientes](screenshots/pacientes.png)

---

### 3. Profissionais de Saúde & Disponibilidade
Listagem do corpo clínico por especialidade, exibição de registros (CRM/COREN), horários de disponibilidade semanais e modais para configuração de escalas e novos cadastros.

![Profissionais](screenshots/profissionais.png)

---

### 4. Agendamento & Controle de Consultas
Grade de consultas com filtros de status (Agendadas, Em Atendimento, Concluídas, Canceladas), modal de agendamento com validação de conflitos e modal para conclusão médica com prescrição.

![Consultas](screenshots/consultas.png)

---

### 5. Controle de Internações Hospitalares
Gestão de internações ativas e histórico de altas, associação com médicos e quartos, e fluxo para registrar data efetiva de alta com liberação automática de leitos.

![Internações](screenshots/internacoes.png)

---

### 6. Gerenciamento de Quartos & Leitos
Mapa visual de leitos por andar (Enfermaria Geral, Apartamentos e UTI), cálculo de porcentagem de ocupação, indicação de vagas livres e modal para criação de novos quartos.

![Quartos](screenshots/quartos.png)

---

### 7. Prontuário & Histórico Médico
Prontuário unificado do paciente contendo seletor de pacientes, perfil completo e abas navegáveis: Linha do Tempo de Atendimentos (`RegistroAtendimento`), Consultas Realizadas e Histórico de Internações.

![Prontuário e Histórico](screenshots/historico_medico.png)

---

## Parte 3 - Buscas, histórico e fluxo de emergências

A interface também possui páginas para acompanhar a fila de emergências (`/emergencias.html`) e gerenciar procedimentos cirúrgicos (`/procedimentos.html`). As páginas utilizam as APIs já existentes (`/emergencias` e `/procedimentos`), preservando as validações de agenda dos serviços.

Os filtros reutilizáveis de consultas estão em `util/ConsultaFiltros.java`, com `Predicate` para paciente, profissional, situação e data e `Comparator` para ordenar pelas consultas mais recentes. Os testes unitários correspondentes estão em `ConsultaFiltrosTest` e `FilaEmergenciaTest`.

Para executar os testes, utilize Java 25 e rode `mvnw.cmd test` no Windows.

## Indicadores do dashboard

A tela inicial consulta `GET /api/dashboard`. Os parâmetros opcionais `inicio` e `fim` usam o formato `AAAA-MM-DD`. Os limites são inclusivos e podem ser usados separadamente. As contagens por modalidade e profissional consideram consultas, emergências e procedimentos cirúrgicos concluídos, pela data registrada no atendimento. Pacientes e profissionais ativos, internações ativas e ocupação de quartos e leitos são indicadores da situação atual. Um quarto com algum leito livre conta como disponível.

Para executar também os testes de integração, inicie um MongoDB local na porta 27017 e use o comando abaixo. O teste cria uma base temporária exclusiva e a remove ao terminar. Para outra porta local, use também `-Dhospmanager.mongo.porta=PORTA`.

```powershell
.\mvnw.cmd test '-Dhospmanager.mongo.integracao=true' '-Dspring.mongodb.uri=mongodb://127.0.0.1:27017/hospmanager_teste_contexto'
```

## Login e cadastro

O HospManager usa login por e-mail e senha. Ao abrir uma página interna sem sessão, a aplicação encaminha para `/login` e retorna à página solicitada após o login. Os perfis são Administração, Recepção e Profissional de saúde. Somente a Administração pode emitir convites em **Gerenciar acessos**.

Para criar a primeira conta administrativa, configure `HOSPMANAGER_ADMIN_EMAIL` com o e-mail da pessoa responsável e `HOSPMANAGER_ADMIN_CONVITE` com um código secreto aleatório de 32 a 128 caracteres antes de iniciar a aplicação. No PowerShell, é possível gerar o código com o comando abaixo.

```powershell
$env:HOSPMANAGER_ADMIN_EMAIL = 'administracao@seu-hospital.example'
$env:HOSPMANAGER_ADMIN_CONVITE = [Convert]::ToHexString([System.Security.Cryptography.RandomNumberGenerator]::GetBytes(32))
# Substitua o e-mail acima e inicie a aplicação nesta sessão do PowerShell.
```

Abra `/cadastro/administracao` com o e-mail e o código configurados, conclua o cadastro e entre com a senha criada. Remova as variáveis do ambiente de execução após ativar a conta. Para as demais contas, gere um convite em **Gerenciar acessos** e compartilhe o código e a página de cadastro exibidos com a pessoa convidada. Cada convite vale por 48 horas, pode ser usado uma vez e está vinculado ao e-mail e ao perfil escolhidos.

As chamadas da API usam o cookie de sessão e as operações de escrita exigem um token CSRF. O comando de integração com MongoDB local acima também verifica cadastro, login, permissões de convite e saída.
