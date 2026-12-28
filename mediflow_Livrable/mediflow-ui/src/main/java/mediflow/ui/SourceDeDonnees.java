package mediflow.ui;

import java.util.Optional;
import javax.sql.DataSource;
import org.postgresql.ds.PGSimpleDataSource;

/**
 * Configuration de la base de données à partir des variables d'environnement :
 * MEDIFLOW_DB_PASSWORD (obligatoire pour activer PostgreSQL), MEDIFLOW_DB_URL et MEDIFLOW_DB_USER (facultatives).
 * Sans mot de passe, l'application fonctionne en mémoire.
 */
final class SourceDeDonnees {

    private SourceDeDonnees() {
    }

    static Optional<DataSource> depuisEnvironnement() {
        String motDePasse = System.getenv("MEDIFLOW_DB_PASSWORD");
        if (motDePasse == null || motDePasse.isBlank()) {
            return Optional.empty();
        }
        PGSimpleDataSource source = new PGSimpleDataSource();
        source.setUrl(System.getenv().getOrDefault("MEDIFLOW_DB_URL", "jdbc:postgresql://localhost:5432/mediflow"));
        source.setUser(System.getenv().getOrDefault("MEDIFLOW_DB_USER", "mediflow"));
        source.setPassword(motDePasse);
        return Optional.of(source);
    }
}
