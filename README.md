# HospManager

> Trabalho Prático de Programação Modular · Engenharia de Software · PUC Minas

## Integrantes da equipe

- Emanuel Phillipe Ribeiro Ferreira Carvalho
- Gabriel Mota Valério
- Gabriel Vinícius Soares Doti
- Luiz Rithiely Barbosa Silva
- Maria Fernanda Melo e Reis

## Sobre o projeto

O HospManager é uma aplicação web para gestão hospitalar. Reúne cadastro de pacientes e profissionais, agenda de consultas, fila de emergências, procedimentos cirúrgicos, internações, ocupação de leitos e prontuário por paciente.

## Como executar

Para executar o projeto, tenha Git, JDK 25 e uma instância MongoDB acessível, local ou no Atlas. O projeto inclui o Maven Wrapper, que baixa o Maven 3.9.16 quando necessário. Confira o JDK com `java -version`.

### Configurar o MongoDB

Na raiz do repositório, copie `src/main/resources/application.properties.example` para `src/main/resources/application.properties`. No PowerShell, use o comando abaixo.

```powershell
Copy-Item src/main/resources/application.properties.example src/main/resources/application.properties
```

Para um MongoDB local sem autenticação na porta `27017`, adicione as propriedades abaixo ao arquivo.

```properties
spring.mongodb.uri=mongodb://127.0.0.1:27017/hospmanager
spring.mongodb.database=hospmanager
```

Para o Atlas, use a URI `mongodb+srv://` fornecida pelo cluster, um usuário de banco com acesso à base escolhida e uma origem permitida na lista de acesso à rede. Informe o mesmo nome de base na URI e em `spring.mongodb.database`. As propriedades também podem ser passadas pelas variáveis `SPRING_MONGODB_URI` e `SPRING_MONGODB_DATABASE`. Mantenha credenciais no ambiente ou no arquivo local, que é ignorado pelo Git.

Ao remover uma configuração local ou trocar de branch, inclua `clean` no próximo comando Maven para descartar cópias antigas da configuração em `target`.

### Preparar o primeiro acesso

Em uma base nova, defina o e-mail da primeira conta administrativa e um código de convite secreto de 32 a 128 caracteres antes de iniciar a aplicação. No PowerShell 7, use os comandos abaixo.

```powershell
$env:HOSPMANAGER_ADMIN_EMAIL = 'administracao@seu-hospital.example'
$env:HOSPMANAGER_ADMIN_CONVITE = [Convert]::ToHexString([System.Security.Cryptography.RandomNumberGenerator]::GetBytes(32))
```

Substitua o e-mail de exemplo e consulte `$env:HOSPMANAGER_ADMIN_CONVITE` no mesmo terminal para obter o código do cadastro. Essas variáveis são necessárias para emitir o primeiro convite. Depois que a conta estiver ativa, remova-as do ambiente usado nos próximos inícios da aplicação.

### Iniciar a aplicação

Use o terminal em que configurou as variáveis de ambiente.

| Sistema | Desenvolvimento | Empacotar |
| --- | --- | --- |
| Windows (PowerShell) | `.\mvnw.cmd spring-boot:run` | `.\mvnw.cmd clean package` |
| Linux ou macOS | `./mvnw spring-boot:run` | `./mvnw clean package` |

