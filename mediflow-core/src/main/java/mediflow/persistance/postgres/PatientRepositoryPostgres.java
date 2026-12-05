package mediflow.persistance.postgres;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import javax.sql.DataSource;

import mediflow.persistance.PatientRepository;
import mediflow.persistance.PersistanceException;
import mediflow.soins.Allergie;
import mediflow.soins.GraviteAllergie;
import mediflow.triage.ConstantesVitales;
import mediflow.triage.NiveauCCMU;
import mediflow.triage.Patient;
import mediflow.triage.PatientTemporaire;

/**
 * Dépôt de patients sur PostgreSQL. Une sauvegarde est une transaction unique : le patient,
 * ses constantes et ses allergies sont enregistrés ensemble, ou pas du tout.
 */
public class PatientRepositoryPostgres implements PatientRepository {

    private static final String COLONNES_PATIENT =
            "SELECT id, type_dossier, nom, prenom, date_naissance, identifiant_temporaire, niveau_ccmu FROM patient ";

    private final DataSource source;

    public PatientRepositoryPostgres(DataSource source) {
        this.source = Objects.requireNonNull(source, "source");
    }

    @Override
    public void sauvegarder(Patient patient) {
        Objects.requireNonNull(patient, "patient");
        try (Connection c = source.getConnection()) {
            c.setAutoCommit(false);
            try {
                enregistrerPatient(c, patient);
                remplacerConstantes(c, patient);
                remplacerAllergies(c, patient);
                c.commit();
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new PersistanceException("Échec de la sauvegarde du patient " + patient.id(), e);
        }
    }

    @Override
    public Optional<Patient> trouverParId(UUID id) {
        Objects.requireNonNull(id, "id");
        try (Connection c = source.getConnection()) {
            return charger(c, "WHERE id = ? ", id).stream().findFirst();
        } catch (SQLException e) {
            throw new PersistanceException("Échec de la lecture du patient " + id, e);
        }
    }

    @Override
    public List<Patient> lister() {
        try (Connection c = source.getConnection()) {
            return charger(c, "");
        } catch (SQLException e) {
            throw new PersistanceException("Échec de la lecture des patients", e);
        }
    }

    // ---------- écriture

    private void enregistrerPatient(Connection c, Patient p) throws SQLException {
        String sql = "INSERT INTO patient (id, type_dossier, nom, prenom, date_naissance, "
                + "identifiant_temporaire, niveau_ccmu) VALUES (?, ?, ?, ?, ?, ?, ?) "
                + "ON CONFLICT (id) DO UPDATE SET type_dossier = EXCLUDED.type_dossier, "
                + "nom = EXCLUDED.nom, prenom = EXCLUDED.prenom, date_naissance = EXCLUDED.date_naissance, "
                + "identifiant_temporaire = EXCLUDED.identifiant_temporaire, niveau_ccmu = EXCLUDED.niveau_ccmu";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            boolean temporaire = p instanceof PatientTemporaire;
            ps.setObject(1, p.id());
            ps.setString(2, temporaire ? "TEMPORAIRE" : "IDENTIFIE");
            ps.setString(3, p.nom());
            ps.setString(4, p.prenom());
            ps.setObject(5, p.dateNaissance().orElse(null), Types.DATE);
            ps.setString(6, temporaire ? ((PatientTemporaire) p).identifiantTemporaire() : null);
            ps.setObject(7, p.niveau().map(NiveauCCMU::valeur).orElse(null), Types.SMALLINT);
            ps.executeUpdate();
        }
    }

    private void remplacerConstantes(Connection c, Patient p) throws SQLException {
        supprimer(c, "constantes_vitales", p.id());
        String sql = "INSERT INTO constantes_vitales (patient_id, frequence_cardiaque, tension_systolique, "
                + "saturation_o2, temperature, horodatage) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (ConstantesVitales cv : p.constantes()) {
                ps.setObject(1, p.id());
                ps.setInt(2, cv.frequenceCardiaque());
                ps.setInt(3, cv.tensionSystolique());
                ps.setInt(4, cv.saturationO2());
                ps.setDouble(5, cv.temperature());
                ps.setObject(6, OffsetDateTime.ofInstant(cv.horodatage(), ZoneOffset.UTC));
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private void remplacerAllergies(Connection c, Patient p) throws SQLException {
        supprimer(c, "allergie", p.id());
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO allergie (patient_id, substance, gravite) VALUES (?, ?, ?)")) {
            for (Allergie a : p.allergies()) {
                ps.setObject(1, p.id());
                ps.setString(2, a.substance());
                ps.setString(3, a.gravite().name());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private static void supprimer(Connection c, String table, UUID patientId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM " + table + " WHERE patient_id = ?")) {
            ps.setObject(1, patientId);
            ps.executeUpdate();
        }
    }

    // ---------- lecture : trois requêtes au total, quel que soit le nombre de patients

    private List<Patient> charger(Connection c, String filtre, Object... parametres) throws SQLException {
        Map<UUID, Patient> patients = new LinkedHashMap<>();
        try (PreparedStatement ps = c.prepareStatement(COLONNES_PATIENT + filtre + "ORDER BY cree_le, id")) {
            lier(ps, parametres);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    UUID id = rs.getObject("id", UUID.class);
                    Patient p = "TEMPORAIRE".equals(rs.getString("type_dossier"))
                            ? new PatientTemporaire(id, rs.getString("identifiant_temporaire"))
                            : new Patient(id, rs.getString("nom"), rs.getString("prenom"),
                                    rs.getObject("date_naissance", LocalDate.class));
                    int niveau = rs.getInt("niveau_ccmu");
                    if (!rs.wasNull()) {
                        p.definirNiveau(NiveauCCMU.depuisValeur(niveau));
                    }
                    patients.put(id, p);
                }
            }
        }
        if (patients.isEmpty()) {
            return List.of();
        }

        String sousRequete = "WHERE patient_id IN (SELECT id FROM patient " + filtre + ") ";
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT patient_id, frequence_cardiaque, tension_systolique, saturation_o2, temperature, horodatage "
                        + "FROM constantes_vitales " + sousRequete + "ORDER BY horodatage, id")) {
            lier(ps, parametres);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    patients.get(rs.getObject("patient_id", UUID.class)).ajouterConstantes(new ConstantesVitales(
                            rs.getInt("frequence_cardiaque"), rs.getInt("tension_systolique"),
                            rs.getInt("saturation_o2"), rs.getDouble("temperature"),
                            rs.getObject("horodatage", OffsetDateTime.class).toInstant()));
                }
            }
        }
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT patient_id, substance, gravite FROM allergie " + sousRequete + "ORDER BY id")) {
            lier(ps, parametres);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    patients.get(rs.getObject("patient_id", UUID.class)).ajouterAllergie(new Allergie(
                            rs.getString("substance"), GraviteAllergie.valueOf(rs.getString("gravite"))));
                }
            }
        }
        return List.copyOf(patients.values());
    }

    private static void lier(PreparedStatement ps, Object[] parametres) throws SQLException {
        for (int i = 0; i < parametres.length; i++) {
            ps.setObject(i + 1, parametres[i]);
        }
    }
}