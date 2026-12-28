package mediflow.blocs;

import java.util.List;

/** Ressources déclarées du bloc opératoire. */
public interface RessourcesBloc {
    List<Salle> salles();

    List<Chirurgien> chirurgiens();

    List<Anesthesiste> anesthesistes();
}
