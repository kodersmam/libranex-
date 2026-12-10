package com.example.jwt.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DatabaseSchemaUpdater implements ApplicationRunner {

    private final JdbcTemplate jdbcTemplate;

    @Override
    public void run(ApplicationArguments args) {
        ensureRoleColumn();
        ensureRoleConstraint();
    }

    private void ensureRoleColumn() {
        Boolean roleColumnExists = jdbcTemplate.queryForObject(
                """
                SELECT EXISTS (
                    SELECT 1
                    FROM information_schema.columns
                    WHERE table_schema = 'public'
                      AND table_name = 'users'
                      AND column_name = 'role'
                )
                """,
                Boolean.class
        );

        if (!Boolean.TRUE.equals(roleColumnExists)) {
            log.info("Dodawanie kolumny users.role...");
            jdbcTemplate.execute("ALTER TABLE users ADD COLUMN role VARCHAR(255)");
        }

        int updated = jdbcTemplate.update("UPDATE users SET role = 'USER' WHERE role IS NULL");
        if (updated > 0) {
            log.info("Ustawiono role=USER dla {} istniejących kont.", updated);
        }

        jdbcTemplate.execute("ALTER TABLE users ALTER COLUMN role SET DEFAULT 'USER'");

        Boolean roleIsNullable = jdbcTemplate.queryForObject(
                """
                SELECT is_nullable = 'YES'
                FROM information_schema.columns
                WHERE table_schema = 'public'
                  AND table_name = 'users'
                  AND column_name = 'role'
                """,
                Boolean.class
        );

        if (Boolean.TRUE.equals(roleIsNullable)) {
            jdbcTemplate.execute("ALTER TABLE users ALTER COLUMN role SET NOT NULL");
            log.info("Kolumna users.role jest już wymagana (NOT NULL).");
        }
    }

    private void ensureRoleConstraint() {
        var constraints = jdbcTemplate.queryForList(
                """
                SELECT conname
                FROM pg_constraint
                WHERE conrelid = 'users'::regclass
                  AND contype = 'c'
                  AND pg_get_constraintdef(oid) LIKE '%role%'
                """,
                String.class
        );

        for (String constraintName : constraints) {
            jdbcTemplate.execute("ALTER TABLE users DROP CONSTRAINT IF EXISTS " + constraintName);
        }

        jdbcTemplate.execute(
                """
                ALTER TABLE users
                ADD CONSTRAINT users_role_check
                CHECK (role IN ('USER', 'ADMIN', 'SUPER_USER'))
                """
        );
    }
}
