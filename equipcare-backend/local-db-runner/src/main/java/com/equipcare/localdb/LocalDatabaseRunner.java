package com.equipcare.localdb;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;
import java.util.concurrent.CountDownLatch;

/**
 * DEVELOPER TOOL: starts a real PostgreSQL 16 on this computer without installing it.
 *
 * What it does:
 *   1. Starts PostgreSQL on localhost:5432 (user "postgres").
 *   2. Creates the database "equipcare" and the 6 schemas (same as db/setup/*.sql).
 *      This is safe to repeat: existing things are not touched.
 *   3. Keeps running until you press Ctrl + C. Then PostgreSQL is stopped.
 *
 * The data is kept in local-db-runner/target/postgres-data, so it survives a restart
 * of this tool, but "mvn clean" deletes it.
 *
 * Start it from the equipcare-backend folder:   mvn -pl local-db-runner exec:java
 */
public class LocalDatabaseRunner {

    private static final Logger LOGGER = LoggerFactory.getLogger(LocalDatabaseRunner.class);

    private static final String SETTINGS_FILE = "/local-db.properties";
    private static final String MODULE_FOLDER_PROPERTY = "localdb.module-folder";
    private static final String DEFAULT_DATABASE = "postgres";

    public static void main(String[] args) throws Exception {
        Properties settings = loadSettings();
        int port = Integer.parseInt(settings.getProperty("db.port"));
        String username = settings.getProperty("db.username");
        String databaseName = settings.getProperty("db.database-name");
        String[] schemaNames = settings.getProperty("db.schemas").split(",");
        Path dataFolder = findDataFolder(settings.getProperty("db.data-folder"));

        LOGGER.info("Starting PostgreSQL on port {} (data folder: {}) ...", port, dataFolder);
        EmbeddedPostgres postgres = EmbeddedPostgres.builder()
                .setPort(port)
                .setDataDirectory(dataFolder)
                .setCleanDataDirectory(false)
                .start();

        createDatabaseIfMissing(postgres, username, databaseName);
        createSchemasIfMissing(postgres, username, databaseName, schemaNames);

        printReadyMessage(port, username, databaseName);
        waitUntilCtrlC(postgres);
    }

    /** Reads local-db.properties from src/main/resources. */
    private static Properties loadSettings() throws IOException {
        Properties settings = new Properties();
        try (InputStream input = LocalDatabaseRunner.class.getResourceAsStream(SETTINGS_FILE)) {
            settings.load(input);
        }
        return settings;
    }

    /** The data folder lives inside this module (Maven passes the module folder as a system property). */
    private static Path findDataFolder(String relativeDataFolder) {
        String moduleFolder = System.getProperty(MODULE_FOLDER_PROPERTY, ".");
        return Path.of(moduleFolder, relativeDataFolder).toAbsolutePath();
    }

    /** Same as db/setup/01-create-database.sql, but only if the database does not exist yet. */
    private static void createDatabaseIfMissing(EmbeddedPostgres postgres, String username, String databaseName)
            throws SQLException {
        try (Connection connection = postgres.getDatabase(username, DEFAULT_DATABASE).getConnection()) {

            String existsQuery = "SELECT 1 FROM pg_database WHERE datname = ?";
            try (PreparedStatement existsStatement = connection.prepareStatement(existsQuery)) {
                existsStatement.setString(1, databaseName);
                try (ResultSet result = existsStatement.executeQuery()) {
                    if (result.next()) {
                        LOGGER.info("Database '{}' already exists.", databaseName);
                        return;
                    }
                }
            }

            // CREATE DATABASE cannot use a "?" parameter, so the name (from our own settings file) is added as text.
            try (Statement createStatement = connection.createStatement()) {
                createStatement.execute("CREATE DATABASE " + databaseName);
            }
            LOGGER.info("Database '{}' created.", databaseName);
        }
    }

    /** Same as db/setup/02-create-schemas.sql ("IF NOT EXISTS" makes it safe to repeat). */
    private static void createSchemasIfMissing(EmbeddedPostgres postgres, String username,
                                               String databaseName, String[] schemaNames) throws SQLException {
        try (Connection connection = postgres.getDatabase(username, databaseName).getConnection();
             Statement statement = connection.createStatement()) {
            for (String schemaName : schemaNames) {
                statement.execute("CREATE SCHEMA IF NOT EXISTS " + schemaName.trim());
            }
        }
        LOGGER.info("Schemas ready: {}", String.join(", ", schemaNames));
    }

    private static void printReadyMessage(int port, String username, String databaseName) {
        System.out.println();
        System.out.println("==============================================================");
        System.out.println(" Local PostgreSQL 16 is RUNNING (developer tool, test data only)");
        System.out.println("   JDBC URL : jdbc:postgresql://localhost:" + port + "/" + databaseName);
        System.out.println("   User     : " + username + "   (any password is accepted)");
        System.out.println(" You can now start auth-service, org-service and api-gateway.");
        System.out.println(" Press Ctrl + C to stop the database.");
        System.out.println("==============================================================");
        System.out.println();
    }

    /** Blocks the main thread forever. Ctrl + C runs the shutdown hook, which stops PostgreSQL. */
    private static void waitUntilCtrlC(EmbeddedPostgres postgres) throws InterruptedException {
        CountDownLatch stopSignal = new CountDownLatch(1);
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            LOGGER.info("Stopping PostgreSQL ...");
            try {
                postgres.close();
            } catch (IOException exception) {
                LOGGER.error("Could not stop PostgreSQL cleanly", exception);
            }
            stopSignal.countDown();
        }));
        stopSignal.await();
    }
}
