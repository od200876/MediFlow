# MediFlow : documentation du projet et journal de bord

_Livrable final : ce qui a été réalisé, comment c'est construit, comment le lancer. Projet avancé de génie logiciel 3A. Version du 8 décembre 2026._

## 1. Le livrable en bref

MediFlow est une plateforme de régulation des urgences et des blocs opératoires. Le prototype couvre tout le parcours d'un patient en crise : triage automatique (CCMU), dossier médical, planification des blocs avec préemption par une urgence vitale, prescriptions contrôlées, lits et logistique, protocole d'isolement, journal d'audit immuable et tableau de bord. Une simulation de crise de bout en bout est intégrée à l'application pour la soutenance.

| Indicateur | Valeur |
|---|---|
| Code métier (mediflow-core) | 130 fichiers Java  4 559 lignes |
| Interface JavaFX (mediflow-ui) | 12 fichiers Java  1 374 lignes  1 feuille de style |
| Tests | 223 tests automatisés (36 fichiers  3 869 lignes) : 223 réussis  0 échec |
| Couverture des tests | 98,1 % des lignes de mediflow-core (seuil exigé : 75 %), mesurée avec JaCoCo |
| User stories | 21 livrées sur 23, 1 partielle (US21), 1 non réalisée (US14) |
| Patrons de conception | MVP (Passive View), Strategy, State, Observer, Repository, racine de composition |
| Base de données | PostgreSQL pour les patients, les constantes, les allergies et l'audit ; migration V1 testée |

> Honnêteté sur la vérification : les tests ont été exécutés dans mon environnement avec JDK 17, JUnit 5 et un Mockito ancien (2.x), sur un vrai PostgreSQL 16. Maven n'a pas pu être lancé (Maven Central inaccessible) : les versions du pom.xml (Mockito 5.20, JaCoCo 0.8.14, Flyway 10.11) viennent de mes recherches et sont à confirmer au premier build chez vous.

## 2. Journal de bord

Chaque ligne indique ce qui a été fait, pourquoi, et ce qui en est ressorti. Les trois premières périodes ont été réalisées avec l'équipe ; la dernière est la reprise en main complète du projet.

