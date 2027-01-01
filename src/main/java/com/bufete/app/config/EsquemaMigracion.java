package com.bufete.app.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Ajustes de esquema que Hibernate ("ddl-auto=update") NO hace solo.
 *
 * Hibernate crea tablas y columnas nuevas, pero no cambia el tamano de una columna que ya existe.
 * La columna de cedula era de 10 caracteres; ahora admite RUC (13). Es idempotente: si ya mide 13 o mas
 * (por ejemplo en una base nueva), no hace nada.
 */
@Component
@Order(0)
public class EsquemaMigracion implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(EsquemaMigracion.class);

    private final JdbcTemplate jdbc;

    public EsquemaMigracion(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(String... args) {
        try {
            List<Integer> largos = jdbc.query(
                    "SELECT CHARACTER_MAXIMUM_LENGTH FROM INFORMATION_SCHEMA.COLUMNS "
                            + "WHERE LOWER(TABLE_NAME) = 'clientes' AND LOWER(COLUMN_NAME) = 'cedula' "
                            + "AND LOWER(TABLE_SCHEMA) NOT IN ('information_schema', 'pg_catalog')",
                    (rs, i) -> rs.getInt(1));

            if (!largos.isEmpty() && largos.get(0) > 0 && largos.get(0) < 13) {
                jdbc.execute("ALTER TABLE clientes ALTER COLUMN cedula SET DATA TYPE VARCHAR(13)");
                log.info("Columna clientes.cedula ampliada de {} a 13 caracteres (cédula o RUC).", largos.get(0));
            }
        } catch (Exception e) {
            log.error("No se pudo ampliar clientes.cedula a 13 caracteres. Los RUC no se podrán guardar "
                    + "hasta ejecutar: ALTER TABLE clientes ALTER COLUMN cedula TYPE VARCHAR(13);  Detalle: {}",
                    e.getMessage());
        }
    }
}
