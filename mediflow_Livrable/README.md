# MediFlow

Plateforme de régulation des urgences et des blocs opératoires. Projet avancé de génie logiciel

Architecture : MVP (variante Passive View), patrons Strategy, State et Observer, Java 17 ou plus et JavaFX, PostgreSQL.
**La documentation complète est dans `docs/DOCUMENTATION_PROJET.md`** (journal de bord, architecture, user stories, règles, tests, démonstration, limites).

## Structure

- `mediflow-core` : modèle métier, services, Presenters, interfaces de vues, dépôts. **Ne dépend jamais de JavaFX.**
- `mediflow-ui` : vues JavaFX passives, feuille de style `mediflow.css`, point d'entrée `MediFlowApp`.
- `db/migrations` : migrations de la base (V1 : patients, constantes, allergies, journal d'audit immuable).
- `docs` : documentation, ordre de codage, captures d'écran, dossier Agile et UML.

## Prérequis

JDK 17 ou plus (testé avec le JDK 25), Maven 3.9, Git, Eclipse avec m2e. PostgreSQL est facultatif : sans lui, l'application fonctionne en mémoire.

## Lancer

1. Eclipse : File > Import > Maven > Existing Maven Projects, dossier `mediflow`. Puis Maven > Update Project (Force Update).
2. Installer : Run As > Maven build sur `mediflow-parent`, goals `clean install` (ou `clean install -DskipTests`).
3. Lancer l'interface : Run As > Maven build sur `mediflow-ui`, goal `javafx:run`.
4. Cliquer sur « Lancer la simulation de crise » dans le tableau de bord pour dérouler le scénario de la soutenance.

En ligne de commande : `mvn -B verify`, puis `cd mediflow-ui` et `mvn javafx:run`.

## Base de données (facultatif)

1. Créer l'utilisateur `mediflow` et les bases `mediflow` et `mediflow_test`.
2. Définir la variable d'environnement `MEDIFLOW_DB_PASSWORD`. Ne jamais la mettre dans Git.
   - Windows : `setx MEDIFLOW_DB_PASSWORD "votre_mot_de_passe"`, puis fermer et rouvrir Eclipse.
   - Linux : `export MEDIFLOW_DB_PASSWORD='votre_mot_de_passe'`.
3. Créer le schéma : `mvn -pl mediflow-core flyway:migrate` (ou exécuter `db/migrations/V1__triage_audit.sql` avec psql).

Variables reconnues : `MEDIFLOW_DB_PASSWORD` (active PostgreSQL), `MEDIFLOW_DB_URL` (défaut `jdbc:postgresql://localhost:5432/mediflow`), `MEDIFLOW_DB_USER` (défaut `mediflow`), `MEDIFLOW_TEST_DB_URL` (défaut `.../mediflow_test`).

Les patients, constantes, allergies et le journal d'audit sont stockés dans PostgreSQL quand la variable est définie. Les interventions, prescriptions, lits et tâches restent en mémoire (voir la section 7 de la documentation).

## Tests

- `mvn -B verify` : 223 tests ; sans `MEDIFLOW_DB_PASSWORD`, les 13 tests PostgreSQL sont ignorés (210 s'exécutent).
- `mvn -B verify -Pcoverage` : ajoute la vérification du seuil de couverture (75 %). Rapport : `mediflow-core/target/site/jacoco/index.html`.
- Les tests PostgreSQL effacent le schéma de la base de test et refusent de tourner si son nom ne se termine pas par `_test`.

## Conventions

- Une branche Git par user story (`us11-preemption`), un tag par fin de sprint.
- Revue de code par un autre membre avant toute fusion.
- `mediflow-core` ne dépend pas de JavaFX ; les vues n'ont aucune logique métier.
