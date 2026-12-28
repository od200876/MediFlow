package mediflow.presenter;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import mediflow.audit.EntreeAudit;
import mediflow.audit.JournalAudit;

/** Presenter du journal d'audit (US06) : les entrées les plus récentes en premier. */
public class JournalPresenter {

    private static final int LIMITE = 500;

    private final JournalView vue;
    private final JournalAudit journal;
    private final DateTimeFormatter format;

    public JournalPresenter(JournalView vue, JournalAudit journal, ZoneId zone) {
        this.vue = Objects.requireNonNull(vue, "vue");
        this.journal = Objects.requireNonNull(journal, "journal");
        this.format = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss").withZone(Objects.requireNonNull(zone, "zone"));
    }

    public void surRafraichir() {
        try {
            List<EntreeAudit> entrees = new ArrayList<>(journal.consulter());
            Collections.reverse(entrees);
            vue.afficherEntrees(entrees.stream().limit(LIMITE)
                    .map(e -> new LigneJournal(format.format(e.horodatage()), e.acteur(), e.action(), e.objet()))
                    .toList());
        } catch (RuntimeException e) {
            vue.afficherErreur("Impossible de lire le journal : " + e.getMessage());
        }
    }
}
