package me.itsmcb.drusk.core.database;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import me.itsmcb.drusk.Drusk;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.logging.Level;

/**
 * Manages Drusk's embedded SQLite connection pool (WAL mode) and schema initialization.
 */
public class DruskDatabaseService {

    private final Drusk plugin;
    private final File dbFile;
    private HikariDataSource dataSource;

    public DruskDatabaseService(@NotNull Drusk plugin) {
        this.plugin = plugin;
        File dataFolder = plugin.getDataFolder();
        if (!dataFolder.exists()) {
            dataFolder.mkdirs();
        }
        this.dbFile = new File(dataFolder, "drusk.db");

        initializeDataSource();
        applySchema();
    }

    private synchronized void initializeDataSource() {
        HikariConfig config = new HikariConfig();
        config.setPoolName("Drusk-SQLite-Pool");
        config.setDriverClassName("org.sqlite.JDBC");
        config.setJdbcUrl("jdbc:sqlite:" + dbFile.getAbsolutePath() + "?busy_timeout=10000");

        config.setMaximumPoolSize(4);
        config.setMinimumIdle(1);
        config.setConnectionTimeout(10000);
        config.setIdleTimeout(60000);

        // Configure PRAGMAs directly as DataSource properties so the driver enforces them
        config.addDataSourceProperty("busy_timeout", "10000");
        config.addDataSourceProperty("journal_mode", "WAL");
        config.addDataSourceProperty("synchronous", "NORMAL");
        config.addDataSourceProperty("foreign_keys", "ON");

        config.setConnectionInitSql("PRAGMA busy_timeout = 10000;");

        this.dataSource = new HikariDataSource(config);
    }

    private void applySchema() {
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {

            stmt.execute("PRAGMA journal_mode = WAL;");
            stmt.execute("PRAGMA synchronous = NORMAL;");
            stmt.execute("PRAGMA busy_timeout = 10000;");
            stmt.execute("PRAGMA foreign_keys = ON;");

            stmt.execute("""
                CREATE TABLE IF NOT EXISTS drusk_characters (
                    id              TEXT PRIMARY KEY,
                    creator_uuid    TEXT NOT NULL,
                    creator_name    TEXT,
                    name            TEXT NOT NULL,
                    plain_name      TEXT NOT NULL,
                    description     TEXT,
                    skin_value      TEXT,
                    skin_signature  TEXT,
                    visibility      TEXT NOT NULL DEFAULT 'PRIVATE',
                    created_at      INTEGER NOT NULL,
                    updated_at      INTEGER NOT NULL
                );
            """);

            stmt.execute("CREATE INDEX IF NOT EXISTS idx_characters_creator ON drusk_characters(creator_uuid);");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_characters_visibility_created ON drusk_characters(visibility, created_at DESC);");

            stmt.execute("""
                CREATE TABLE IF NOT EXISTS drusk_player_profiles (
                    player_uuid           TEXT PRIMARY KEY,
                    nickname              TEXT,
                    active_skin_value     TEXT,
                    active_skin_signature TEXT,
                    active_character_id   TEXT,
                    updated_at            INTEGER NOT NULL
                );
            """);

            stmt.execute("""
                CREATE TABLE IF NOT EXISTS drusk_fireworks (
                    id            TEXT PRIMARY KEY,
                    creator_uuid  TEXT NOT NULL,
                    creator_name  TEXT,
                    name          TEXT,
                    is_private    INTEGER NOT NULL DEFAULT 1,
                    item_base64   TEXT NOT NULL,
                    created_at    INTEGER NOT NULL,
                    updated_at    INTEGER NOT NULL
                );
            """);

            stmt.execute("CREATE INDEX IF NOT EXISTS idx_fireworks_creator ON drusk_fireworks(creator_uuid);");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_fireworks_public_created ON drusk_fireworks(is_private, created_at DESC);");
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to apply Drusk database schema", e);
        }
    }

    public boolean isActive() {
        return dataSource != null && !dataSource.isClosed();
    }

    public @NotNull Connection getConnection() throws SQLException {
        if (!isActive()) {
            throw new SQLException("Drusk database connection pool is not active.");
        }
        return dataSource.getConnection();
    }

    public synchronized void shutdown() {
        if (dataSource != null && !dataSource.isClosed()) {
            try {
                try (Connection conn = dataSource.getConnection();
                     Statement stmt = conn.createStatement()) {
                    stmt.execute("PRAGMA wal_checkpoint(TRUNCATE);");
                } catch (Exception ignored) {}

                dataSource.close();
            } catch (Exception e) {
                plugin.getLogger().log(Level.SEVERE, "Error shutting down Drusk database", e);
            }
        }
    }
}