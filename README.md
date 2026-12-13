# Reserva de Salas

Sistema web para reserva de salas de reunião por horário. Funcionários reservam salas, há regras de conflito, reservas recorrentes, check-in e liberação automática de sala quando ninguém aparece.

Este projeto é um exercício de nivelamento. As regras de negócio estão descritas no texto de referência (Visão, Perfis e RN01 a RN14).

## Stack

- Java 17
- Servlet e JSP
- Hibernate 5.6
- MySQL 8.2 (Docker)
- Tomcat 9
- Maven
- Eclipse

## Pré-requisitos

- JDK 17
- Maven (ou o Maven embutido no Eclipse)
- Docker e Docker Compose
- Tomcat 9 (não use Tomcat 10 ou superior: o projeto usa `javax.*`, e a versão 10 usa `jakarta.*`)
- Eclipse com suporte a Maven e Servers

## Estrutura

```
fundamento-mysql/
├── docker/
│   └── init/
│       └── 01-reserva-salas.sql   script de criação do banco e dados iniciais
├── docker-compose.yml             sobe o MySQL 8.2
├── .env                           senha do container (não versionado)
├── pom.xml
└── src/
    ├── main/java/br/com/reserva/  classes do projeto, um pacote por funcionalidade
    │   ├── comum/                 transação, intervalo, exceções, web e log
    │   ├── usuario/ sala/ recurso/
    │   ├── reserva/               reserva, regras RN03–RN06, job da RN09
    │   ├── serie/ bloqueio/ busca/
    │   ├── agenda/ minhasreservas/ relatorio/
    │   └── saude/                 GET /health
    ├── main/resources/
    │   └── hibernate.cfg.xml      configuração do Hibernate
    └── main/webapp/               JSPs e WEB-INF
```

## Banco de dados

O banco é criado automaticamente pelo Docker, a partir do script em `docker/init/`. Esse script roda somente quando o volume do MySQL está vazio, ou seja, na primeira vez que o container sobe.

### 1. Configurar a senha do container

Crie o arquivo `.env` na raiz do projeto, ao lado do `docker-compose.yml`:

```
MYSQL_ROOT_PASSWORD=seu_senha
```

O `.env` não vai para o Git (ele está no `.gitignore`).

### 2. Subir o banco

```bash
docker compose up -d
```

Para conferir se as tabelas foram criadas:

```bash
docker exec -it reserva-mysql mysql -uroot -p reserva_salas -e "SHOW TABLES;"
```

A lista deve mostrar: `bloqueio`, `recurso`, `reserva`, `sala`, `sala_recurso`, `serie_reserva` e `usuario`.

### 3. Recriar o banco do zero

Se você alterar o script SQL, ou se as tabelas não apareceram porque o volume já existia, apague o volume e suba de novo. Isso apaga todos os dados:

```bash
docker compose down -v
docker compose up -d
```

## Configuração da aplicação

A conexão com o banco fica em `src/main/resources/hibernate.cfg.xml`:

- URL: `jdbc:mysql://localhost:3306/reserva_salas?useSSL=false&amp;allowPublicKeyRetrieval=true`
- Usuário: `root`
- Senha: **não fica no arquivo**. A aplicação lê a variável de ambiente `MYSQL_ROOT_PASSWORD`, a mesma do `.env`.

No Eclipse, configure a variável uma vez no Tomcat:

1. Clique duas vezes no Tomcat na view *Servers* → *Open launch configuration*.
2. Aba *Environment* → *Add*: nome `MYSQL_ROOT_PASSWORD`, valor igual ao do `.env`.
3. *Apply* e reinicie o Tomcat.

Sem a variável, a aplicação não sobe e o log mostra `IllegalStateException: Defina a variável de ambiente MYSQL_ROOT_PASSWORD...`.

## Como rodar

1. Suba o banco (seção anterior).
2. No Eclipse, importe o projeto como Maven, se ainda não estiver importado.
3. Faça *Project → Clean*.
4. Adicione o projeto ao Tomcat 9 em *Servers → Add and Remove*.
5. Inicie o Tomcat.
6. Acesse `http://localhost:8080/java-mysql-fundamentos/`.

O caminho é o nome do projeto no Eclipse (`java-mysql-fundamentos`, herdado do projeto-base, definido no `.project`). Se o projeto tiver outro nome na sua máquina, confira em *Servers* → clique duas vezes no Tomcat → aba *Modules*, coluna *Path*.

Sem usuário escolhido, qualquer rota leva para `/entrar`. Depois de escolher, a página inicial é a agenda.

## Logs e saúde

Os logs usam só o `java.util.logging` do JDK e saem no console do Tomcat, uma linha por registro:

```
2026-12-08T13:00:00.123Z INFO    [req=3f9a1c2e usuario=7] br.com.reserva.eventos - Reserva 42 criada na sala 3 ...
```

- `req` é o id da requisição (também devolvido no cabeçalho `X-Request-Id`); `usuario` é o id de quem está logado.
- Cada requisição gera uma linha com método, caminho, status e tempo. Erros 500 saem com a pilha.
- Operações de negócio (reservar, cancelar, check-in, séries, bloqueios, salas, recursos) saem no logger `br.com.reserva.eventos`.
- Consultas SQL acima de 500 ms saem no logger `org.hibernate.SQL_SLOW`.

`GET /health` não exige login e devolve JSON com o estado do banco e do job que marca as reservas sem check-in. Responde `200` quando está tudo certo e `503` quando o banco não responde ou o job está há mais de 3 minutos sem rodar com sucesso.

## Testes

```bash
mvn test
```

Os testes unitários rodam sem banco. Os testes de integração sobem um MySQL 8.2 próprio com Testcontainers, a partir do script de `docker/init/`: precisam do Docker em execução, mas não do container do `docker compose`.

## Problemas comuns

| Sintoma | Causa provável | Solução |
|---|---|---|
| `Public Key Retrieval is not allowed` | Falta o parâmetro na URL | Confira `allowPublicKeyRetrieval=true` na URL, com `&amp;` no XML |
| `Defina a variável de ambiente MYSQL_ROOT_PASSWORD` | Variável não configurada no Tomcat | Veja "Configuração da aplicação" |
| `Access denied for user 'root'` | Valor de `MYSQL_ROOT_PASSWORD` no Tomcat diferente da senha com que o volume foi criado | Iguale ao `.env`; se o `.env` mudou depois da primeira subida, `docker compose down -v` e subir de novo |
| `Host '127.0.0.1' is not allowed to connect` | Inicialização do MySQL interrompida no meio (volume incompleto) | `docker compose down -v` e subir de novo, esperando o log `ready for connections` |
| Tabelas não existem | O volume já existia quando o script foi criado | `docker compose down -v` e subir de novo |
| 404 nas rotas | Tomcat 10 ou superior, ou aplicação não publicada | Use Tomcat 9 e confira o deploy no Servers view |
| `ClassNotFoundException` para uma entidade | Classe ausente no `hibernate.cfg.xml` | Adicione `<mapping class="..."/>` com o pacote correto |
| Alteração não aparece no servidor | Deploy antigo | *Project → Clean* e reinicie o Tomcat |

## Observações

- A pasta `target/` é gerada pelo build e não deve ser versionada. Ela está no `.gitignore`.
- O `.env` e a pasta `target/` não vão para o Git.
- O projeto-base `java-mysql-fundamentos` é a origem deste código. A tabela `tasks` e o banco `estagio` não são usados aqui.
