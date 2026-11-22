-- =====================================================================
-- Gamer Events - Script de creación de la base de datos (MySQL 8.4)
-- =====================================================================

CREATE DATABASE IF NOT EXISTS gamer_events
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE gamer_events;

-- Usuarios de prueba para la API de login. La contraseña se guarda solo como hash BCrypt.
CREATE TABLE usuario (
  id            BIGINT       NOT NULL AUTO_INCREMENT,
  username      VARCHAR(50)  NOT NULL,
  password_hash VARCHAR(100) NOT NULL,
  nombre        VARCHAR(100) NOT NULL,
  rol           VARCHAR(20)  NOT NULL DEFAULT 'USER',
  activo        BOOLEAN      NOT NULL DEFAULT TRUE,
  PRIMARY KEY (id),
  CONSTRAINT uk_usuario_username UNIQUE (username),
  CONSTRAINT ck_usuario_rol CHECK (rol IN ('USER', 'ADMIN'))
) ENGINE = InnoDB;

CREATE TABLE categoria (
  id     BIGINT      NOT NULL AUTO_INCREMENT,
  nombre VARCHAR(60) NOT NULL,
  PRIMARY KEY (id),
  CONSTRAINT uk_categoria_nombre UNIQUE (nombre)
) ENGINE = InnoDB;

CREATE TABLE videojuego (
  id     BIGINT      NOT NULL AUTO_INCREMENT,
  nombre VARCHAR(80) NOT NULL,
  genero VARCHAR(60) NOT NULL,
  PRIMARY KEY (id),
  CONSTRAINT uk_videojuego_nombre UNIQUE (nombre)
) ENGINE = InnoDB;

CREATE TABLE organizador (
  id        BIGINT       NOT NULL AUTO_INCREMENT,
  nombre    VARCHAR(100) NOT NULL,
  email     VARCHAR(120) NOT NULL,
  sitio_web VARCHAR(200) NULL,
  PRIMARY KEY (id)
) ENGINE = InnoDB;

CREATE TABLE evento (
  id                BIGINT        NOT NULL AUTO_INCREMENT,
  nombre            VARCHAR(120)  NOT NULL,
  resumen           VARCHAR(255)  NOT NULL,
  descripcion       TEXT          NOT NULL,
  videojuego_id     BIGINT        NOT NULL,
  categoria_id      BIGINT        NOT NULL,
  organizador_id    BIGINT        NOT NULL,
  modalidad         VARCHAR(12)   NOT NULL,
  fecha_inicio      DATETIME      NOT NULL,
  fecha_fin         DATETIME      NOT NULL,
  pais              VARCHAR(60)   NOT NULL,
  ciudad            VARCHAR(60)   NOT NULL,
  direccion         VARCHAR(200)  NULL,
  enlace_acceso     VARCHAR(255)  NULL,
  requisitos        TEXT          NOT NULL,
  info_inscripcion  TEXT          NOT NULL,
  precio            INT           NOT NULL DEFAULT 0,
  cupos             INT           NOT NULL,
  inscritos         INT           NOT NULL DEFAULT 0,
  imagen_portada    VARCHAR(200)  NOT NULL,
  fecha_publicacion DATETIME      NOT NULL,
  PRIMARY KEY (id),
  CONSTRAINT fk_evento_videojuego  FOREIGN KEY (videojuego_id)  REFERENCES videojuego (id),
  CONSTRAINT fk_evento_categoria   FOREIGN KEY (categoria_id)   REFERENCES categoria (id),
  CONSTRAINT fk_evento_organizador FOREIGN KEY (organizador_id) REFERENCES organizador (id),
  CONSTRAINT ck_evento_modalidad CHECK (modalidad IN ('PRESENCIAL', 'ONLINE')),
  CONSTRAINT ck_evento_fechas    CHECK (fecha_fin >= fecha_inicio),
  CONSTRAINT ck_evento_cupos     CHECK (cupos > 0 AND inscritos >= 0 AND inscritos <= cupos),
  INDEX ix_evento_fecha_inicio (fecha_inicio),
  INDEX ix_evento_publicacion (fecha_publicacion),
  INDEX ix_evento_inscritos (inscritos)
) ENGINE = InnoDB;

