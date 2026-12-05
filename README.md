# MediFlow

Plateforme de régulation des urgences et des blocs opératoires. Projet avancé de génie logiciel, 3ème année.

Architecture : MVP (variante Passive View), patrons Strategy, State et Observer, Java 17 et JavaFX, PostgreSQL.

## Structure

- `mediflow-core` : modèle métier, règles, interfaces de vues et Presenters. **Ne dépend jamais de JavaFX.**
- `mediflow-ui` : vues JavaFX passives (aucune logique métier) et point d'entrée de l'application.
- `db/migrations` et `db/seed` : migrations de base et données de démonstration (à remplir au Sprint 1).
- `docs/agile`, `docs/uml`, `docs/soutenance` : dossier Agile, modèles Modelio, support de soutenance.

Paquetages de `mediflow-core` : `triage`, `soins`, `blocs`, `logistique`, `alertes`, `audit`, `presenter`, `persistance`.

## Prérequis (identiques pour toute l'équipe)

- OpenJDK 17
- Maven 3.9 ou plus
- Git
- PostgreSQL (même version majeure pour tous), base `mediflow` (utilisée à partir du Sprint 1)

## Commandes utiles

- Compiler et tester : `mvn -B verify`
- Compiler, tester et vérifier la couverture (seuil 75 %) : `mvn -B verify -Pcoverage`
- Rapport de couverture : `mediflow-core/target/site/jacoco/index.html`
- Lancer l'interface : `mvn install -DskipTests`, puis `cd mediflow-ui` et `mvn javafx:run`

## Conventions

- Une branche Git par user story, par exemple `us03-calcul-ccmu`.
- Messages de commit explicites, en français, à l'impératif (« Ajoute la stratégie CCMU »).
- Un tag par fin de sprint : `sprint-0`, `sprint-1`, `sprint-2`, `sprint-3`.
- Revue de code par un autre membre avant toute fusion dans la branche principale.
- Règle d'architecture : `mediflow-core` ne dépend pas de JavaFX ; les vues n'ont aucune logique métier.

## Avancement

L'ordre de codage et l'état de chaque phase sont dans `docs/ORDRE_DE_CODAGE.md`.

Phase 1 terminée (cœur du triage) : patients et patient X, stratégie CCMU, service de triage avec audit et alerte d'urgence vitale, Presenter de triage, dépôts en mémoire, avec 59 tests. Les autres paquetages ne contiennent pour l'instant que leur description (`package-info.java`).
