package mediflow.soins;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Stock de la pharmacie. La réservation d'une ordonnance est atomique : toutes ses lignes, ou aucune. */
public class StockPharmacie {

    private final Map<String, Integer> quantites = new HashMap<>();

    public StockPharmacie(Map<String, Integer> initial) {
        initial.forEach((code, q) -> {
            if (q < 0) {
                throw new IllegalArgumentException("Quantité initiale négative pour " + code);
            }
            quantites.put(code, q);
        });
    }

    public synchronized int quantite(String code) {
        return quantites.getOrDefault(code, 0);
    }

    /** Les médicaments dont le stock ne couvre pas la demande (vide si tout est disponible). */
    public synchronized List<String> manquants(List<LignePrescription> lignes) {
        Map<String, Integer> demande = new HashMap<>();
        Map<String, String> noms = new HashMap<>();
        for (LignePrescription l : lignes) {
            demande.merge(l.medicament().code(), l.quantite(), Integer::sum);
            noms.put(l.medicament().code(), l.medicament().nom());
        }
        List<String> manquants = new ArrayList<>();
        demande.forEach((code, voulu) -> {
            int dispo = quantite(code);
            if (dispo < voulu) {
                manquants.add(noms.get(code) + " (demandé " + voulu + ", disponible " + dispo + ")");
            }
        });
        return manquants.stream().sorted().toList();
    }

    /** Retire du stock les quantités de l'ordonnance, ou ne retire rien si l'une d'elles manque. */
    public synchronized void reserver(List<LignePrescription> lignes) {
        List<String> manquants = manquants(lignes);
        if (!manquants.isEmpty()) {
            throw new StockInsuffisantException(manquants);
        }
        for (LignePrescription l : lignes) {
            quantites.merge(l.medicament().code(), -l.quantite(), Integer::sum);
        }
    }

    public synchronized void reapprovisionner(String code, int quantite) {
        if (quantite <= 0) {
            throw new IllegalArgumentException("La quantité de réapprovisionnement doit être positive");
        }
        quantites.merge(code, quantite, Integer::sum);
    }

    public synchronized Map<String, Integer> instantane() {
        return new TreeMap<>(quantites);
    }
}
