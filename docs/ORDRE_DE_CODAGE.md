# Ordre de codage de MediFlow

Principe : on code de l'intérieur vers l'extérieur. Dans chaque phase, l'ordre est toujours le même :
modèle, règles (Strategy, State), interfaces (dépôts, vues), service, Presenter, tests, puis persistance PostgreSQL, et enfin les écrans JavaFX.
Chaque fichier est écrit avec ses tests ; une phase est terminée quand tout compile, que les tests passent et que la couverture reste d'au moins 75 %.

## Phase 0 : Sprint 0 (fait)
Squelette Maven à deux modules, CI, `NiveauCCMU`, `StrategieGravite`, `ConstantesVitales`, bus d'alertes (`BusAlertes`, `Abonne`, `Evenement`, `TypeEvenement`), journal d'audit (`JournalAudit`, `EntreeAudit`).

## Phase 1 : Sprint 1, cœur du triage (fait)
1. `soins/GraviteAllergie`, `soins/Allergie`
2. `triage/ConstantesVitales` (validation), `Patient`, `PatientTemporaire`, `StrategieCCMU`, `PatientIntrouvableException`
3. `persistance/PatientRepository`, `persistance/memoire/PatientRepositoryMemoire`, `persistance/memoire/JournalAuditMemoire`
4. `triage/ServiceTriage` (US01 à US04, alerte CCMU 5, audit)
5. `presenter/TriageView`, `presenter/SaisieTriage`, `presenter/TriagePresenter` (US05)
6. Tests de tous les fichiers ci-dessus

## Phase 2 : Sprint 1, persistance et premier écran (à faire)
1. `db/migrations/V1__triage_audit.sql`
2. `persistance/postgres/PatientRepositoryPostgres`, `persistance/postgres/JournalAuditPostgres`
3. Consultation du dossier médical (US07) : `presenter/DossierView`, `presenter/DossierPresenter`
4. `mediflow-ui` : `TriageViewFx`, `DossierViewFx`, assemblage dans `MediFlowApp`

## Phase 3 : Sprint 2, blocs opératoires et préemption (à faire)
1. `blocs/Creneau`, `PersonnelMedical`, `Chirurgien`, `Anesthesiste`, `Salle`, `Reservation`
2. `blocs/EtatIntervention` et les 7 états (Demandée, Planifiée, Préemptée, En cours, Terminée, Annulée, Clôturée), `InterventionChirurgicale`
3. `blocs/Planificateur` (créneau et conflits), `StrategiePreemption`, `ServicePreemption`
4. `blocs/ServiceBlocs` (US08 à US13) et ses Presenters
5. Tests de concurrence, persistance PostgreSQL des blocs, écrans JavaFX

## Phase 4 : Sprint 3, soins, lits et isolement (à faire)
1. `soins/Medicament`, `Prescription`, `LignePrescription`, `VerificateurContreIndications`, `StockPharmacie`, `ServicePrescription` (US14 à US17)
2. `logistique/Lit`, `ServiceLits`, `DemandeBrancardage`, `DemandeDesinfection` (US18 à US20)
3. `logistique/ProtocoleIsolement` (US23, changement de périmètre)
4. Presenters et écrans correspondants, indicateurs (US21, US22) si la vélocité le permet

## Phase 5 : finition et soutenance (à faire)
Données de démo (`db/seed`), script de la simulation de crise, tests d'intégration du scénario de préemption, relecture de la couverture, mise à jour des diagrammes UML.
