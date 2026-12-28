package mediflow.persistance.postgres;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import javax.sql.DataSource;
import mediflow.audit.EntreeAudit;
import mediflow.audit.JournalAudit;
import mediflow.persistance.PersistanceException;

/** Journal d'audit sur PostgreSQL, en ajout seul (la base refuse aussi toute modification). */
public class JournalAuditPostgres implements JournalAudit {

    private final DataSource source;

    public JournalAuditPostgres(DataSource source) {
        this.source = Objects.requireNonNull(source, "source");
    }

    @Override
    public void enregistrer(EntreeAudit entree) {
        Objects.requireNonNull(entree, "entree");
        try (Connection c = source.getConnection();
                PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO journal_audit (acteur, action, objet, horodatage) VALUES (?, ?, ?, ?)")) {
            ps.setString(1, entree.acteur());
            ps.setString(2, entree.action());
            ps.setString(3, entree.objet());
            ps.setObject(4, OffsetDateTime.ofInstant(entree.horodatage(), ZoneOffset.UTC));
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistanceException("Échec de l'écriture dans le journal d'audit", e);
        }
    }

    @Override
    public List<EntreeAudit> consulter() {
        List<EntreeAudit> entrees = new ArrayList<>();
        try (Connection c = source.getConnection();
                PreparedStatement ps = c.prepareStatement(
                        "SELECT acteur, action, objet, horodatage FROM journal_audit ORDER BY id");
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                entrees.add(new EntreeAudit(rs.getString("acteur"), rs.getString("action"),
                        rs.getString("objet"), rs.getObject("horodatage", OffsetDateTime.class).toInstant()));
            }
        } catch (SQLException e) {
            throw new PersistanceException("Échec de la lecture du journal d'audit", e);
        }
        return List.copyOf(entrees);
    }
}
