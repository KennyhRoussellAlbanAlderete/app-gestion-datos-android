-- Esquema compatible con MySQL 8 y H2 (modo MySQL) para pruebas.

CREATE TABLE usuario (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    username        VARCHAR(50)  NOT NULL,
    password_hash   VARCHAR(100) NOT NULL,
    nombre_completo VARCHAR(100) NOT NULL,
    activo          BOOLEAN      NOT NULL DEFAULT TRUE,
    CONSTRAINT uq_usuario_username UNIQUE (username)
);

-- El id es un UUID generado en el dispositivo: permite crear registros sin conexión
-- y reintentar la sincronización sin duplicar datos (operación idempotente).
CREATE TABLE registro (
    id             CHAR(36)     NOT NULL PRIMARY KEY,
    usuario_id     BIGINT       NOT NULL,
    nombres        VARCHAR(80)  NOT NULL,
    apellidos      VARCHAR(80)  NOT NULL,
    documento      CHAR(8)      NOT NULL,
    telefono       VARCHAR(9)   NOT NULL,
    email          VARCHAR(120) NULL,
    distrito       VARCHAR(60)  NOT NULL,
    observaciones  VARCHAR(500) NULL,
    creado_en      BIGINT       NOT NULL,
    actualizado_en BIGINT       NOT NULL,
    recibido_en    BIGINT       NOT NULL,
    CONSTRAINT fk_registro_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id)
);

-- Consulta incremental de cambios: WHERE usuario_id = ? AND recibido_en > ?
CREATE INDEX ix_registro_usuario_recibido ON registro (usuario_id, recibido_en);
