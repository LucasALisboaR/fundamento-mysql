# AGENTS.md — Reserva de Salas (`fundamento-mysql`)

## 1. Princípio de Simplicidade (Ponytail)
- Construir a **menor solução completa** que atenda às regras **RN01–RN14** (seção 5), sem abstrações especulativas, sem wrappers desnecessários e sem frameworks extras.
- Stack fixa: **Java 17**, **Servlet 4.0**, **JSP + JSTL**, **HTML/CSS/JS puro (sem build)**, **Hibernate 5.6** (pool c3p0), **MySQL 8** e **JUnit 5 + Testcontainers**.
- **Fora do escopo:** login/autenticação com senha (sem BCrypt) e Flyway.

## 2. Divisão de Trabalho
- **Frontend (JSP, JSTL, HTML, CSS, JS puro):** implementado 100% pelo agente.
- **Backend (Java 17, DAO, Service, Servlet, Filter, Testes):** ensino guiado passo a passo antes/durante a implementação.

## 3. Convenções Obrigatórias
- **Nomes em PT-BR no domínio** (classes, campos, métodos e colunas): `Usuario`, `Perfil`, `Sala`, `Recurso`, `Reserva`, `SerieReserva`, `StatusReserva`, `TipoRecorrencia`, `Bloqueio` e tabelas `usuario`, `sala`, `recurso`, `sala_recurso`, `serie_reserva`, `reserva`, `bloqueio`.
- **Pacotes:** entidades em `br.com.reserva.model`; `HibernateUtils` em `br.com.config`; demais camadas em `br.com.reserva.dao`, `br.com.reserva.service`, `br.com.reserva.servlet`, `br.com.reserva.filter` e `br.com.reserva.listener` (listeners do ciclo de vida da aplicação, ex.: o job da RN09). Separação **por papel**, não por tipo de construção Java: enums persistidos (`Perfil`, `StatusReserva`, `TipoRecorrencia`) ficam em `model`; records e enums de entrada/saída dos services (`PedidoDeSerie`, `PreviaDaSerie`, `Ocorrencia`, `OcorrenciaConflitante`, `SalaEncontrada`, `ModoDeCriacao`, `EscopoDaSerie`) em `br.com.reserva.service.dto`; view models das telas (`ReservaNaAgenda`, `BloqueioNaAgenda`, `MarcaDeHora`) em `br.com.reserva.servlet.view`.
- **Banco:** schema `reserva_salas`, criado pelo script SQL em `docker/init/` (executado pelo container MySQL na primeira subida). O script começa com `SET NAMES utf8mb4;` (sem isso o cliente do entrypoint lê o arquivo como latin1 e grava acentos corrompidos, ex.: "VideoconferÃªncia"). JSPs declaram `pageEncoding="UTF-8"` no próprio arquivo (e `web.xml` tem `<jsp-config>` com UTF-8): a diretiva do `cabecalho.jspf` incluído não vale para a página que o inclui. Hibernate com `hibernate.hbm2ddl.auto=validate` e `hibernate.jdbc.time_zone=UTC`: toda mudança de entidade exige ajustar o script.
- **Senha do banco:** **não** fica no `hibernate.cfg.xml`. O `HibernateUtils` usa `System.getProperty("hibernate.connection.password")` (testes/Testcontainers) e, sem ela, a variável de ambiente `MYSQL_ROOT_PASSWORD` (a mesma do `.env` do Docker); sem nenhuma das duas, falha na subida com `IllegalStateException` explicando o que configurar. No Eclipse, a variável vai em *Run Configurations → Tomcat → Environment*.
- **Datas e Fusos:** usar apenas `java.time` (`Instant`, `LocalTime`, `LocalDate`, `ZonedDateTime`, `DayOfWeek`) e `Clock` injetável nos services. Proibido `java.util.Date` e `Calendar`. Persistir horários em UTC e validar funcionamento/recorrência no `ZoneId` da sala.
- **Concorrência:** lock pessimista na linha da sala (`LockModeType.PESSIMISTIC_WRITE`) antes de checar sobreposição e inserir reserva, validado por teste de 20 threads com `CountDownLatch` em MySQL real (Testcontainers).
- **Ciclo de vida (RN09):** job a cada 1 minuto (`ScheduledExecutorService` em `ServletContextListener`) com `UPDATE` condicional idempotente para `NAO_COMPARECEU` / `CONCLUIDA`.
- **Notificações (RN14):** apenas registradas em log (sem envio real de e-mail).

---

# Projeto: Reserva de Salas

> Projeto de desenvolvimento para programador **pleno**, construído sobre o projeto-base `java-mysql-fundamentos`.

## 4. Visão

Um sistema web em que funcionários reservam salas de reunião por horário. Há regras de conflito, reservas recorrentes e liberação automática de sala quando ninguém aparece.

