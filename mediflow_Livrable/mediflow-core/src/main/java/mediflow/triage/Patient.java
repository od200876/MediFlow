package mediflow.triage;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import mediflow.soins.Allergie;

/** Patient pris en charge aux urgences : identité, constantes, allergies et dernier niveau CCMU. */
public class Patient {

    private final UUID id;
    private final String nom;
    private final String prenom;
    private final LocalDate dateNaissance;
    private final List<ConstantesVitales> constantes = new ArrayList<>();
    private final List<Allergie> allergies = new ArrayList<>();
    private NiveauCCMU niveau;

    public Patient(UUID id, String nom, String prenom, LocalDate dateNaissance) {
        this.id = Objects.requireNonNull(id, "id");
        this.nom = exigerTexte(nom, "Le nom");
        this.prenom = exigerTexte(prenom, "Le prénom");
        this.dateNaissance = dateNaissance;
    }

    private static String exigerTexte(String valeur, String libelle) {
        if (valeur == null || valeur.isBlank()) {
            throw new IllegalArgumentException(libelle + " est obligatoire");
        }
        return valeur.trim();
    }

    public UUID id() {
        return id;
    }

    public String nom() {
        return nom;
    }

    public String prenom() {
        return prenom;
    }

    public Optional<LocalDate> dateNaissance() {
        return Optional.ofNullable(dateNaissance);
    }

    /** Nom d'affichage du patient. */
    public String identite() {
        return prenom + " " + nom;
    }

    public void ajouterConstantes(ConstantesVitales c) {
        constantes.add(Objects.requireNonNull(c, "constantes"));
    }

    public void ajouterAllergie(Allergie a) {
        Objects.requireNonNull(a, "allergie");
        boolean dejaConnue = allergies.stream()
                .anyMatch(x -> x.substance().equalsIgnoreCase(a.substance()));
        if (dejaConnue) {
            throw new IllegalArgumentException("Allergie déjà enregistrée : " + a.substance());
        }
        allergies.add(a);
    }

    public List<ConstantesVitales> constantes() {
        return List.copyOf(constantes);
    }

    public List<Allergie> allergies() {
        return List.copyOf(allergies);
    }

    public Optional<ConstantesVitales> dernieresConstantes() {
        return constantes.isEmpty() ? Optional.empty() : Optional.of(constantes.get(constantes.size() - 1));
    }

    public Optional<NiveauCCMU> niveau() {
        return Optional.ofNullable(niveau);
    }

    public void definirNiveau(NiveauCCMU niveau) {
        this.niveau = Objects.requireNonNull(niveau, "niveau");
    }
}