Abra [o HospManager em localhost](http://localhost:8080). Para usar outra porta HTTP, defina `SERVER_PORT`. O pacote também pode ser iniciado com `java -jar target/HospManager-0.0.1-SNAPSHOT.jar`, mantendo a configuração de conexão disponível.

No primeiro acesso, abra [o cadastro de Administração](http://localhost:8080/cadastro/administracao), informe o e-mail e o código configurados e crie uma senha. Em seguida, faça login. Em **Gerenciar acessos**, a Administração pode gerar convites vinculados ao e-mail e ao perfil de cada pessoa. Os convites valem 48 horas e podem ser usados uma vez.

## Páginas da aplicação

| Página | Rota | O que permite fazer |
| --- | --- | --- |
| Login | `/login` ou `/login/{perfil}` | Entrar com e-mail e senha. O menu mostra o nome e o perfil da conta autenticada e oferece a opção **Sair**. |
| Cadastro | `/cadastro` ou `/cadastro/{perfil}` | Escolher o perfil e ativar a conta com o convite recebido. |
| Gerenciar acessos | `/administracao/acessos` | Emitir convites. Uso exclusivo da Administração. |
| Visão geral | `/` ou `/index.html` | Consultar atendimentos concluídos por período, modalidade e profissional, além dos totais atuais de pacientes, profissionais, internações, quartos e leitos. |
| Pacientes | `/pacientes.html` | Cadastrar, buscar, editar e inativar pacientes e abrir seus prontuários. |
| Profissionais de saúde | `/profissionais.html` | Consultar e cadastrar profissionais e configurar suas disponibilidades. |
| Consultas | `/consultas.html` | Agendar, filtrar, confirmar, iniciar ou concluir consultas, além de cancelar e registrar não comparecimento. |
| Internações | `/internacoes.html` | Admitir pacientes, acompanhar internações e registrar altas que liberam os leitos. |
| Quartos e leitos | `/quartos.html` | Gerenciar quartos e consultar capacidade, ocupação e vagas. |
| Prontuário e histórico | `/historico-medico.html` | Selecionar o paciente e consultar registros, consultas, internações, emergências e procedimentos. Links de outras telas já selecionam o paciente pelo parâmetro `pacienteId`. |
| Emergências | `/emergencias.html` | Registrar chegadas, acompanhar a fila por prioridade, chamar o próximo paciente e concluir atendimentos. |
| Procedimentos | `/procedimentos.html` | Agendar procedimentos cirúrgicos e acompanhar seu início, cancelamento e conclusão. |

O parâmetro `{perfil}` aceita `administracao` (Administração), `recepcao` (Recepção) e `profissional` (Profissional de saúde). Ao tentar abrir uma tela interna sem sessão, o usuário vai para `/login` e retorna à página solicitada após entrar.

### Capturas das interfaces

<details>
<summary>Login, cadastro e gerenciamento de acessos</summary>

![Login](screenshots/login.png)

![Escolha do perfil para cadastro](screenshots/cadastro_perfis.png)

![Cadastro por convite](screenshots/cadastro.png)

![Gerenciamento de acessos](screenshots/acessos.png)

</details>

<details>
<summary>Pacientes, profissionais e consultas</summary>

![Pacientes](screenshots/pacientes.png)

![Profissionais de saúde](screenshots/profissionais.png)

![Consultas](screenshots/consultas.png)

</details>

<details>
<summary>Internações, quartos e prontuário</summary>

![Internações](screenshots/internacoes.png)

![Quartos e leitos](screenshots/quartos.png)

</details>

## Backend e API

A mesma aplicação Spring Boot renderiza as páginas com Thymeleaf e serve a API JSON. Em `src/main/java/com/praticamodular/HospManager`, os controllers recebem requisições, os services aplicam as regras de negócio e os repositories acessam o MongoDB. DTOs definem os contratos HTTP. Os templates ficam em `src/main/resources/templates` e os scripts em `src/main/resources/static/js`.

Após fazer login, consulte a documentação interativa em [`/docs`](http://localhost:8080/docs), conforme definido no arquivo de configuração de exemplo. O contrato OpenAPI em JSON fica em [`/v3/api-docs`](http://localhost:8080/v3/api-docs).

### Rotas da API

| Recurso | Método e rota | Filtros e operações |
| --- | --- | --- |
| Indicadores | `GET /api/dashboard` | `inicio` e `fim` opcionais em `AAAA-MM-DD`, com limites inclusivos. |
| Pacientes | `GET /pacientes`, `POST /pacientes`, `GET /pacientes/{id}`, `PUT /pacientes/{id}`, `DELETE /pacientes/{id}` | Lista os pacientes ativos e filtra por `nome`. O `DELETE` inativa o cadastro. |
| Histórico médico | `GET /pacientes/{id}/historico` | Consulta o prontuário e os atendimentos do paciente. |
| Profissionais | `GET /profissionais`, `POST /profissionais`, `GET /profissionais/{id}`, `PUT /profissionais/{id}`, `DELETE /profissionais/{id}` | Lista os profissionais ativos e filtra por `especialidade`. O `DELETE` inativa o cadastro. |
| Procedimentos e encaminhamentos por profissional | `GET /profissionais/{id}/procedimentos`, `POST /profissionais/{id}/procedimentos`, `POST /profissionais/{id}/encaminhamentos` | Consulta ou associa procedimentos a um cirurgião e registra encaminhamentos de clínicos gerais. |
| Consultas | `GET /consultas`, `POST /consultas`, `GET /consultas/{id}`, `PATCH /consultas/{id}/{acao}` | Filtros `pacienteId`, `medicoId`, `status` e `data`. Ações `confirmar`, `iniciar`, `concluir`, `cancelar` e `nao-compareceu`. |
| Internações | `GET /internacoes`, `POST /internacoes`, `GET /internacoes/{id}`, `PUT /internacoes/{id}`, `PATCH /internacoes/{id}/alta`, `DELETE /internacoes/{id}` | Filtros `status` e `pacienteId`. O `DELETE` retorna `409` para internações existentes, preservando o histórico. |
| Quartos | `GET /quartos`, `POST /quartos`, `GET /quartos/disponiveis`, `GET /quartos/{id}`, `PUT /quartos/{id}`, `DELETE /quartos/{id}` | Lista a ocupação atual ou apenas quartos com vagas. A exclusão exige que o quarto não tenha histórico de internação. |
| Emergências | `GET /emergencias`, `POST /emergencias`, `GET /emergencias/{id}`, `POST /emergencias/chamar-proximo`, `PATCH /emergencias/{id}/concluir` | Registra a chegada e acompanha o andamento da fila. |
| Procedimentos cirúrgicos | `GET /procedimentos`, `POST /procedimentos`, `GET /procedimentos/{id}`, `PATCH /procedimentos/{id}/{acao}` | Ações `iniciar`, `cancelar`, `pre-operatorio` e `concluir`. |

As listas de pacientes, profissionais e consultas aceitam `page`, `size` e `sort`, com a primeira página em `page=0`. Use, por exemplo, `GET /pacientes?page=0&size=20&sort=nome,asc`.

No dashboard, o período filtra consultas, emergências e procedimentos concluídos pela data registrada no atendimento. É possível enviar apenas uma das datas. Pacientes e profissionais ativos, internações ativas e ocupação de quartos e leitos refletem a situação atual. Um quarto com pelo menos um leito livre conta como disponível.

### Sessão, CSRF e erros

A API usa o cookie de sessão `JSESSIONID`, obtido no login. Para chamadas autenticadas de escrita, envie também o token CSRF. As telas leem as metatags `_csrf` e `_csrf_header` do HTML e enviam o token pelo cabeçalho indicado. Os formulários de conta usam `POST /login`, `POST /cadastro/{perfil}`, `POST /logout` e `POST /administracao/acessos`, também com CSRF.

Em uma aba do HospManager com sessão ativa, use o console do navegador para consultar o painel.

```javascript
const resposta = await fetch('/api/dashboard?inicio=2026-10-01&fim=2026-10-31');
const indicadores = await resposta.json();
console.log(indicadores);
```

O formato de erro inclui `timestamp`, `status`, `erro`, `mensagem` e `path`. Quando há erros de validação de campos, inclui também `detalhes` com o campo e a mensagem.

| HTTP | Significado |
| --- | --- |
| `400` | Corpo, campo ou parâmetro inválido |
| `401` | Sessão ausente ou expirada em uma chamada à API |
| `403` | Acesso negado ou token CSRF inválido ou ausente em uma chamada autenticada |
| `404` | Recurso não encontrado |
| `409` | Conflito, como um quarto com número já cadastrado |
| `422` | Regra de negócio violada, como um período invertido no dashboard |

## Tecnologias

| Ferramenta | Uso |
| --- | --- |
| **Java 25** e **Maven 3.9.16** via Wrapper | Compilação, execução, testes e empacotamento. |
| **Spring Boot 4.1.1** e **Spring MVC** | Configuração da aplicação, páginas e endpoints REST. |
| **Spring Security 7.1.1** | Login por sessão, autorização, proteção CSRF e hash de senhas com PBKDF2. |
| **Spring Data MongoDB** e **MongoDB** | Persistência de cadastros, atendimentos, prontuários, contas e convites. |
| **Jakarta Bean Validation** | Validação dos campos enviados pelos formulários e pela API. |
| **Thymeleaf 3.1.5**, **HTML**, **JavaScript**, **CSS** e **Tailwind CSS via CDN** | Renderização e estilização das telas e consumo da API. |
| **springdoc-openapi 3.1.1** e **Swagger UI** | Contrato e documentação da API. |
| **JUnit Jupiter**, **Mockito**, **MockMvc** e **Spring Security Test** | Testes unitários, de contexto e de integração HTTP. |

## Testes

Execute `.\mvnw.cmd test` no Windows ou `./mvnw test` no Linux e macOS. A suíte padrão inclui um teste que carrega o contexto Spring com a configuração ativa.

Para incluir os testes de integração do dashboard e da autenticação, mantenha um MongoDB local ativo e execute o comando abaixo.

```powershell
.\mvnw.cmd test '-Dhospmanager.mongo.integracao=true' '-Dspring.mongodb.uri=mongodb://127.0.0.1:27017/hospmanager_teste_contexto' '-Dspring.mongodb.database=hospmanager_teste_contexto'
```

No Linux ou macOS, substitua `.\mvnw.cmd` por `./mvnw`. Se o MongoDB estiver em outra porta local, ajuste a URI e acrescente `-Dhospmanager.mongo.porta=PORTA`. Os testes de integração usam bases temporárias próprias e as removem ao concluir. Eles cobrem contagens e limites do dashboard, persistência, cadastro por convite, login, autorização e logout.

## Modelagem

[Diagrama UML](documents/HospManager_DiagramaUML.pdf) · [Cartões CRC](documents/HospManager_CartoesCRC.pdf)