O valor didático está em dois problemas que **parecem fáceis e não são**:

- **Concorrência:** duas pessoas clicando em "reservar" para o mesmo horário no mesmo segundo.
- **Datas:** intervalos, fusos horários e recorrência ("toda terça às 10h").

**Stack:** a mesma do projeto-base (Servlet, JSP, Hibernate 5.6 e MySQL 8), agora com Java 17.

### Perfis de usuário

| Perfil | Pode |
|---|---|
| **Colaborador** | Ver a agenda das salas, reservar, editar e cancelar **as próprias** reservas, fazer check-in |
| **Administrador** | Cadastrar salas e recursos, bloquear sala para manutenção, cancelar qualquer reserva, ver relatórios |

## 5. Regras de negócio

Estas regras são o "contrato" do projeto. **Cada uma vira pelo menos um teste automatizado.**

### Intervalos

- **RN01:** Toda reserva é um intervalo **semiaberto** `[início, fim)`. Uma reserva das 10:00 às 11:00 e outra das 11:00 às 12:00 **não** conflitam.
- **RN02:** Duas reservas conflitam quando `inicioA < fimB` **e** `fimA > inicioB`, na mesma sala. Essa é a única fórmula de sobreposição aceita.
- **RN03:** Horários em múltiplos de 15 minutos, com duração mínima de 15 minutos e máxima de 4 horas.
- **RN04:** Reservas só dentro do horário de funcionamento da sala (por exemplo, seg–sex, 07:00–20:00).
- **RN05:** Antecedência máxima de 60 dias; não é possível reservar no passado.

### Capacidade e recursos

- **RN06:** O número de participantes não pode passar da capacidade da sala.
- **RN07:** A busca permite filtrar por recurso (projetor, TV, videoconferência) e por capacidade mínima.

### Ciclo de vida da reserva

- **RN08:** Os estados possíveis são:
  - `CONFIRMADA → EM_USO → CONCLUIDA`
  - `CONFIRMADA → CANCELADA`
  - `CONFIRMADA → NAO_COMPARECEU`

  Qualquer transição fora dessas é rejeitada.
- **RN09:** **Check-in obrigatório.** Se ninguém fizer check-in até 15 minutos depois do início, a reserva vira `NAO_COMPARECEU` e a sala fica livre no resto do horário.
- **RN10:** Só se cancela antes do início. Reservas canceladas e de quem não compareceu deixam de bloquear o horário.

### Recorrência

- **RN11:** Uma reserva pode se repetir diariamente, semanalmente (em dias escolhidos) ou mensalmente, até uma data final, respeitando a RN05.
- **RN12:** Ao criar uma série, **todas** as ocorrências são validadas. Se alguma conflitar, o sistema mostra quais conflitam e o usuário escolhe entre cancelar tudo ou criar só as livres. Nunca há criação parcial silenciosa.
- **RN13:** Editar ou cancelar uma ocorrência oferece três opções: *só esta*, *esta e as seguintes* ou *todas*.

### Bloqueios administrativos

- **RN14:** Um administrador pode bloquear uma sala por um período (manutenção). Se já houver reservas nesse período, ele vê a lista antes de confirmar; ao confirmar, elas são canceladas e os donos, notificados.

---

## 6. Estado atual e próximas etapas

> Atualizado em 10/12/2026 (etapas 1–5 e bug do `LocalTime` concluídos: **backend das regras RN01–RN14 completo**; etapa 6 em andamento: fatias 1–5 da web prontas (5 = filtro de administrador + tela de bloqueio), "minhas reservas" e CRUD de recursos no backend; próximas: tela de recursos e `SalaService`; limpezas concluídas: arquivos herdados removidos e senha do banco lida de `MYSQL_ROOT_PASSWORD`).

### Concluído

