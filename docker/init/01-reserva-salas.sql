SET NAMES utf8mb4;

CREATE DATABASE IF NOT EXISTS reserva_salas
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE reserva_salas;

CREATE TABLE usuario (
  id      BIGINT AUTO_INCREMENT PRIMARY KEY,
  nome    VARCHAR(120) NOT NULL,
  perfil  VARCHAR(20)  NOT NULL,
  ativo   BOOLEAN      NOT NULL DEFAULT TRUE,
  CHECK (perfil IN ('COLABORADOR', 'ADMINISTRADOR'))
);

CREATE TABLE sala (
  id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
  nome                VARCHAR(120) NOT NULL,
  capacidade          INT          NOT NULL,
  fuso_horario        VARCHAR(40)  NOT NULL,
  hora_abertura       TIME         NOT NULL,
  hora_fechamento     TIME         NOT NULL,
  dias_funcionamento  VARCHAR(60)  NOT NULL,
  CHECK (capacidade > 0),
  CHECK (hora_fechamento > hora_abertura)
);

CREATE TABLE recurso (
  id    BIGINT AUTO_INCREMENT PRIMARY KEY,
  nome  VARCHAR(80) NOT NULL UNIQUE
);

CREATE TABLE sala_recurso (
  sala_id     BIGINT NOT NULL,
  recurso_id  BIGINT NOT NULL,
  PRIMARY KEY (sala_id, recurso_id),
  FOREIGN KEY (sala_id)    REFERENCES sala(id),
  FOREIGN KEY (recurso_id) REFERENCES recurso(id)
);

CREATE TABLE serie_reserva (
  id           BIGINT AUTO_INCREMENT PRIMARY KEY,
  tipo         VARCHAR(10) NOT NULL,
  dias_semana  VARCHAR(60) NULL,
  data_fim     DATE        NOT NULL,
  usuario_id   BIGINT      NOT NULL,
  CHECK (tipo IN ('DIARIA', 'SEMANAL', 'MENSAL')),
  FOREIGN KEY (usuario_id) REFERENCES usuario(id)
);

CREATE TABLE reserva (
  id             BIGINT AUTO_INCREMENT PRIMARY KEY,
  sala_id        BIGINT       NOT NULL,
  usuario_id     BIGINT       NOT NULL,
  serie_id       BIGINT       NULL,
  titulo         VARCHAR(120) NOT NULL,
  inicio_utc     DATETIME(6)  NOT NULL,
  fim_utc        DATETIME(6)  NOT NULL,
  participantes  INT          NOT NULL,
  status         VARCHAR(20)  NOT NULL,
  checkin_em     DATETIME(6)  NULL,
  CHECK (fim_utc > inicio_utc),
  CHECK (participantes >= 1),
  CHECK (status IN ('CONFIRMADA', 'EM_USO', 'CONCLUIDA', 'CANCELADA', 'NAO_COMPARECEU')),
  FOREIGN KEY (sala_id)    REFERENCES sala(id),
  FOREIGN KEY (usuario_id) REFERENCES usuario(id),
  FOREIGN KEY (serie_id)   REFERENCES serie_reserva(id)
);

CREATE INDEX idx_reserva_sala_periodo ON reserva (sala_id, inicio_utc, fim_utc);

CREATE TABLE bloqueio (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  sala_id     BIGINT       NOT NULL,
  inicio_utc  DATETIME(6)  NOT NULL,
  fim_utc     DATETIME(6)  NOT NULL,
  motivo      VARCHAR(255) NOT NULL,
  CHECK (fim_utc > inicio_utc),
  FOREIGN KEY (sala_id) REFERENCES sala(id)
);

INSERT INTO usuario (nome, perfil) VALUES
  ('Ana Colaboradora', 'COLABORADOR'),
  ('Bruno Admin', 'ADMINISTRADOR');

INSERT INTO sala (nome, capacidade, fuso_horario, hora_abertura, hora_fechamento, dias_funcionamento) VALUES
  ('Sala Aurora', 8, 'America/Sao_Paulo', '07:00:00', '20:00:00', 'MONDAY,TUESDAY,WEDNESDAY,THURSDAY,FRIDAY'),
  ('Sala Brasa', 4, 'America/Sao_Paulo', '07:00:00', '20:00:00', 'MONDAY,TUESDAY,WEDNESDAY,THURSDAY,FRIDAY');

INSERT INTO recurso (nome) VALUES ('Projetor'), ('TV'), ('Videoconferência');