package mediflow.ui;

import javafx.application.Platform;

/** Petits utilitaires JavaFX partagés par les vues. */
final class FxUtil {

    private FxUtil() {
    }

    /** Exécute l'action sur le fil JavaFX, même si elle est demandée depuis un autre fil. */
    static void surFx(Runnable action) {
        if (Platform.isFxApplicationThread()) {
            action.run();
        } else {
            Platform.runLater(action);
        }
    }
}