| Regra / requisito | Onde | Testes |
|---|---|---|
| RN01, RN02 (semiaberto, fórmula de conflito) | `ReservaDAO.existeConflito` (HQL ignora a própria reserva pelo id) | `ReservarIntegracaoTest` |
| RN03–RN06 (múltiplos de 15, duração ≤ 4h, funcionamento no fuso da sala, passado/60 dias, capacidade) | `ReservaService.validar` | `ReservaServiceTest` (unitário, `Clock` fixo, assert de mensagem) |
| RN08 (tabela de transições) | `StatusReserva.podeIrPara` | `StatusReservaTest` |
| RN10 (`CANCELADA`/`NAO_COMPARECEU` não bloqueiam; só cancela antes do início) | HQL `status not in (:ignorados)`; `ReservaService.cancelar` (dono ou ADMINISTRADOR; recusa se `inicio <= agora`) | `ReservarIntegracaoTest`, `CancelarIntegracaoTest` |
| RN09 (check-in) | `ReservaService.fazerCheckin` (só o dono; janela `[inicio, inicio + LIMITE_CHECKIN)`; grava `checkinEm = agora`) | `CheckinIntegracaoTest` (fronteiras 15 e 16 min) |
| Edição (reservas próprias) | `ReservaService.editar(reservaId, salaId, titulo, novoInicio, novoFim, usuario)`: lock na sala **de destino** (`salaId` obrigatório, vem do formulário) → lock na reserva → só o dono → só `CONFIRMADA` antes do início → `set` parcial (`null`/título em branco = não altera) → `validar` → `existeConflito` | `EditarIntegracaoTest` (inclui troca de sala, conflito no destino e "mover sobre ela mesma") |
| RN09 (job) | `ReservaDAO.marcarNaoCompareceu`/`marcarConcluidas` (UPDATE condicional idempotente) + `ReservaService.processarCicloDeVida()`; `CicloDeVidaListener` (`@WebListener`, `scheduleWithFixedDelay` de 1 min em executor de 1 thread, `try/catch` + log `SEVERE` para o agendamento não morrer, `shutdown` + `awaitTermination` no `contextDestroyed`) | `CicloDeVidaIntegracaoTest` (relógio fixo) e `CicloDeVidaListenerTest` (relógio real, captura do log com `Handler`) |
| Concorrência | `ReservaService.reservar`: uma transação com `SalaDAO.buscaUmETravaSala` (`PESSIMISTIC_WRITE`) → `existeBloqueio` → `existeConflito` → `persist` | `ReservarIntegracaoTest` (20 threads + `CountDownLatch`) |
| Horários locais da sala sem conversão de fuso | `LocalTimeConverter` em `Sala.abertura`/`fechamento` | `MapeamentoDeHorariosTest` |
| RN14 (parte 1: bloqueio impede reservar/editar) | `BloqueioDAO.existeBloqueio` (fórmula da RN02 na tabela `bloqueio`; bloqueio não tem status); chamado no `reservar` e no `editar` **após o lock da sala**; no `editar`, com o intervalo **resultante** (após os `set` e o `validar`), nunca com os parâmetros (podem ser `null`) | `BloqueioIntegracaoTest` |
| RN14 (prévia e confirmação) | `BloqueioService.listarReservasAfetadas` (só leitura) e `BloqueioService.bloquear`: permissão → `fim > inicio` → início não no passado (`isBefore(clock)`; "agora" é aceito) → motivo não em branco → lock na sala → `buscarConfirmadasNoPeriodo` **na mesma sessão** (entidades gerenciadas; o dirty checking grava o `CANCELADA`) → `podeIrPara` + `setStatus` → `persist` do `Bloqueio` → commit → **só então** `notificarDonos` (log `INFO`, nunca notifica o que não foi gravado) → devolve a lista | `PreviaBloqueioIntegracaoTest`, `BloquearIntegracaoTest` (confere o banco, não só a lista; log capturado com `Handler`) |
| RN11, RN12 (prévia da série) | `SerieService.previa(PedidoDeSerie, usuario)`: só leitura, sem transação nem lock → `validarSerie` (datas invertidas, semanal sem dias, `dataFim` > hoje + 60 no fuso da sala: exceção para a série inteira) → `classificar` | `PreviaSerieIntegracaoTest` (confere que nada é gravado) |
| RN12 (criar série) | `SerieService.criar(pedido, ModoDeCriacao, usuario)`: uma transação → lock na sala (`buscaUmETravaSala`) → `validarSerie` → `classificar` **de novo** (não confia na prévia do front) → `TUDO_OU_NADA` com conflitante ou `SO_LIVRES` sem livre: exceção, nada gravado → `persist` da `SerieReserva` → `persist` das livres com `setSerie` → commit → devolve a classificação real. Modo `null` = tudo ou nada | `CriarSerieIntegracaoTest` (inclui 10 threads criando a mesma série: só uma grava) |
| RN13 (cancelar com escopo) | `SerieService.cancelar(reservaId, EscopoDaSerie, usuario)`: `SO_ESTA` delega a `ReservaService.cancelar` (que agora devolve a `Reserva`); demais: existe → dono ou ADMINISTRADOR → tem série → lock na `SerieReserva` (`SerieReservaDAO.buscaUmETravaSerie`) → `ReservaDAO.buscarFuturasConfirmadasDaSerieETrava(serieId, aPartirDe, agora)` (`aPartirDe` = agora em `TODAS`, início da escolhida em `ESTA_E_SEGUINTES`) → escolhida tem de estar na lista → `podeIrPara` + `CANCELADA` → devolve as canceladas | `CancelarSerieIntegracaoTest` |
| RN13 (editar com escopo) | `SerieService.editar(reservaId, escopo, salaId, titulo, novaHoraInicio, novaHoraFim, usuario)` → `PreviaDaSerie`: `salaId` obrigatório → lock na sala **de destino** (primeira leitura) → existe → só o dono → tem série → troca de sala só com `TODAS` → mesma busca travada do cancelar (`SO_ESTA` filtra a lista para a escolhida) → escolhida na lista → por reserva: dia lido no fuso da sala antiga, hora nova (`null` = mantém) montada no fuso da sala de destino, `horaFim > horaInicio` checado **antes** dos `set` (senão o auto-flush da próxima query manda um `UPDATE` que viola o `CHECK`) → `motivoDoConflito` → conflito: `rollback` e devolve as conflitantes; senão `commit`. `ReservaService.editar` recusa troca de sala em reserva de série | `EditarSerieIntegracaoTest`, `EditarIntegracaoTest` |
| RN07 (busca) | `BuscaService.buscaSalas(recursoIds, capacidadeMinima, dia, horaInicio, horaFim)` → `List<SalaEncontrada(sala, recursosFaltando)>`: sem transação → filtros `null` = sem restrição → horário incompleto ou invertido: exceção (erro do pedido, não da sala) → `RecursoDAO.buscarPorId` (ids; `Set` vazio devolve `List.of()` sem query, por causa do `IN ()`) → `SalaDAO.buscarPorCapacidadeMinima` → por sala: com horário, `Instant` montado **no fuso da sala** e reserva transitória em `estaLivre` (`validar` → `existeBloqueio` → `existeConflito`); recursos faltando comparados por id → ordena por quantidade faltando e nome | `BuscaIntegracaoTest` |
| Minhas reservas (apoio à tela) | `ReservaDAO.buscarProximasDoUsuario` (`JOIN FETCH r.sala`, para a tela ler a sala depois que a sessão fecha; `fimUtc > agora` — a reunião em andamento continua na lista, é a hora do check-in; só `CONFIRMADA`/`EM_USO`; ordem cronológica) + `ConsultaService.listarProximasDoUsuario(usuario, agora)` (o `agora` vem por parâmetro: `ConsultaService` não tem `Clock`) | `MinhasReservasIntegracaoTest` |
| Cadastro de recursos | `RecursoService.criar/alterar/excluir` (só ADMINISTRADOR; nome não em branco e com `trim`; nome repetido checado antes do banco com `RecursoDAO.existeComNome(nome, ignorarId)` — sem distinguir maiúsculas, pela collation; no `alterar`, o próprio id é ignorado e o `setNome` é gravado pelo dirty checking; recurso em uso numa sala não é excluído (`buscaSeRecursoEstaEmUso`), para não violar a FK de `sala_recurso`) | `RecursoIntegracaoTest` |
| Infra de testes | `ReservaIntegracaoBase` (abstract: clock fixo 07/12 09:00, sala seg–sex 07:00–22:00, usuário COLABORADOR, helpers `reserva`, `horario`, `gravar`, `gravarUsuario`, `gravarSala` (também `gravarSala(nome, capacidade, recursos...)`), `gravarRecurso`, `gravarBloqueio`, `contarReservas`, `contarBloqueios`, `statusNoBanco`, `reservaNoBanco`, `salaIdNoBanco`, `assertReservaInalterada`); `IntegracaoMySqlTest` (Testcontainers MySQL 8.2 singleton, schema de `docker/init`, `limparBanco()`); `HibernateUtils` aceita URL/usuário/senha via `System.getProperty` (a senha, sem a propriedade, vem de `MYSQL_ROOT_PASSWORD`) | `IntegracaoMySqlSmokeTest` |

