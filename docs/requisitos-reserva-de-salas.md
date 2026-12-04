# Projeto: Reserva de Salas

> Projeto de desenvolvimento para programador **pleno**, construído sobre o projeto-base `java-mysql-fundamentos`.

## 1. Visão

Um sistema web em que funcionários reservam salas de reunião por horário. Há regras de conflito, reservas recorrentes e liberação automática de sala quando ninguém aparece.

O valor didático está em dois problemas que **parecem fáceis e não são**:

- **Concorrência:** duas pessoas clicando em "reservar" para o mesmo horário no mesmo segundo.
- **Datas:** intervalos, fusos horários e recorrência ("toda terça às 10h").

**Stack:** a mesma do projeto-base (Servlet, JSP, Hibernate 5.6 e MySQL 8), agora com Java 17.

---

## 2. Perfis de usuário

| Perfil | Pode |
|---|---|
| **Colaborador** | Ver a agenda das salas, reservar, editar e cancelar **as próprias** reservas, fazer check-in |
| **Administrador** | Cadastrar salas e recursos, bloquear sala para manutenção, cancelar qualquer reserva, ver relatórios |

---

## 3. Regras de negócio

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

## 4. Modelo de dados

```
usuario          (id, nome, email UNIQUE, senha_hash, perfil, ativo)
sala             (id, nome, capacidade, andar, fuso_horario, hora_abertura,
                  hora_fechamento, dias_funcionamento, ativa, version)
recurso          (id, nome)                         -- projetor, TV...
sala_recurso     (sala_id, recurso_id)              -- N:N
serie_reserva    (id, regra_recorrencia, data_fim, criado_por)
reserva          (id, sala_id, usuario_id, serie_id NULL, titulo,
                  inicio_utc, fim_utc, participantes, status,
                  checkin_em NULL, criado_em, version)
bloqueio         (id, sala_id, inicio_utc, fim_utc, motivo, criado_por)
historico_reserva(id, reserva_id, acao, usuario_id, quando, detalhe)
```

- **Índice crítico:** `reserva(sala_id, inicio_utc, fim_utc)`, porque toda verificação de conflito e toda tela de agenda passam por ele.
- O esquema é versionado com **Flyway**, em migrações `V1__...`, `V2__...`.
- Ocorrências recorrentes são **materializadas**: cada ocorrência vira uma linha em `reserva`, ligada a uma `serie_reserva`. Isso simplifica bastante a verificação de conflito, ao custo de mais linhas. O limite de 60 dias (RN05) mantém esse custo pequeno.

---

## 5. Os dois problemas difíceis

### 5.1 Concorrência: impedir a reserva dupla

**O código ingênuo, que o pleno precisa saber explicar por que está errado:**

```java
if (dao.existeConflito(sala, inicio, fim)) throw new ConflitoException();
dao.salvar(reserva);   // duas threads passam pelo if antes de qualquer uma salvar
```

O nível de isolamento padrão do MySQL (REPEATABLE READ) **não** resolve isso: um `SELECT` comum lê uma "foto" do banco e não bloqueia nada. E uma `UNIQUE` não funciona, porque o conflito é de **sobreposição de intervalos**, não de valores iguais.

**Soluções que o pleno deve avaliar:**

| Abordagem | Como funciona | Prós | Contras |
|---|---|---|---|
| **A. Lock pessimista na sala** | `SELECT ... FOR UPDATE` na linha da `sala` (`LockModeType.PESSIMISTIC_WRITE`), depois verifica conflito e insere | Simples e correta; enfileira as reservas **por sala** | Reservas da mesma sala esperam umas pelas outras (aceitável nesse volume) |
| **B. Tabela de slots** | Cada reserva ocupa slots de 15 minutos, com `UNIQUE(sala_id, slot)` | O banco garante sozinho | Muitas linhas; recorrência e edição ficam mais trabalhosas |
| **C. Lock otimista na sala** | Toda reserva incrementa `sala.version`; em caso de conflito, tenta de novo | Ninguém fica esperando | Precisa de lógica de nova tentativa; sob disputa, gera muitas falhas |

**Recomendação:** implementar a **A** e escrever um documento curto justificando a escolha contra B e C. O que se avalia é o raciocínio, não só o código.

**Critério de aceite obrigatório:** um teste de integração dispara **20 threads** tentando reservar o mesmo horário da mesma sala ao mesmo tempo (sincronizadas com `CountDownLatch`). **Exatamente 1** precisa ter sucesso e 19 precisam receber `ConflitoException`, rodando contra **MySQL real via Testcontainers**, não contra banco em memória.

### 5.2 Datas

