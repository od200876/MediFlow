package mediflow.persistance.memoire;

import java.util.List;
import mediflow.blocs.Anesthesiste;
import mediflow.blocs.Chirurgien;
import mediflow.blocs.RessourcesBloc;
import mediflow.blocs.Salle;

/** Ressources du bloc déclarées en mémoire (données de référence). */
public class RessourcesBlocMemoire implements RessourcesBloc {

    private final List<Salle> salles;
    private final List<Chirurgien> chirurgiens;
    private final List<Anesthesiste> anesthesistes;

    public RessourcesBlocMemoire(List<Salle> salles, List<Chirurgien> chirurgiens, List<Anesthesiste> anesthesistes) {
        this.salles = List.copyOf(salles);
        this.chirurgiens = List.copyOf(chirurgiens);
        this.anesthesistes = List.copyOf(anesthesistes);
    }

    @Override
    public List<Salle> salles() {
        return salles;
    }

    @Override
    public List<Chirurgien> chirurgiens() {
        return chirurgiens;
    }

    @Override
    public List<Anesthesiste> anesthesistes() {
        return anesthesistes;
    }
}