**Padrões já adotados (seguir nas próximas etapas):**
- O service abre a `Session`/transação; os DAOs recebem a `Session` e **não** capturam exceções (rollback + relançar no service).
- O lock da sala é a **primeira** leitura da transação (snapshot do REPEATABLE READ).
- Testes conferem a **mensagem** da `RegraNegocioException`, não só o tipo; integração confere também o estado do banco (`statusNoBanco`/`reservaNoBanco`), inclusive que **nada mudou** nos casos de erro. Cenários que o `reservar` recusaria (passado, horários quebrados) são montados com o helper `gravar`.
- Mudança de status de uma reserva existente: lock na **própria reserva** (`ReservaDAO.buscaUmETravaReserva`) como primeira leitura; criar/editar intervalo: lock na **sala de destino** (onde um conflito pode nascer; a sala de origem só libera horário e não precisa de lock).
- Ordem de locks sempre **sala → reserva** (evita deadlock com o RN14, que também trava a sala antes das reservas).
- Ordem das checagens: **existe → permissão → horário → transição (`podeIrPara`)** — quem não tem permissão não recebe pistas sobre a reserva.

- Novo campo de data/hora **local** (sem fuso) numa entidade: verificar a coluna com SQL nativo (`CAST(... AS CHAR)`); `LocalTime` precisa do `LocalTimeConverter`. Só `Instant` é persistido em UTC.

