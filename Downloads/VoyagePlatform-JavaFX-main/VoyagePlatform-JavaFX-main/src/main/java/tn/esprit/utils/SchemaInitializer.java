package tn.esprit.utils;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.Statement;

/**
 * Reads schema.sql from the classpath and executes every statement.
 * Call SchemaInitializer.init() once at application startup (in MainApp.init()).
 *
 * Safe to call on every run — every CREATE uses IF NOT EXISTS.
 */
public class SchemaInitializer {

    private SchemaInitializer() {}   // utility class

    public static void init() {
        System.out.println("[Schema] Initializing database schema...");

        try (InputStream is = SchemaInitializer.class
                .getClassLoader()
                .getResourceAsStream("schema.sql")) {

            if (is == null) {
                throw new RuntimeException(
                        "[Schema] schema.sql not found in resources! " +
                                "Make sure it is placed in src/main/resources/schema.sql"
                );
            }

            String fullSql = new String(is.readAllBytes(), StandardCharsets.UTF_8);
            Connection conn = DatabaseConnection.getInstance().getConnection();

            // Split on semicolons, skip blank lines and pure comments
            String[] statements = fullSql.split(";");

            int executed = 0;
            for (String raw : statements) {
                String sql = raw.trim();

                // Skip empty chunks and comment-only chunks
                if (sql.isEmpty()) continue;
                String sqlNormalized = sql.replaceAll("(?m)^--.*$", "").trim();
                if (sqlNormalized.isEmpty()) continue;

                try (Statement stmt = conn.createStatement()) {
                    stmt.execute(sql);
                    executed++;
                } catch (Exception e) {
                    // Log but don't crash — H2 may complain about
                    // duplicate inserts even with WHERE NOT EXISTS on some builds
                    System.err.println("[Schema] Warning on statement: "
                            + sql.substring(0, Math.min(80, sql.length()))
                            + "...\n  → " + e.getMessage());
                }
            }

            System.out.println("[Schema] Done — " + executed + " statement(s) processed.");

        } catch (RuntimeException re) {
            throw re;
        } catch (Exception e) {
            throw new RuntimeException("[Schema] Failed to initialize schema: " + e.getMessage(), e);
        }
    }
}