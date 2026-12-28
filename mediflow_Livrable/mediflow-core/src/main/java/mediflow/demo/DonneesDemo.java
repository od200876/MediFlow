package mediflow.demo;

import java.util.List;
import java.util.Map;
import mediflow.blocs.Anesthesiste;
import mediflow.blocs.Chirurgien;
import mediflow.blocs.Salle;
import mediflow.logistique.Lit;
import mediflow.logistique.TypeLit;
import mediflow.persistance.LitRepository;
import mediflow.persistance.memoire.RessourcesBlocMemoire;
import mediflow.soins.CatalogueMedicaments;
import mediflow.soins.Medicament;
import mediflow.soins.StockPharmacie;
import mediflow.soins.VerificateurAllergies;
import mediflow.soins.VerificateurComposite;
import mediflow.soins.VerificateurContreIndications;
import mediflow.soins.VerificateurInteractions;

/** Données de référence : bloc opératoire, lits, catalogue et stock de la pharmacie, règles de contrôle. */
public final class DonneesDemo {

    private DonneesDemo() {
    }

    public static RessourcesBlocMemoire ressourcesBloc() {
        return new RessourcesBlocMemoire(
                List.of(new Salle("S1", "Bloc A"), new Salle("S2", "Bloc B")),
                List.of(new Chirurgien("C1", "Dr Haddad", "Chirurgie viscérale"),
                        new Chirurgien("C2", "Dr Benali", "Orthopédie")),
                List.of(new Anesthesiste("A1", "Dr Kaci"), new Anesthesiste("A2", "Dr Amrani")));
    }

    public static void peuplerLits(LitRepository depot) {
        depot.sauvegarder(new Lit("R1", "Réa 1", TypeLit.REANIMATION));
        depot.sauvegarder(new Lit("R2", "Réa 2", TypeLit.REANIMATION));
        depot.sauvegarder(new Lit("C1", "Chirurgie 1", TypeLit.CHIRURGIE));
        depot.sauvegarder(new Lit("C2", "Chirurgie 2", TypeLit.CHIRURGIE));
        depot.sauvegarder(new Lit("C3", "Chirurgie 3", TypeLit.CHIRURGIE));
        depot.sauvegarder(new Lit("M1", "Médecine 1", TypeLit.MEDECINE_INTERNE));
        depot.sauvegarder(new Lit("M2", "Médecine 2", TypeLit.MEDECINE_INTERNE));
        depot.sauvegarder(new Lit("M3", "Médecine 3", TypeLit.MEDECINE_INTERNE));
    }

    public static CatalogueMedicaments catalogue() {
        return new CatalogueMedicaments(List.of(
                new Medicament("PARA", "Paracétamol 500 mg", List.of("paracétamol")),
                new Medicament("IBU", "Ibuprofène 400 mg", List.of("ibuprofène", "anti-inflammatoire non stéroïdien")),
                new Medicament("ASPI", "Aspirine 500 mg",
                        List.of("acide acétylsalicylique", "anti-inflammatoire non stéroïdien")),
                new Medicament("AMOX", "Amoxicilline 1 g", List.of("amoxicilline", "pénicilline")),
                new Medicament("CEFT", "Ceftriaxone 1 g", List.of("ceftriaxone", "céphalosporine")),
                new Medicament("MORP", "Morphine 10 mg", List.of("morphine", "opioïde")),
                new Medicament("ADRE", "Adrénaline 1 mg", List.of("adrénaline")),
                new Medicament("WARF", "Warfarine 5 mg", List.of("warfarine"))));
    }

    public static StockPharmacie stock() {
        return new StockPharmacie(Map.of("PARA", 100, "IBU", 60, "ASPI", 40, "AMOX", 30, "CEFT", 20,
                "MORP", 10, "ADRE", 5, "WARF", 2));
    }

    public static VerificateurContreIndications verificateur() {
        return new VerificateurComposite(List.of(
                new VerificateurAllergies(),
                new VerificateurInteractions(List.of(
                        List.of("warfarine", "acide acétylsalicylique"),
                        List.of("warfarine", "ibuprofène"),
                        List.of("acide acétylsalicylique", "ibuprofène")))));
    }
}