- **Organização dos testes de integração:** uma classe por funcionalidade (`ReservarIntegracaoTest`, `CancelarIntegracaoTest`, `CheckinIntegracaoTest`, `EditarIntegracaoTest`, `CicloDeVidaIntegracaoTest`, `BloqueioIntegracaoTest`, `PreviaBloqueioIntegracaoTest`, `BloquearIntegracaoTest`, `ConsultaIntegracaoTest`, `PreviaSerieIntegracaoTest`, `CriarSerieIntegracaoTest`, `CancelarSerieIntegracaoTest`, `EditarSerieIntegracaoTest`, `BuscaIntegracaoTest`, `MinhasReservasIntegracaoTest`, `RecursoIntegracaoTest`), todas `extends ReservaIntegracaoBase`. Funcionalidade nova = classe nova; helper comum = na base.

**Decisões de interpretação das regras:**
- **RN09 — janela do check-in:** o minuto 15 inteiro ainda vale (reserva às 10:00 aceita check-in até 10:15:59). Constante única `LIMITE_CHECKIN = 16 min` no `ReservaService`; o job da etapa 2 deve usar **a mesma constante** (`NAO_COMPARECEU` quando `inicio + LIMITE_CHECKIN <= agora`), para não haver sobreposição nem buraco entre as regras.
- **Check-in e edição só pelo dono**, inclusive para ADMINISTRADOR (check-in prova presença; a tabela de perfis só dá ao admin o poder de **cancelar** qualquer reserva).
- **RN14 — bloqueio:** só ADMINISTRADOR; início do bloqueio não pode estar no passado; reservas afetadas = `CONFIRMADA` que se sobrepõem ao período (RN02) — `EM_USO` é ignorada (não pode ser cancelada pela RN08; a manutenção começa após a reunião). Reservas `CONFIRMADA` já iniciadas (sem check-in) **são** canceladas pelo bloqueio (usa `podeIrPara`, não o método `cancelar`). A prévia é só leitura, sem lock; a confirmação cancela as reservas presentes **no momento da confirmação** (sem comparar com a prévia) e **devolve a lista do que cancelou** para o admin ver o resultado real.
- **RN11 — recorrência (decidido em 09/12):** mensal no dia 29–31 cai no **último dia do mês** quando o mês não tem esse dia (sempre calcular a partir da **primeira** data: `primeira.plusMonths(n)`, nunca da anterior, senão 31/01 → 28/02 → 28/03); datas em que a sala **não funciona** são **puladas** em silêncio (vale para diária, semanal e mensal); `dataFim` além de **hoje + 60 dias** (no fuso da sala) **recusa a série inteira** (RN05), sem criar até o limite. Problemas **por ocorrência** (passado, limite de 60 dias por instante, bloqueio, conflito) não lançam: viram `OcorrenciaConflitante(ocorrencia, motivo)`. Ex.: com o relógio às 09:00, a ocorrência das 10:00 do dia hoje + 60 passa na checagem por data, mas sai conflitante pelo `validar`.
- **RN13 — escopo na série (decidido em 10/12):** enum `EscopoDaSerie { SO_ESTA, ESTA_E_SEGUINTES, TODAS }`. No cancelar, `SO_ESTA` delega ao `ReservaService.cancelar`; no editar, usa o mesmo algoritmo dos outros escopos (filtrando a lista para a escolhida), porque o usuário informa só a hora (`LocalTime`), não o instante. Os demais só atingem ocorrências `CONFIRMADA` **futuras** (RN10); as passadas/`EM_USO`/`CONCLUIDA`/`NAO_COMPARECEU` são histórico e ficam intactas em silêncio. "Esta e as seguintes" = `inicio >= inicio da escolhida`. Reserva sem série com escopo diferente de `SO_ESTA` é recusada. No cancelar, **lock na linha da `SerieReserva`** (ponto único de fila, sem depender da sala); no editar, o lock é a sala de destino, depois as reservas com `PESSIMISTIC_WRITE` em `order by inicioUtc`; a escolhida é conferida **dentro da lista travada** (o `find` inicial sem lock só fornece dono e série, que não mudam). **Edição com escopo (revisto em 10/12):** título, horário (hora local aplicada na data de cada ocorrência, no fuso da sala) e sala; **tudo ou nada** (qualquer conflito → rollback e devolve as conflitantes). **Invariante: uma série, uma sala** (todas as reservas futuras `CONFIRMADA` da série ficam na mesma sala): trocar a sala só com `TODAS`; `SO_ESTA`/`ESTA_E_SEGUINTES` com sala diferente são recusados, e o `ReservaService.editar` individual também recusa troca de sala em reserva de série. Passadas ficam na sala antiga (histórico). Escolhido por simplicidade de concorrência: com o invariante, a edição trava **uma** sala (a de destino, `salaId` obrigatório vindo do formulário, como no `editar` individual) → reservas; a sala antiga só libera horário. Sistemas reais tratam "só esta" como exceção e "esta e as seguintes" como divisão da série; se for preciso, evoluir por **divisão** mantém o invariante.
- **RN07 — busca (decidido em 10/12):** capacidade mínima e disponibilidade no horário são **filtros rígidos** (disponível = passa no `validar`, sem bloqueio e sem conflito, com o horário informado montado no **fuso de cada sala**); recursos **ordenam**, não excluem: `List<SalaEncontrada(sala, recursosFaltando)>` ordenada por quantidade faltando (menor primeiro) e depois por nome. Quando nenhuma sala atende tudo, a tela avisa ("não achamos sala com os N itens; estas têm N−1"), derivado do primeiro resultado ter `recursosFaltando` não vazio. Busca sem horário não checa disponibilidade.
- **Edição:** só reservas `CONFIRMADA` que ainda não começaram (`EM_USO`, `CANCELADA`, `CONCLUIDA`, `NAO_COMPARECEU` são imutáveis); campos editáveis: título, sala e horário.

