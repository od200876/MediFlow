package mediflow.persistance.postgres;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.stream.Stream;
import javax.sql.DataSource;
import org.postgresql.ds.PGSimpleDataSource;

/**
 * Accès à la base de test. Les tests PostgreSQL sont ignorés si MEDIFLOW_DB_PASSWORD n'est pas défini
 * ou si la base n'est pas joignable. Par sécurité, le nom de la base DOIT se terminer par « _test » :
 * le schéma est effacé puis recréé avant chaque test.
 */
final class BaseDeTest {

    private static final String URL =
            System.getenv().getOrDefault("MEDIFLOW_TEST_DB_URL", "jdbc:postgresql://localhost:5432/mediflow_test");
    private static final String UTILISATEUR = System.getenv().getOrDefault("MEDIFLOW_DB_USER", "mediflow");
    private static final String MOT_DE_PASSE = System.getenv("MEDIFLOW_DB_PASSWORD");

    private BaseDeTest() {
    }

    static boolean disponible() {
        if (MOT_DE_PASSE == null || !URL.endsWith("_test")) {
            return false;
        }
        if (!Files.isDirectory(Path.of("..", "db", "migrations"))) {
            System.err.println("[tests PostgreSQL ignorés] dossier ../db/migrations introuvable : "
                    + "placez le dossier db à côté de mediflow-core");
            return false;
        }
        try (Connection c = source().getConnection()) {
            return c.isValid(2);
        } catch (SQLException e) {
            return false;
        }
    }

    static DataSource source() {
        PGSimpleDataSource source = new PGSimpleDataSource();
        source.setUrl(URL);
        source.setUser(UTILISATEUR);
        source.setPassword(MOT_DE_PASSE);
        return source;
    }

    /** Efface le schéma puis rejoue toutes les migrations de db/migrations. */
    static void reinitialiser() throws SQLException, IOException {
        try (Connection c = source().getConnection(); Statement s = c.createStatement()) {
            s.execute("DROP SCHEMA public CASCADE");
            s.execute("CREATE SCHEMA public");
            for (Path migration : migrations()) {
                s.execute(Files.readString(migration, StandardCharsets.UTF_8));
            }
        }
    }

    private static List<Path> migrations() throws IOException {
        try (Stream<Path> fichiers = Files.list(Path.of("..", "db", "migrations"))) {
            return fichiers.filter(f -> f.getFileName().toString().endsWith(".sql")).sorted().toList();
        }
    }
}
