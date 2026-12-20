CREATE TABLE oyente (
                        correo VARCHAR(100) PRIMARY KEY,
                        clave VARCHAR(100) NOT NULL
);

CREATE TABLE biblioteca (
                            correo VARCHAR(100) NOT NULL REFERENCES oyente(correo) ON DELETE CASCADE,
                            cancion_id BIGINT NOT NULL REFERENCES cancion(id) ON DELETE CASCADE,
                            guardada_en TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
                            PRIMARY KEY (correo, cancion_id)
);