### Próximas etapas (nesta ordem)

1. ✅ **Ciclo de vida (RN08, RN09 check-in, RN10):** `cancelar`, `fazerCheckin`, `editar`.
2. ✅ **Job RN09:** lógica no service/DAO e `CicloDeVidaListener` em `br.com.reserva.listener`. Logs via `java.util.logging`.
2.1. ✅ **Bug do `LocalTime` corrigido (09/12):** com `hibernate.jdbc.time_zone=UTC`, o Hibernate 5.6 convertia também `LocalTime` para UTC (sala 07:00–22:00 em SP virava 10:00–01:00 e violava o `CHECK`; salas do script eram lidas como 04:00–17:00). Correção: `LocalTimeConverter` (`LocalTime` ↔ texto `"HH:mm:ss"`) com `@Convert` + `columnDefinition = "TIME"` em `Sala.abertura`/`fechamento` — a coluna continua `TIME` (tipo correto; o problema era o transporte, não o armazenamento). `SerieReserva.dataFim` (`LocalDate`) verificado: **não** é afetado. Testes em `MapeamentoDeHorariosTest` (conferem a coluna com `CAST(... AS CHAR)` nativo, pois gravar e reler pelo Hibernate esconderia o bug).
3. ✅ **Bloqueios (RN14):**
   - ✅ **Parte 1:** `BloqueioDAO.existeBloqueio` + checagem no `reservar`/`editar` (ver tabela).
   - ✅ **Parte 2 — prévia:** `ReservaDAO.buscarConfirmadasNoPeriodo(session, salaId, inicio, fim)` (RN02 + `JOIN FETCH` do usuário, ordem cronológica) + `listarReservasAfetadas(salaId, inicio, fim)` (só leitura, sem lock). Testes em `PreviaBloqueioIntegracaoTest`.
   - **Decisão (09/12):** a funcionalidade de bloqueio fica em um **`BloqueioService`** próprio (com `Clock` injetado), para não inchar o `ReservaService`; `listarReservasAfetadas` migra para ele. O `BloqueioService` usa os DAOs diretamente e **não** chama o `ReservaService` (a transação do `bloquear` precisa ser uma só).
   - ✅ **Parte 3 — confirmação:** `BloqueioService.bloquear` (ver tabela). Tudo numa transação (tudo ou nada); **não** reutiliza o método `cancelar` (abre a própria transação e recusa reservas já iniciadas). Lição: entidade buscada em **outra** sessão volta *detached* e o `setStatus` não é gravado.
