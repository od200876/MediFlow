package mediflow.persistance.memoire;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import mediflow.audit.EntreeAudit;
import mediflow.audit.JournalAudit;

/** Journal d'audit en mémoire, en ajout seul. */
public class JournalAuditMemoire implements JournalAudit {

    private final List<EntreeAudit> entrees = new CopyOnWriteArrayList<>();

    @Override
    public void enregistrer(EntreeAudit entree) {
        entrees.add(Objects.requireNonNull(entree, "entree"));
    }

    @Override
    public List<EntreeAudit> consulter() {
        return List.copyOf(entrees);
    }
}