| Date | Ce qui a été fait | Décisions et résultats |
|---|---|---|
| 3-4 déc. | Analyse du sujet. Choix de la pile (Java 17, JavaFX, PostgreSQL, tout open source). Backlog de 23 user stories, plan de 4 sprints, dossier du Sprint 0 (risques, cas d'utilisation, fiches, classes), squelette Maven à deux modules. | GNU Health écarté comme base de code (pile et architecture imposées par le sujet) ; conservé comme référence. Correction d'une erreur de planning : 4 sprints au total, Sprint 0 compris. |
| 4-5 déc. | Phases 1 et 2 : triage (patients, patient X, stratégie CCMU, alerte d'urgence vitale), dossier médical, persistance PostgreSQL (migration V1), premiers écrans JavaFX. | Journal d'audit protégé par des triggers : la base refuse toute modification ou suppression. Sauvegarde d'un patient en une seule transaction. |
| 5 déc. | Accompagnement Eclipse/Maven : erreurs de compilation, jar du core obsolète, échec des tests sous Java 25. | Diagnostic : l'application s'exécutait avec un ancien jar de mediflow-core. Java 25 exige Mockito 5.18 ou plus et JaCoCo 0.8.14 ou plus. |
| 8 déc. (reprise) | Sprint 2 : blocs opératoires, patron State à 7 états, planificateur, préemption par stratégie, cascade, replanification. | Réservation salle + chirurgien + anesthésiste atomique (tout ou rien). Urgence vitale planifiée dans les 15 minutes. Test de concurrence : 20 urgences simultanées, jamais de ressource partagée. |
| 8 déc. | Sprint 3 : prescriptions (contrôle des allergies et des interactions, justification d'une dérogation), pharmacie et stock atomique, lits, brancardage et désinfection automatiques, protocole d'isolement (changement de périmètre). | Le stock se retire à la validation du pharmacien, pas à l'émission. Test de concurrence : 50 réservations sur 20 unités, exactement 20 réussies. |
| 8 déc. | Pilotage et démonstration : indicateurs, scénario de crise, racine de composition, tests d'intégration. | Le scénario passe par les vrais services (rien n'est simulé). Le même assemblage sert l'application et les tests. |
| 8 déc. | Interface moderne : feuille de style, navigation latérale, cartes, pastilles de gravité, tableaux, centre d'alertes, 7 écrans. | Vérifiée visuellement : l'application a été lancée sous affichage virtuel et photographiée écran par écran. Plusieurs défauts corrigés (colonnes tronquées, textes coupés, titre dupliqué). |
| 8 déc. | Contrôle de stabilité : exécution répétée de toute la suite de tests. | Un test intermittent a été trouvé et corrigé à la racine : les dépôts en mémoire ne gardaient pas l'ordre d'insertion. Trois exécutions consécutives sans échec. |

## 3. Architecture

Deux modules Maven. mediflow-core contient tout le métier, les Presenters et les interfaces de vues, sans aucune dépendance à JavaFX : le compilateur interdit toute fuite de l'interface dans la logique. mediflow-ui ne contient que des vues passives et l'assemblage.

| Paquetage (core) | Rôle |
|---|---|
| triage | Patients, patient X, constantes vitales, niveau CCMU, stratégie de gravité, service de triage |
| soins | Dossier médical, allergies, médicaments, prescriptions, contrôles, stock de la pharmacie |
| blocs | Salles, personnel, créneaux, réservations, interventions (State), planificateur, préemption, service des blocs |
| logistique | Lits, brancardage, désinfection, protocole d'isolement |
| alertes | Bus d'événements (Observer) et types d'événements |
| audit | Entrée et journal d'audit, en ajout seul |
| presenter | 7 Presenters et leurs interfaces de vues (MVP, Passive View), objets prêts à afficher |
| persistance | Interfaces des dépôts, implémentations en mémoire et PostgreSQL |
| pilotage, demo, application | Indicateurs, données et scénario de démonstration, racine de composition (Composition) |

### Patrons de conception

| Patron | Où et pourquoi |
|---|---|
| MVP, Passive View | Les 7 écrans n'ont aucune logique : ils affichent ce que le Presenter leur envoie et relaient les clics. Les Presenters se testent sans interface graphique. |
| Strategy | StrategieGravite et StrategieCCMU (calcul de la gravité) ; StrategiePreemption (quelles interventions sacrifier). Les règles changent sans toucher au service. |
| State | EtatIntervention et ses 7 états (Demandée, Planifiée, Préemptée, En cours, Terminée, Annulée, Clôturée) : seules les transitions autorisées existent. |
| Observer | BusAlertes : une urgence vitale, une préemption, une allergie ou un conflit atteignent les écrans concernés et le centre d'alertes sans couplage. |
| Repository | Chaque agrégat a une interface de dépôt ; mémoire pour les tests et la démonstration, PostgreSQL pour la persistance. |
| Racine de composition | La classe Composition assemble dépôts, services et scénario. L'application et les tests d'intégration utilisent le même assemblage. |

### Décisions techniques

- Horloge injectée (Clock) partout : les tests sont déterministes, sans attente réelle.
- Services des blocs, de la pharmacie, des lits synchronisés : la réservation de trois ressources est atomique, deux demandes simultanées ne peuvent pas se les partager.
- Le niveau CCMU est calculé à partir des constantes vitales par une règle pédagogique simplifiée (à valider avec l'enseignant) ; elle est isolée dans StrategieCCMU.
- Des contraintes sont aussi dans la base (CHECK, UNIQUE, triggers) : elle protège les données même si l'application a un défaut.
- Les objets prêts à afficher (records de texte) séparent le métier de la présentation : l'écran n'a jamais besoin de comprendre le domaine.

## 4. Fonctionnalités et user stories

| US | Fonctionnalité | Statut | Où |
|---|---|---|---|
| US01 | Enregistrer un patient et ses constantes | Livrée | ServiceTriage, écran Triage |
| US02 | Dossier « Patient X » sans identité | Livrée | PatientTemporaire, écran Triage |
| US03 | Niveau CCMU calculé automatiquement | Livrée | StrategieCCMU |
| US04 | Réévaluer en salle d'attente | Livrée | ServiceTriage.reevaluer |
| US05 | Alerte temps réel en cas de CCMU 5 | Livrée | BusAlertes, centre d'alertes, bandeau rouge |
| US06 | Journal d'audit immuable | Livrée | JournalAudit, écran Journal, triggers PostgreSQL |
| US07 | Consulter le dossier médical | Livrée | ServiceDossier, écran Dossier |
| US08 | Demander une intervention urgente | Livrée | ServiceBlocs.demander |
| US09 | Créneau avec salle, chirurgien, anesthésiste | Livrée | Planificateur |
| US10 | Détecter les conflits | Livrée | Planificateur.detecterConflits |
| US11 | Préempter et replanifier (CCMU 5) | Livrée | ServiceBlocs, StrategiePreemption |
| US12 | Suivre l'état de l'intervention | Livrée | State, écran Blocs |
| US13 | Affectations de l'anesthésiste | Livrée | ServiceBlocs.affectationsAnesthesiste (service, sans écran dédié) |
| US14 | Prescrire des examens complémentaires | Non réalisée | Hors périmètre (priorité Should) |
| US15 | Émettre une ordonnance | Livrée | ServicePrescription, écran Prescriptions |
| US16 | Blocage allergie / contre-indication | Livrée | VerificateurAllergies, VerificateurInteractions |
| US17 | Vérifier le stock avant validation | Livrée | StockPharmacie, ServicePrescription.valider |
| US18 | Attribuer un lit | Livrée | ServiceLits, écran Lits |
| US19 | Brancardage automatique | Livrée | DemandeBrancardage |
| US20 | Désinfection automatique | Livrée | DemandeDesinfection, ServiceTaches |
| US21 | Temps d'attente moyen par gravité | Partielle | Répartition par gravité affichée ; temps d'attente non mesuré |
| US22 | Taux d'occupation des blocs | Livrée | ServiceIndicateurs, tableau de bord |
| US23 | Protocole d'isolement épidémique | Livrée | ServiceIsolement, écran Lits |

## 5. Règles métier et contraintes

| Règle | Implémentation | Vérifiée par |
|---|---|---|
| RG1 : un chirurgien n'opère pas dans deux salles en même temps | Planificateur (recherche et détection de conflits) | PlanificateurTest, ServiceBlocsTest (invariants) |
| RG2 : une salle n'a pas deux interventions qui se chevauchent | Planificateur, réservation atomique | Mêmes tests, plus test de concurrence |
| RG3 : une urgence vitale démarre dans les 15 minutes | ServiceBlocs.DELAI_MAX_URGENCE | ServiceBlocsTest (préemption) |
| RG4 : une intervention en cours n'est jamais préemptée | EtatEnCours.preemptable() = faux | InterventionChirurgicaleTest, ServiceBlocsTest |
| RG5 : réservation salle + chirurgien + anesthésiste atomique | ServiceBlocs synchronisé | 20 urgences simultanées sans ressource partagée |
| Aucune prescription sans contrôle des allergies | ServicePrescription.prescrire | ServicePrescriptionTest |
| Une prescription validée est immuable | Prescription.exigerEnAttente | ModeleSoinsTest |
| Le stock ne descend jamais sous zéro | StockPharmacie synchronisé, tout ou rien | 50 réservations pour 20 unités : 20 réussies |
| Le journal d'audit ne se modifie pas | Interface sans méthode de modification ; triggers PostgreSQL | JournalAuditPostgresTest (UPDATE, DELETE, TRUNCATE refusés) |

### Contraintes OCL proposées pour le dossier UML

À saisir dans Modelio, sur le diagramme de classes (la syntaxe est à valider avec l'enseignant) :

```
context InterventionChirurgicale
  inv chirurgienUnique:
    InterventionChirurgicale.allInstances()->select(i | i.estActive())
      ->forAll(a, b | a <> b and a.reservation.chirurgienId = b.reservation.chirurgienId
        implies not a.reservation.creneau.chevauche(b.reservation.creneau))

context InterventionChirurgicale
  inv salleUnique:
    InterventionChirurgicale.allInstances()->select(i | i.estActive())
      ->forAll(a, b | a <> b and a.reservation.salleId = b.reservation.salleId
        implies not a.reservation.creneau.chevauche(b.reservation.creneau))

context InterventionChirurgicale
  inv delaiUrgenceVitale:  -- au moment de la planification
    self.urgence = NiveauCCMU::CCMU_5 and self.etat = Planifiee
      implies self.reservation.creneau.debut <= instantDePlanification + 15 minutes

context Prescription
  inv aucuneAllergie:
    self.lignes->forAll(l | l.medicament.substances->forAll(s |
      not patient.allergies->exists(a | a.substance.toLower() = s.toLower())))
```

## 6. L'interface

Charte graphique : fond gris très clair, barre latérale bleu nuit, couleur d'accent bleu-vert (#176B87), cartes blanches à coins arrondis avec ombre légère, pastilles de couleur pour la gravité (vert, turquoise, jaune, orange, rouge) et pour les états, messages de retour colorés, police du système. Tout est défini dans une seule feuille de style (mediflow.css). La navigation est à gauche, les alertes toujours visibles en haut à droite.

![Tableau de bord : indicateurs, répartition par gravité, centre d'alertes et compte rendu de la simulation de crise](captures/01-tableau-de-bord.png)

_Tableau de bord : indicateurs, répartition par gravité, centre d'alertes et compte rendu de la simulation de crise_

![Triage : formulaire, calcul du niveau CCMU et bandeau d'urgence vitale](captures/02-triage.png)

_Triage : formulaire, calcul du niveau CCMU et bandeau d'urgence vitale_

![Dossier médical : identité, allergies, constantes vitales](captures/03-dossier.png)

_Dossier médical : identité, allergies, constantes vitales_

![Blocs opératoires : après la simulation, l'urgence vitale occupe le Bloc A, l'intervention la moins urgente a été préemptée puis replanifiée](captures/04-blocs.png)

_Blocs opératoires : après la simulation, l'urgence vitale occupe le Bloc A, l'intervention la moins urgente a été préemptée puis replanifiée_

![Prescriptions : composition de l'ordonnance et stock de la pharmacie (la validation des prescriptions est sous le stock)](captures/05-prescriptions.png)

_Prescriptions : composition de l'ordonnance et stock de la pharmacie (la validation des prescriptions est sous le stock)_

![Lits et logistique : attribution, isolement épidémique, brancardage et désinfection](captures/06-lits.png)

_Lits et logistique : attribution, isolement épidémique, brancardage et désinfection_

![Journal d'audit : toutes les actions, des plus récentes aux plus anciennes](captures/07-journal.png)

_Journal d'audit : toutes les actions, des plus récentes aux plus anciennes_

## 7. Persistance

| Donnée | Stockage | Remarque |
|---|---|---|
| Patients, constantes vitales, allergies | PostgreSQL (si MEDIFLOW_DB_PASSWORD est défini), sinon mémoire | Sauvegarde transactionnelle ; migration V1 |
| Journal d'audit | PostgreSQL ou mémoire | En ajout seul, garanti par la base |
| Interventions, prescriptions, lits, tâches, stock, salles et personnel | Mémoire | Redémarrent avec les données de démonstration (8 lits, 2 salles, 8 médicaments) |

> Limite assumée : les interventions, prescriptions, lits et tâches ne survivent pas à la fermeture de l'application. Chaque agrégat a déjà son interface de dépôt : ajouter les implémentations PostgreSQL (migration V2) ne change ni les services ni les écrans.

## 8. Tests et qualité

| Catégorie | Ce qui est vérifié |
|---|---|
| Modèle et règles | Validations, patient X, stratégie CCMU (15 cas), allergies, prescriptions, lits, tâches |
| Patron State | Cycle de vie complet, transitions interdites refusées, aucune modification en cas de refus |
| Planificateur et préemption | Créneaux, bornes qui se touchent, conflits nommés, ordre des candidats, cascade sur une seule salle |
| Services | Planification, préemption, replanification, audit, événements, désinfection automatique, isolement |
| Concurrence | 20 urgences vitales simultanées ; 30 demandes simultanées ; 50 réservations de stock simultanées |
| Presenters | Saisies invalides, messages d'erreur, rafraîchissement, abonnement aux événements, erreurs techniques |
| Intégration | Le scénario de crise complet, indicateurs, enchaînement bloc, désinfection et lits |
| PostgreSQL (13 tests) | Relecture identique, transaction annulée en cas d'échec, patient X, rattachement d'identité, triggers d'audit |

- Sans base de données (MEDIFLOW_DB_PASSWORD non défini), les 13 tests PostgreSQL sont ignorés proprement : 210 tests s'exécutent.
- Les tests PostgreSQL refusent de tourner sur une base dont le nom ne se termine pas par « _test » : ils effacent le schéma avant chaque test.
- Intégration continue GitLab fournie : elle démarre un PostgreSQL et applique le seuil de 75 % (profil Maven coverage).

## 9. Installation et lancement (Windows, Eclipse)

- Prérequis : JDK 17 ou plus (testé avec le JDK 25 de l'équipe), Maven, Git, PostgreSQL, Eclipse avec m2e.
- Extraire l'archive mediflow-livrable.zip, puis File > Import > Maven > Existing Maven Projects, dossier mediflow (trois projets).
- Clic droit sur mediflow-parent > Maven > Update Project (Force Update).
- Lancer les tests : clic droit sur mediflow-core > Run As > JUnit Test. Sans PostgreSQL configuré, 210 tests passent et 13 sont ignorés.
- Optionnel, pour PostgreSQL : créer l'utilisateur mediflow et les bases mediflow et mediflow_test, définir la variable d'environnement MEDIFLOW_DB_PASSWORD, puis appliquer db/migrations/V1__triage_audit.sql (ou mvn -pl mediflow-core flyway:migrate).
- Installer le projet : Run As > Maven build sur mediflow-parent, goals « clean install » (ou « clean install -DskipTests »).
- Lancer l'application : Run As > Maven build sur mediflow-ui, goal « javafx:run ». La pastille en haut à droite indique « Stockage : PostgreSQL » ou « mémoire ».

### Dépannage

| Symptôme | Cause probable | Solution |
|---|---|---|
| AbstractMethodError au clic sur un bouton | mediflow-ui s'exécute avec un ancien jar de mediflow-core | clean install sur mediflow-parent, puis relancer javafx:run |
| Tests Mockito en échec sous Java 25 | Mockito ou JaCoCo trop anciens | Dans pom.xml : mockito 5.20.0 et jacoco 0.8.14 (déjà réglés dans le livrable) |
| Cannot be resolved : org.postgresql | Dépendance absente d'un pom.xml | Utiliser les pom.xml du livrable, puis Maven > Update Project |
| 13 tests ignorés | MEDIFLOW_DB_PASSWORD absent, ou dossier db introuvable | Normal sans base ; sinon définir la variable et vérifier que db est à côté de mediflow-core |
| Stockage : mémoire | La variable d'environnement n'est pas vue par Eclipse | La définir (setx), puis fermer et rouvrir Eclipse, ou l'ajouter à la configuration de lancement |

## 10. Déroulé de démonstration (6 minutes)

- Tableau de bord : montrer les indicateurs à zéro, puis cliquer sur « Lancer la simulation de crise ».
- Lire le compte rendu : deux patients stables occupent le bloc ; une urgence vitale arrive sans identité ; l'alerte rouge apparaît dans le centre d'alertes.
- Blocs opératoires : l'urgence vitale démarre à l'instant, l'intervention la moins urgente a été préemptée puis replanifiée 45 minutes plus tard. Expliquer la règle des 15 minutes.
- Dossier médical : afficher le dossier de la patiente allergique. Prescriptions : tenter l'amoxicilline, la prescription est bloquée.
- Prescriptions : émettre du paracétamol, le valider côté pharmacie, constater la baisse du stock.
- Lits : montrer le lit de réanimation du patient X et le brancardage créé ; activer un isolement (rougeole, 2 lits).
- Journal d'audit : montrer que chaque étape est tracée. Conclure sur l'architecture : MVP, Strategy, State, Observer, tests, couverture.

## 11. Écarts avec le plan et limites connues

| Sujet | Constat | Impact |
|---|---|---|
| US14 (examens complémentaires) | Non réalisée : priorité Should, sacrifiée pour tenir le périmètre | Aucun sur la démonstration de crise |
| US21 (temps d'attente moyen) | Partielle : la répartition par gravité existe, mais l'instant de prise en charge n'est pas mesuré | Indicateur à compléter |
| Persistance des blocs, prescriptions, lits | En mémoire seulement | Données perdues à la fermeture ; voir la section 7 |
| Règle CCMU | Règle pédagogique simplifiée fondée sur les constantes | À valider avec l'enseignant ; seuils regroupés dans StrategieCCMU |
| Critère de préemption | Moins urgent d'abord, jamais une intervention en cours, jamais une urgence égale | À valider avec le Product Owner |
| Identification et droits | Pas d'authentification : l'acteur est le nom de session | Hors périmètre du prototype |
| Vérification de l'interface | Vue sous affichage virtuel (Linux) ; non vue sur Windows | Quelques écarts de police possibles |
| Vérification de la compilation Maven | Non exécutée dans mon environnement ; compilation avec javac et tests avec JUnit en ligne de commande | Versions des dépendances à confirmer au premier build |
| Diagrammes UML | Les diagrammes du dossier Sprint 0 sont des ébauches Graphviz | À redessiner dans Modelio avec les changements de conception (voir section suivante) |

### Écarts de conception par rapport aux diagrammes du Sprint 0

- StrategiePreemption renvoie un classement des candidates (classerCandidates) au lieu d'une seule candidate : la préemption peut libérer plusieurs interventions.
- Le lit n'a plus d'état « Isolé » : un indicateur « dédié isolement » est indépendant de l'état (libre, occupé, à désinfecter), ce qui évite des états croisés.
- Les tâches de brancardage et de désinfection partagent une classe de base (TacheLogistique) et un seul dépôt.
- Une classe Composition (racine de composition) et un paquetage pilotage (indicateurs) ont été ajoutés.
- Un événement INTERVENTION_TERMINEE et un événement ISOLEMENT_ACTIVE ont été ajoutés au bus d'alertes.

## 12. Prochaines étapes

- Premier build Maven chez vous : confirmer les versions, lancer clean install avec les tests.
- Migration V2 : implémentations PostgreSQL des dépôts d'interventions, de prescriptions, de lits et de tâches (avec verrouillage pour la préemption).
- Mesurer l'instant de prise en charge pour terminer US21 ; ajouter US14 si le temps le permet.
- Redessiner les diagrammes UML dans Modelio et saisir les contraintes OCL de la section 5.
- Authentification et rôles (le sujet de sécurité de la Definition of Done).
- Répétition complète de la soutenance avec le déroulé de la section 10.

## Annexe : structure du dépôt

```
mediflow/
  pom.xml  README.md  .gitignore  .gitlab-ci.yml
  mediflow-core/            (métier, Presenters, tests ; sans JavaFX)
    src/main/java/mediflow/
      triage/ soins/ blocs/ logistique/ alertes/ audit/
      presenter/ persistance/ (memoire, postgres) pilotage/ demo/ application/
    src/test/java/mediflow/ (36 fichiers de tests)
  mediflow-ui/              (vues JavaFX passives, feuille de style)
    src/main/java/mediflow/ui/  MediFlowApp, Ecran*, PanneauAlertes, Ui, FxUtil, SourceDeDonnees
    src/main/resources/mediflow.css
  db/migrations/V1__triage_audit.sql
  docs/  DOCUMENTATION_PROJET.md  ORDRE_DE_CODAGE.md  captures/
```