4. ✅ **Recorrência (RN11–RN13)** — ✅ parte 1 feita: `GeradorDeOcorrencias.gerar(sala, dataInicio, dataFim, horaInicio, horaFim, tipo, diasSemana)` (datas `LocalDate`, horas `LocalTime` — a hora só vira `Instant` junto com a data e o fuso da sala, dentro do laço; `switch` expressão por tipo; dias fechados pulados; mensal sempre a partir da primeira data), testado em `GeradorDeOcorrenciasTest` (unitário, inclui horário de verão de Nova York). ✅ Partes 2 e 3 feitas (`SerieService.previa` e `criar`, ver tabela): o método privado `classificar(session, sala, pedido, usuario)` é **o mesmo** nos dois caminhos (gera as ocorrências, monta uma `Reserva` transitória por ocorrência e testa `validar` → `existeBloqueio` → `existeConflito` via `motivoDoConflito`, que devolve `null` quando livre); records `PedidoDeSerie`, `PreviaDaSerie(livres, conflitantes)`, `OcorrenciaConflitante`; enum `ModoDeCriacao { TUDO_OU_NADA, SO_LIVRES }` em `service.dto` (não é persistido). O `SerieService` chama `ReservaService.validar` (puro, sem transação). ✅ Parte 4 feita (`SerieService.cancelar`/`editar` com `EscopoDaSerie`, ver tabela). Partes: **(1)** `GeradorDeOcorrencias` — função pura, sem banco, testes unitários, devolve `List<Ocorrencia>` (`record Ocorrencia(Instant inicio, Instant fim)`); **(2)** prévia da série (livres × conflitantes com motivo); **(3)** criar série ("tudo ou nada" / "só as livres", lock na sala, revalida tudo na transação); **(4)** editar/cancelar com escopo (RN13). Resumo original: gerar ocorrências no `ZoneId` da sala (diária, semanal em dias escolhidos, mensal) até a data final respeitando RN05; validar todas e devolver as conflitantes; opções "cancelar tudo" / "criar só as livres"; editar/cancelar "só esta / esta e as seguintes / todas".
5. ✅ **Busca (RN07):** `BuscaService` + `RecursoDAO` (`listarTodos` pronto para a tela) + `SalaDAO.buscarPorCapacidadeMinima` (ver tabela e decisão da RN07).
6. 🟡 **Camada web:** identificação sem senha (usuário na `HttpSession`), `Filter` de perfil para rotas de administrador, Servlets, JSPs/CSS/JS (frontend feito pelo agente), cadastro de salas/recursos e relatórios.
   - **Antecipada em 09/12 (a pedido do usuário, para ver algo na tela):** o agente fez também os Servlets desta fatia. **Revisto em 10/12 (orientação do chefe do usuário):** o foco do projeto é **regras de negócio e testes**; a camada web inteira (Servlets, Filter, JSP/CSS/JS) fica com o **agente**. O ensino guiado vale para service, DAO e testes. PrimeFaces foi **descartado** (exige JSF e abandona JSP + Servlets).
   - ✅ **Fatia 1:** `AutenticacaoFilter` (`/*`, UTF-8, libera `/entrar` e `/static/*`); `EntrarServlet` (escolha do usuário, `changeSessionId`), `SairServlet` (POST); `AgendaServlet` (`""` e `/agenda`: sala + dia, linha do tempo no fuso da sala, bloqueios, marcador "agora"); `ReservaAcaoServlet` (`/reservas`, POST `acao=reservar|cancelar|checkin`, PRG + mensagens na sessão via `Mensagens`). Leitura via `ConsultaService` (+ `UsuarioDAO`, `SalaDAO.listarTodas/buscarPorId`, `ReservaDAO.buscarDaSalaNoPeriodo`, `BloqueioDAO.buscarNoPeriodo`). View models como `record` em `servlet.view` (`ReservaNaAgenda`, `BloqueioNaAgenda`, `MarcaDeHora`) — no JSP, acessar com `${r.titulo()}` (EL não enxerga accessors de record sem o `get`). JSPs em `WEB-INF/jsp` (`cabecalho.jspf`, `entrar.jsp`, `agenda.jsp`); `static/css/app.css`, `static/js/app.js`. `ReservaService.LIMITE_CHECKIN` ficou `public` (a tela decide quando mostrar o botão de check-in). A lógica de montagem da tela (posições, horários, `podeCancelar`/`podeFazerCheckin`, linha do "agora") fica em `MontadorDaAgenda` (`Clock` injetável), não no servlet. Testes: `MontadorDaAgendaTest` (unitário, 18) e `ConsultaIntegracaoTest` (9; inclui "dia contado no fuso da sala, não em UTC"). Servlets/filtro não têm teste automatizado (só leem parâmetro e redirecionam; exigiriam Mockito, fora da stack).
   - ✅ **Ajustes da agenda (10/12):** o formulário só oferece horários de início possíveis (`MontadorDaAgenda.horariosDeInicio/Fim(sala, dia)`: hoje começa no próximo múltiplo de 15 min no fuso da sala — o minuto exato ainda vale —, dia passado ou sem tempo para 15 min não oferece nenhum e a tela avisa); reservas do usuário logado em cor cheia (primária / verde em uso), as dos outros em tons neutros, etiqueta "Sua" na lista do dia.
   - ✅ **Fatia 2 — busca (RN07):** `BuscaServlet` (`GET /busca`; parâmetros `recursoId` (vários), `capacidade`, `data`, `inicio`, `fim`, `buscar`; texto em branco = `null`; `forward`, sem PRG, pois não altera nada; erro de regra vai em `mensagemErro` no request) + `busca.jsp` (aviso quando nenhuma sala atende tudo, "Falta: ...", botão que abre a agenda pré-preenchida via `inicio`/`fim`/`participantes` + `#nova-reserva`); `ConsultaService.listarRecursos`; abas Agenda | Encontrar sala no cabeçalho.
   - ✅ **Fatia 3 — recorrência (RN11/RN12):** caixa "Repetir" no formulário da agenda (frequência, dias da semana só no semanal, data final até hoje + 60; o JS troca a ação do form para `/series`); `SerieServlet` (`POST /series`, `acao=previa` → `forward` para `serie-previa.jsp`, só leitura; `acao=criar` + `modo` → PRG para a agenda; se o `criar` recusar, mostra a prévia de novo com a situação atual); a prévia reenvia o pedido em campos `hidden` (o servidor não guarda nada e o `criar` reclassifica). `Parametros` (servlet) concentra a leitura/conversão de parâmetros; `OcorrenciaNaTela` em `servlet.view`.
   - ✅ **Fatia 4 — minhas reservas (RN09, RN10, RN13):** `MinhasReservasServlet` (`GET /minhas-reservas` lista `ConsultaService.listarProximasDoUsuario` agrupada por dia; `POST` `acao=cancelar` sempre via `SerieService.cancelar` com `escopo` (padrão `SO_ESTA`, que delega ao `ReservaService`) e `acao=checkin`; PRG); `EditarReservaServlet` (`/minhas-reservas/editar?id=`: só abre reserva própria, `CONFIRMADA` e futura, achada na lista de próximas; individual → `ReservaService.editar` com dia + horas montados no fuso da sala de destino; série → escolha de escopo e `SerieService.editar` só com horas; conflito → nada gravado e a tela lista as ocorrências conflitantes; erro de regra → formulário de volta com os valores digitados). Regras de tela em `MontadorDeMinhasReservas` (`Clock` injetável), testado em `MontadorDeMinhasReservasTest` (unitário). Aba "Minhas reservas" no cabeçalho.
   - ✅ **Fatia 5 — admin: perfil e bloqueio (RN14):** `AdministradorFilter` (`/admin/*`; sem usuário → `/entrar`, sem depender da ordem dos filtros; perfil diferente de `ADMINISTRADOR` → 403). `BloqueioServlet` (`/admin/bloqueios`: `GET` formulário; `POST acao=previa` → `BloqueioService.listarReservasAfetadas`, só leitura, `forward` com a lista (título, dono, dia, horário); `POST acao=confirmar` → `BloqueioService.bloquear` → PRG para a agenda da sala no dia do início, com mensagem de quantas reservas foram canceladas; erro de regra → formulário de volta com os valores digitados). Início/fim em `datetime-local` (`Parametros.dataHoraOpcional`), interpretados **no fuso da sala**; a prévia reenvia o pedido em campos `hidden` (o servidor não guarda nada; o `bloquear` cancela o que houver no momento da confirmação). View model `ReservaAfetada`. Aba "Bloquear sala" no cabeçalho só para administrador. **Limitação conhecida:** a prévia não valida as regras do `bloquear` (fim depois do início, início no passado, motivo); o erro só aparece ao confirmar. Resolver no backend extraindo a validação do `BloqueioService` para um método usado pelos dois caminhos.
   - **Fatias seguintes (ordem):** 2 busca (RN07) → 3 recorrência (prévia + criar) → 4 minhas reservas + editar/cancelar com escopo → 5 admin: `Filter` de perfil + bloqueio → 6 admin: cadastro de salas/recursos → 7 relatórios.
   - **Pendente:** tela de recursos (backend pronto; fica em `/admin/*`, já protegida pelo `AdministradorFilter`); fatia 6 (cadastro de salas — depende do `SalaService`: criar, ligar recursos, e decidir o que fazer com reservas futuras quando a edição reduz horário/capacidade/dias); fatia 7 (relatórios — definir quais antes).

### Limpezas
- ✅ **(10/12)** Arquivos herdados do projeto-base removidos: `TaskDAO`, `Task`, `tasks.jsp`, `br.com.TaskServlet` e `index2.jsp`.
- ✅ **(10/12)** Senha do MySQL fora do `hibernate.cfg.xml`: vem da variável de ambiente `MYSQL_ROOT_PASSWORD` (ver "Senha do banco" na seção 3). A senha antiga continua no **histórico do Git**; como o banco é local e de estudo, basta não reutilizá-la.
- Nenhuma limpeza pendente. Avisos da aba *Problems* do Eclipse (validador de JSP sem Tomcat como *Targeted Runtime*) são do ambiente local e não exigem mudança no projeto.