- **Armazenar em UTC** (`inicio_utc`, `fim_utc`), usando `Instant` no Java e `hibernate.jdbc.time_zone=UTC`.
- **Exibir e validar no fuso da sala** (`ZoneId`): o horário de funcionamento "07:00–20:00" vale na hora local da sala.
- **Recorrência calculada em hora local e só depois convertida para UTC.** Assim, "toda terça às 10h" continua sendo 10h mesmo se o fuso mudar por horário de verão. O Brasil não tem horário de verão hoje, mas o código não pode depender disso; um teste com `America/New_York` prova que funciona.
- **Proibido usar `java.util.Date` ou `Calendar`**; só `java.time`.
- **Relógio injetável** (`java.time.Clock`) em todos os services. Sem isso não dá para testar a RN05 ("não reservar no passado") nem a RN09 ("15 minutos depois do início").

---

## 6. Liberação automática de quem não comparece (RN09)

- Uma tarefa agendada (`ScheduledExecutorService`, iniciada num `ServletContextListener`) roda a cada minuto.
- Ela precisa ser **idempotente** e segura mesmo com várias instâncias do sistema rodando, usando uma atualização condicional em vez de "ler, decidir e salvar":

  ```sql
  UPDATE reserva SET status = 'NAO_COMPARECEU'
  WHERE status = 'CONFIRMADA' AND checkin_em IS NULL AND inicio_utc < :agoraMenos15
  ```

- A tarefa precisa ser encerrada corretamente no `contextDestroyed`, sem deixar threads soltas no Tomcat.

---

## 7. Telas

1. **Login**
2. **Agenda do dia/semana:** uma grade de salas por horário, com os horários livres clicáveis. É a tela principal.
3. **Nova reserva:** sala, data, horário, participantes, recorrência e pré-visualização das ocorrências com os conflitos destacados.
4. **Minhas reservas:** próximas e passadas, com check-in, edição e cancelamento.
5. **Admin:** CRUD de salas e recursos, bloqueios e relatório de ocupação.

A agenda carrega via `fetch` de um endpoint JSON (`/api/agenda?data=...`), para trocar de dia sem recarregar a página.

---

## 8. Fases e critérios de pronto

| Fase | Entrega | Pronto quando |
|---|---|---|
| **1. Fundação** | Java 17, Flyway, docker-compose, camadas (Servlet → Service → DAO), filtro de transação, log | Sobe com um comando; o projeto-base atual migrado funciona |
| **2. Usuários e salas** | Login com BCrypt, filtro de autenticação, CRUD de salas e recursos (admin) | Rotas protegidas; colaborador não acessa telas de admin |
| **3. Reserva simples** | RN01–RN10, agenda e lock pessimista | **Teste das 20 threads passando**; testes de borda de intervalo (encostado, contido, contendo, idêntico) |
| **4. Recorrência** | RN11–RN13 e pré-visualização de conflitos | Teste de recorrência atravessando mudança de horário de verão |
| **5. Operação** | Check-in, tarefa de liberação, bloqueios (RN14), histórico | Tarefa coberta por teste com `Clock` fixo; histórico registra toda mudança de status |
| **6. Relatórios** *(opcional)* | Taxa de ocupação por sala, taxa de não comparecimento, horários de pico | Consultas agregadas no banco, sem N+1 |

**Estimativa:** de 4 a 6 semanas de trabalho dedicado para as fases 1 a 5.

---

## 9. Fora do escopo

- Integração com Google ou Outlook Calendar
- App mobile
- Aprovação de reserva por gestor
- Envio real de e-mail (um log simulando o envio basta)
- Multiempresa

---

## 10. Critérios de avaliação

| Critério | Peso |
|---|---|
| Concorrência: solução correta, **provada por teste** e justificada por escrito | Alto |
| Datas: UTC, fuso da sala, recorrência correta e `Clock` injetável | Alto |
| Regras de negócio cobertas por testes (uma RN, ao menos um teste) | Alto |
| Arquitetura em camadas, transações e tratamento de erro | Médio |
| Segurança: autenticação, autorização por dono da reserva, XSS e CSRF | Médio |
| Performance: índices e ausência de N+1 na agenda | Médio |
| Didática: README e código legível para juniores | Baixo/médio |

---

## 11. Uso posterior com os juniores

O projeto pronto vira material de aula. Exemplos de exercícios:

- "Adicione o campo `observacao` na reserva", passando por migração, entidade e tela.
- "Rode o teste das 20 threads sem o lock e explique o que aconteceu."
- "Implemente a regra: um colaborador pode ter no máximo 3 reservas futuras."

---

## 12. Decisões em aberto

- [ ] **Prazo** final para o pleno.
- [ ] **Liberdade na concorrência:** a abordagem A (lock pessimista) vem imposta, ou o pleno escolhe e justifica? Deixar livre avalia melhor o raciocínio.
