# AGENTS.md — Reserva de Salas (`fundamento-mysql`)

## 1. Princípio de Simplicidade (Ponytail)
- Construir a **menor solução completa** que atenda às regras **RN01–RN14**, sem abstrações especulativas, sem wrappers desnecessários e sem frameworks extras.
- Stack fixa: **Java 17**, **Servlet 4.0**, **JSP + JSTL**, **HTML/CSS/JS puro (sem build)**, **Hibernate 5.6**, **Flyway**, **MySQL 8**, **BCrypt (`jbcrypt`)**, **Gson** e **JUnit 5 + Testcontainers**.

## 2. Divisão de Trabalho
- **Frontend (JSP, JSTL, HTML, CSS, JS puro):** implementado 100% pelo agente.
- **Backend (Java 17, DAO, Service, Servlet, Filter, Testes):** ensino guiado passo a passo antes/durante a implementação.

## 3. Convenções Obrigatórias
- **Nomes em PT-BR no domínio:** seguir os nomes do documento de requisitos (`Usuario`, `Perfil`, `Sala`, `Recurso`, `Reserva`, `StatusReserva`, `TipoRecorrencia`, `Bloqueio`, `HistoricoReserva`) e suas tabelas/colunas (`usuario`, `sala`, `recurso`, `sala_recurso`, `reserva`, `bloqueio`, `historico_reserva`).
- **Pacotes:** `br.com.model`, `br.com.dao`, `br.com.service`, `br.com.config`, `br.com.servlet`, `br.com.filter`.
- **Banco e Migrações:** schema `reserva_salas`, versionado via Flyway (`src/main/resources/db/migration/V1__schema_inicial.sql`, `V2__seed_dados.sql`), Hibernate configurado com `hibernate.hbm2ddl.auto=validate` e `hibernate.jdbc.time_zone=UTC`.
- **Datas e Fusos:** usar apenas `java.time` (`Instant`, `LocalTime`, `LocalDate`, `ZonedDateTime`) e `Clock` injetável nos services. Proibido `java.util.Date` e `Calendar`. Persistir horários em UTC e validar funcionamento/recorrência no `ZoneId` da sala.
- **Concorrência:** Lock pessimista na linha da sala (`LockModeType.PESSIMISTIC_WRITE`) antes de checar sobreposição e inserir reserva, validado por teste de 20 threads com `CountDownLatch` em MySQL real (Testcontainers).
- **Ciclo de vida e RN14:** job a cada 1 minuto (`ScheduledExecutorService` em `ServletContextListener`) com `UPDATE` condicional idempotente para `NAO_COMPARECEU` / `CONCLUIDA`; bloqueios (RN14) registram cancelamento em `HistoricoReserva` e log (sem envio real de e-mail).
