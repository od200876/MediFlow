# MediFlow

Plateforme de régulation des urgences et des blocs opératoires. Projet avancé de génie logiciel, 3ème année.

Architecture : MVP (variante Passive View), patrons Strategy, State et Observer, Java 17 et JavaFX, PostgreSQL.

## Structure

- `mediflow-core` : modèle métier, règles, interfaces de vues et Presenters. **Ne dépend jamais de JavaFX.**
- `mediflow-ui` : vues JavaFX passives (aucune logique métier) et point d'entrée de l'application.
- `db/migrations` et `db/seed` : migrations de base et données de démonstration (à remplir au Sprint 1).
- `docs/agile`, `docs/uml`, `docs/soutenance` : dossier Agile, modèles Modelio, support de soutenance.

Paquetages de `mediflow-core` : `triage`, `soins`, `blocs`, `logistique`, `alertes`, `audit`, `presenter`, `persistance`.

## Prérequis

- OpenJDK 17
- Maven 3.9 ou plus
- Git
- PostgreSQL (même version majeure pour tous), base `mediflow`

## Commandes utiles

- javafx:run`
