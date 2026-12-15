CREATE TABLE locais (
                        id       BIGINT       NOT NULL AUTO_INCREMENT,
                        nome     VARCHAR(255) NOT NULL,
                        endereco VARCHAR(255) NOT NULL,
                        cidade   VARCHAR(255) NOT NULL,
                        PRIMARY KEY (id)
);

CREATE TABLE clientes (
                          id    BIGINT       NOT NULL AUTO_INCREMENT,
                          nome  VARCHAR(255) NOT NULL,
                          email VARCHAR(255) NOT NULL,
                          cpf   VARCHAR(11)  NOT NULL,
                          PRIMARY KEY (id),
                          CONSTRAINT uk_clientes_email UNIQUE (email),
                          CONSTRAINT uk_clientes_cpf UNIQUE (cpf)
);

CREATE TABLE eventos (
                         id        BIGINT       NOT NULL AUTO_INCREMENT,
                         nome      VARCHAR(255) NOT NULL,
                         descricao VARCHAR(255) NOT NULL,
                         data_hora DATETIME(6)      NOT NULL,
                         local_id  BIGINT       NOT NULL,
                         PRIMARY KEY (id),
                         CONSTRAINT fk_eventos_local FOREIGN KEY (local_id) REFERENCES locais (id)
);

CREATE TABLE setores (
                         id        BIGINT       NOT NULL AUTO_INCREMENT,
                         nome      VARCHAR(255) NOT NULL,
                         preco     DECIMAL(10,2)      NOT NULL,
                         evento_id BIGINT       NOT NULL,
                         PRIMARY KEY (id),
                         CONSTRAINT fk_setores_local FOREIGN KEY (evento_id) REFERENCES eventos (id)
);

CREATE TABLE assentos (
                          id       BIGINT       NOT NULL AUTO_INCREMENT,
                          fila     VARCHAR(255) NOT NULL,
                          numero   INT          NOT NULL,
                          status   ENUM ('DISPONIVEL', 'RESERVADO', 'VENDIDO') NOT NULL,
                          versao   BIGINT,
                          setor_id BIGINT       NOT NULL,
                          PRIMARY KEY (id),
                          CONSTRAINT assentos_setor_fila_numero UNIQUE (setor_id, fila, numero),
                          CONSTRAINT fk_assentos_setor FOREIGN KEY (setor_id) REFERENCES setores (id)
);

CREATE TABLE reservas (
                          id          BIGINT         NOT NULL AUTO_INCREMENT,
                          status      ENUM ('CANCELADA', 'CONFIRMADA', 'EXPIRADA', 'PENDENTE') NOT NULL,
                          valor_total DECIMAL(10, 2) NOT NULL,
                          criada_em   DATETIME(6)    NOT NULL,
                          expira_em   DATETIME(6)    NOT NULL,
                          cliente_id  BIGINT         NOT NULL,
                          evento_id   BIGINT         NOT NULL,
                          PRIMARY KEY (id),
                          CONSTRAINT fk_reservas_cliente FOREIGN KEY (cliente_id) REFERENCES clientes (id),
                          CONSTRAINT fk_reservas_evento FOREIGN KEY (evento_id) REFERENCES eventos (id)
);

CREATE TABLE reserva_assentos (
                                  reserva_id BIGINT NOT NULL,
                                  assento_id BIGINT NOT NULL,
                                  CONSTRAINT fk_reserva_assentos_reserva FOREIGN KEY (reserva_id) REFERENCES reservas (id),
                                  CONSTRAINT fk_reserva_assentos_assento FOREIGN KEY (assento_id) REFERENCES assentos (id)
);

CREATE TABLE ingressos (
                           id         BIGINT         NOT NULL AUTO_INCREMENT,
                           codigo     VARCHAR(255)   NOT NULL,
                           preco_pago DECIMAL(10, 2) NOT NULL,
                           status     ENUM ('CANCELADO', 'UTILIZADO', 'VALIDO') NOT NULL,
                           emitido_em DATETIME(6)    NOT NULL,
                           reserva_id BIGINT         NOT NULL,
                           assento_id BIGINT         NOT NULL,
                           PRIMARY KEY (id),
                           CONSTRAINT uk_ingressos_codigo UNIQUE (codigo),
                           CONSTRAINT fk_ingressos_reserva FOREIGN KEY (reserva_id) REFERENCES reservas (id),
                           CONSTRAINT fk_ingressos_assento FOREIGN KEY (assento_id) REFERENCES assentos (id)
);