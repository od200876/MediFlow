package mediflow.presenter;

import mediflow.persistance.PersistanceException;

/** Messages d'erreur technique destinés à l'utilisateur, et journalisation des exceptions inattendues. */
final class Erreurs {

    private static final System.Logger JOURNAL = System.getLogger("mediflow.presenter");

    private Erreurs() {
    }

    /** Message affichable pour un échec d'accès à la base : message métier puis cause (première ligne). */
    static String baseDeDonnees(PersistanceException e) {
        JOURNAL.log(System.Logger.Level.ERROR, "Erreur d'accès à la base de données", e);
        String cause = "";
        if (e.getCause() != null && e.getCause().getMessage() != null) {
            cause = " (" + e.getCause().getMessage().lines().findFirst().orElse("") + ")";
        }
        return "Erreur d'accès à la base de données : " + e.getMessage() + cause;
    }

    /** Dernier filet de sécurité : l'utilisateur voit l'erreur, la trace complète va dans le journal. */
    static String inattendue(RuntimeException e) {
        JOURNAL.log(System.Logger.Level.ERROR, "Erreur inattendue", e);
        return "Erreur inattendue : " + e;
    }
}
