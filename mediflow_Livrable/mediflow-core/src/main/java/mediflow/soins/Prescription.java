package mediflow.soins;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Prescription médicamenteuse. Une fois validée ou refusée, elle ne change plus (RG2) :
 * toute correction passe par une nouvelle prescription.
 */
public class Prescription {

    private final UUID id;
    private final UUID patientId;
    private final String medecin;
    private final List<LignePrescription> lignes;
    private final String justification;
    private final Instant creeeLe;
    private StatutPrescription statut = StatutPrescription.EN_ATTENTE_VALIDATION;
    private String traiteePar;
    private String motifRefus;

    public Prescription(UUID id, UUID patientId, String medecin, List<LignePrescription> lignes,
                        String justification, Instant creeeLe) {
        this.id = Objects.requireNonNull(id, "id");
        this.patientId = Objects.requireNonNull(patientId, "patientId");
        if (medecin == null || medecin.isBlank()) {
            throw new IllegalArgumentException("Le médecin prescripteur est obligatoire");
        }
        this.medecin = medecin;
        if (lignes == null || lignes.isEmpty()) {
            throw new IllegalArgumentException("Une prescription contient au moins une ligne");
        }
        this.lignes = List.copyOf(lignes);
        this.justification = (justification == null || justification.isBlank()) ? null : justification.trim();
        this.creeeLe = Objects.requireNonNull(creeeLe, "creeeLe");
    }

    public UUID id() {
        return id;
    }

    public UUID patientId() {
        return patientId;
    }

    public String medecin() {
        return medecin;
    }

    public List<LignePrescription> lignes() {
        return lignes;
    }

    public Optional<String> justification() {
        return Optional.ofNullable(justification);
    }

    public Instant creeeLe() {
        return creeeLe;
    }

    public StatutPrescription statut() {
        return statut;
    }

    public Optional<String> traiteePar() {
        return Optional.ofNullable(traiteePar);
    }

    public Optional<String> motifRefus() {
        return Optional.ofNullable(motifRefus);
    }

    public void valider(String pharmacien) {
        exigerEnAttente();
        this.traiteePar = Objects.requireNonNull(pharmacien, "pharmacien");
        this.statut = StatutPrescription.VALIDEE;
    }

    public void refuser(String pharmacien, String motif) {
        exigerEnAttente();
        if (motif == null || motif.isBlank()) {
            throw new IllegalArgumentException("Le motif du refus est obligatoire");
        }
        this.traiteePar = Objects.requireNonNull(pharmacien, "pharmacien");
        this.motifRefus = motif.trim();
        this.statut = StatutPrescription.REFUSEE;
    }

    private void exigerEnAttente() {
        if (statut != StatutPrescription.EN_ATTENTE_VALIDATION) {
            throw new IllegalStateException("Prescription déjà traitée : " + statut.libelle());
        }
    }
}
