package mediflow.soins;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

/** Données communes aux tests des soins. */
final class SoinsFixtures {

    static final Instant T0 = Instant.parse("2026-12-04T10:00:00Z");
    static final Clock HORLOGE = Clock.fixed(T0, ZoneOffset.UTC);

    static final Medicament PARACETAMOL = new Medicament("PARA", "Paracétamol 500 mg", List.of("paracétamol"));
    static final Medicament AMOXICILLINE = new Medicament("AMOX", "Amoxicilline 1 g", List.of("amoxicilline", "pénicilline"));
    static final Medicament WARFARINE = new Medicament("WARF", "Warfarine 5 mg", List.of("warfarine"));
    static final Medicament ASPIRINE = new Medicament("ASPI", "Aspirine 500 mg", List.of("acide acétylsalicylique", "aspirine"));

    private SoinsFixtures() {
    }

    static LignePrescription ligne(Medicament m, int quantite) {
        return new LignePrescription(m, quantite, "1 comprimé 3 fois par jour", "orale", 5);
    }

    static CatalogueMedicaments catalogue() {
        return new CatalogueMedicaments(List.of(PARACETAMOL, AMOXICILLINE, WARFARINE, ASPIRINE));
    }

    static StockPharmacie stock() {
        return new StockPharmacie(Map.of("PARA", 20, "AMOX", 10, "WARF", 1, "ASPI", 5));
    }

    static VerificateurContreIndications verificateur() {
        return new VerificateurComposite(List.of(new VerificateurAllergies(),
                new VerificateurInteractions(List.of(List.of("warfarine", "aspirine")))));
    }
}
