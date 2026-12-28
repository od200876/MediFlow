# Ordre de codage de MediFlow

Principe : on code de l'intérieur vers l'extérieur. Dans chaque phase : modèle, règles (Strategy, State), interfaces (dépôts, vues), service, Presenter, tests, puis persistance PostgreSQL, et enfin les écrans JavaFX. Chaque fichier est écrit avec ses tests.

| Phase | Contenu | État |
|---|---|---|
| 0 | Squelette Maven, bus d'alertes, journal d'audit | Fait |
| 1 | Triage : patients, patient X, stratégie CCMU, service, Presenter, dépôts en mémoire | Fait |
| 2 | Migration V1, dépôts PostgreSQL, dossier médical, premiers écrans | Fait |
| 3 | Blocs : créneaux, State à 7 états, planificateur, préemption (y compris en cascade), service, Presenter, écran | Fait |
| 4 | Soins et logistique : prescriptions, contrôles, stock, lits, tâches, isolement, Presenters, écrans | Fait |
| 5 | Indicateurs, scénario de crise, racine de composition, test d'intégration, interface moderne, documentation | Fait |
| 6 | Dépôts PostgreSQL des blocs, prescriptions, lits et tâches (migration V2) ; US14 ; mesure du temps d'attente (US21) | À faire |