-- Fotos del evento: las del sitio (url a /img/...) o las que suben los usuarios (contenido binario).
CREATE TABLE evento_foto (
  id             BIGINT       NOT NULL AUTO_INCREMENT,
  evento_id      BIGINT       NOT NULL,
  url            VARCHAR(200) NULL,
  contenido      MEDIUMBLOB   NULL,
  tipo_contenido VARCHAR(20)  NULL,
  descripcion    VARCHAR(150) NOT NULL,
  orden          INT          NOT NULL DEFAULT 1,
  usuario_id     BIGINT       NULL,
  fecha_creacion DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  CONSTRAINT fk_foto_evento  FOREIGN KEY (evento_id)  REFERENCES evento (id) ON DELETE CASCADE,
  CONSTRAINT fk_foto_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id),
  CONSTRAINT ck_foto_origen  CHECK ((url IS NOT NULL AND contenido IS NULL)
                                 OR (url IS NULL AND contenido IS NOT NULL AND tipo_contenido IN ('image/jpeg', 'image/png'))),
  INDEX ix_foto_evento (evento_id, orden)
) ENGINE = InnoDB;

-- Videos de YouTube asociados a un evento. Solo se guarda el identificador del video (11 caracteres),
-- nunca la URL que escribió el usuario.
CREATE TABLE evento_video (
  id             BIGINT       NOT NULL AUTO_INCREMENT,
  evento_id      BIGINT       NOT NULL,
  usuario_id     BIGINT       NOT NULL,
  youtube_id     CHAR(11)     NOT NULL,
  titulo         VARCHAR(100) NOT NULL,
  fecha_creacion DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  CONSTRAINT fk_video_evento  FOREIGN KEY (evento_id)  REFERENCES evento (id) ON DELETE CASCADE,
  CONSTRAINT fk_video_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id),
  CONSTRAINT ck_video_youtube CHECK (REGEXP_LIKE(youtube_id, '^[A-Za-z0-9_-]{11}$', 'c')),
  INDEX ix_video_evento (evento_id)
) ENGINE = InnoDB;

CREATE TABLE comentario (
  id             BIGINT       NOT NULL AUTO_INCREMENT,
  evento_id      BIGINT       NOT NULL,
  usuario_id     BIGINT       NOT NULL,
  texto          VARCHAR(500) NOT NULL,
  fecha_creacion DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  CONSTRAINT fk_comentario_evento  FOREIGN KEY (evento_id)  REFERENCES evento (id) ON DELETE CASCADE,
  CONSTRAINT fk_comentario_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id),
  INDEX ix_comentario_evento (evento_id, fecha_creacion)
) ENGINE = InnoDB;

-- Una valoración (1 a 5 estrellas) por usuario y evento; si vuelve a valorar, se actualiza.
CREATE TABLE valoracion (
  evento_id      BIGINT   NOT NULL,
  usuario_id     BIGINT   NOT NULL,
  puntaje        TINYINT  NOT NULL,
  fecha_creacion DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (evento_id, usuario_id),
  CONSTRAINT fk_valoracion_evento  FOREIGN KEY (evento_id)  REFERENCES evento (id) ON DELETE CASCADE,
  CONSTRAINT fk_valoracion_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id),
  CONSTRAINT ck_valoracion_puntaje CHECK (puntaje BETWEEN 1 AND 5)
) ENGINE = InnoDB;

-- Eventos que los usuarios comparten en el muro de la comunidad del sitio.
CREATE TABLE compartido (
  id             BIGINT       NOT NULL AUTO_INCREMENT,
  evento_id      BIGINT       NOT NULL,
  usuario_id     BIGINT       NOT NULL,
  mensaje        VARCHAR(280) NULL,
  fecha_creacion DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  CONSTRAINT fk_compartido_evento  FOREIGN KEY (evento_id)  REFERENCES evento (id) ON DELETE CASCADE,
  CONSTRAINT fk_compartido_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id),
  INDEX ix_compartido_fecha (fecha_creacion)
) ENGINE = InnoDB;

-- Banners de avisos comerciales de la página de inicio.
CREATE TABLE banner (
  id      BIGINT       NOT NULL AUTO_INCREMENT,
  titulo  VARCHAR(100) NOT NULL,
  texto   VARCHAR(200) NOT NULL,
  imagen  VARCHAR(200) NOT NULL,
  activo  BOOLEAN      NOT NULL DEFAULT TRUE,
  orden   INT          NOT NULL DEFAULT 1,
  PRIMARY KEY (id)
) ENGINE = InnoDB;
