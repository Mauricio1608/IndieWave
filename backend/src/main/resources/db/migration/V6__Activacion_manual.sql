ALTER TABLE estado_radio
    ADD COLUMN bloque_activo_id BIGINT REFERENCES bloque_radio(id) ON DELETE SET NULL;

ALTER TABLE estado_radio
    ADD COLUMN bloque_inicio_ms BIGINT NOT NULL DEFAULT 0;

ALTER TABLE estado_radio
    ADD COLUMN bloque_fin_ms BIGINT NOT NULL DEFAULT 0;