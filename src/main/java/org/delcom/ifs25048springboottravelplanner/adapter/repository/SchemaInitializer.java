package org.delcom.ifs25048springboottravelplanner.adapter.repository;

import org.delcom.ifs25048springboottravelplanner.domain.exception.DomainException;
import javax.sql.DataSource;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.Objects;

/** Run before seeding the root administrator. The schema is idempotent. */
public final class SchemaInitializer {
    private final DataSource dataSource;
    public SchemaInitializer(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource);
    }
    public void initialize() throws DomainException {
        initialize(SchemaInitializer.class.getResourceAsStream("/schema.sql"));
    }

    // Separate resource loading from schema execution; permits testing missing/unreadable resources.
    void initialize(InputStream schema) throws DomainException {
        try (var input = schema) {
            if (input == null) throw new DomainException("Database schema resource not found.");
            String sql = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            try (var connection = dataSource.getConnection(); var statement = connection.createStatement()) {
                // This file contains only simple DDL, no procedures or quoted semicolons.
                for (String command : sql.split(";")) {
                    if (!command.isBlank()) statement.execute(command);
                }
            }
        } catch (IOException | SQLException e) {
            throw new DomainException("Unable to initialize database schema.", e);
        }
    }
}
