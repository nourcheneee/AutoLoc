# Note technique — Couche Service, IoC et Injection de Dépendances

## A. Modes d'injection comparés

| Critère | Constructeur (retenu) | Attribut (@Autowired) |
|---|---|---|
| Champ final possible ? | ✅ Oui | ❌ Non |
| Dépendance visible dans la signature ? | ✅ Oui (paramètre du constructeur) | ❌ Non (cachée) |
| Utilisable avec `new` hors conteneur ? | ✅ Oui | ❌ Non (null hors conteneur) |
| Signalé par SonarQube ? | ✅ Non (bonne pratique) | ❌ Oui (S6813) |

**Mode retenu pour AutoLoc** : constructeur + `@RequiredArgsConstructor` + champs `final`.  
Le conteneur Spring utilise l'unique constructeur généré pour injecter les dépendances.

## B. Services

| Service | Dépendances injectées | Mode | Justification |
|---|---|---|---|
| `ContratServiceImpl` | `IContratRepository` | Constructeur | CRUD complet, cascade ALL sur Paiement, garde `id` non null à la création. |
| `AgenceServiceImpl` | `IAgenceRepository` | Constructeur | CRUD complet, refus si `nom` vide. |
| `EmployeServiceImpl` | `IEmployeeRepository` | Constructeur | CRUD complet, refus si `nom` vide. |
| `VehiculeServiceImpl` | `IVehiculeRepository` | Constructeur | CRUD complet, refus si `tarifJournalier` négatif. |
| `EquipementServiceImpl` | `IEquipementRepository` | Constructeur | CRUD complet, refus si `libelle` vide. |
| `ClientServiceImpl` | `IClientRepository` | Constructeur | CRUD complet, refus si `email` vide. |
| `ReservationServiceImpl` | `IReservationRepository` | Constructeur | CRUD complet, refus si `dateFin` antérieure à `dateDebut`. |
| `PaiementServiceImpl` | `IPaiementRepository` | Constructeur | **Lecture seule** (findById + findAll uniquement) — création/modification/suppression via `Contrat`. |
| `MaintenanceServiceImpl` | `IMaintenanceRepository` | Constructeur | CRUD complet, refus si `dateFin` antérieure à `dateDebut`. |

## C. Messages d'erreur du conteneur

### Message 1 — `NoSuchBeanDefinitionException`

**Erreur** : `Parameter 0 of constructor in ...ContratController required a bean of type IContratService that could not be found`.  
**Cause** : le bean `IContratService` n'existe pas — soit `ContratServiceImpl` n'est pas annotée `@Service`, soit elle est hors du package scanné (`tn.esprit.autoloc`).  
**Correction** : ajouter `@Service` sur `ContratServiceImpl` ; vérifier qu'elle est dans `tn.esprit.autoloc.service`.

### Message 2 — `NoUniqueBeanDefinitionException`

**Erreur** : `required a single bean, but 2 were found: emailNotificateur, smsNotificateur`.  
**Cause** : deux beans du même type existent (même interface).  
**Correction** :
- Option A : `@Primary` sur `EmailNotificateur` (candidat par défaut)
- Option B : `@Qualifier("emailNotificateur")` sur le paramètre du constructeur (choix explicite)

### Message 3 — Dépendance circulaire

**Erreur** : `clientServiceImpl` ↔ `reservationServiceImpl` forment un cycle.  
**Cause** : `ClientServiceImpl` injecte `IReservationService`, et `ReservationServiceImpl` injecte `IClientService` → cycle.  
**Pourquoi l'injection par constructeur rend le cycle impossible à contourner ?** : le conteneur doit créer A **avant** B, mais B a besoin de A → impossible. Le conteneur refuse de démarrer.  
**Piste de conception** : extraire une responsabilité commune dans un service tiers (ex: `NotificationService`), ou inverser la dépendance (un seul sens).

## D. Anomalies SonarQube for IDE

| Anomalie | Règle | Explication | Correction |
|---|---|---|---|
| Injection par attribut (`@Autowired`) | **S6813** | Champ non final, dépendance cachée, non testable sans réflexion | Remplacer par constructeur + `@RequiredArgsConstructor` + champ `final` |
| Exception générique `RuntimeException` | **S112** | Trop générique, empêche la gestion précise par type | Utiliser `ResourceNotFoundException` (exception métier dédiée) |
| Import inutilisé | **S1128** | Import sans effet sur la compilation | Supprimer l'import |

## E. Questions de compréhension

1. **Où est le `new` de `ContratServiceImpl` et qui l'exécute ?**  
   Le `new` n'est **écrit nulle part** dans le code. C'est le **conteneur Spring IoC** qui crée l'instance (via réflexion) au démarrage, en scannant `@Service`. Spring gère son cycle de vie.

2. **Pourquoi un contrôleur dépendra-t-il de `IContratService` et non de `ContratServiceImpl` ?**  
   Pour respecter le principe d'inversion de dépendance (D de SOLID). Le contrôleur dépend de l'abstraction → si on change d'implémentation, on ne modifie pas le contrôleur. Plus testable (on peut injecter un mock).

3. **Pourquoi un service singleton doit-il rester sans état ? Donner un exemple de bug.**  
   Un service est partagé par tous les threads → si un champ modifiable stocke un état par appel (ex: `private Contrat contratCourant`), deux appels concurrents écrasent la même valeur → **data race**. Ex: requête 1 (client A) stocke son contrat dans le champ, requête 2 (client B) l'écrase → requête 1 lit le contrat de B.

4. **Pourquoi `update` charge-t-il l'entité existante avant d'appeler `save` au lieu de lui passer directement l'objet reçu ?**  
   `save` avec un id renseigné = `merge` → UPDATE de **toutes** les colonnes. Si on passe directement l'objet reçu, les collections (`paiements`, `maintenances`...) sont **écrasées** — avec `orphanRemoval`, Hibernate supprimerait les paiements non présents dans l'objet. En chargeant + recopiant, on préserve les champs non modifiés + les collections.

5. **Quelle différence entre `@Component` et `@Bean` ? `@Primary` vs `@Qualifier` ? Pourquoi `IPaiementService` n'expose-t-il ni création, ni modification, ni suppression ?**  
   - `@Component` : annotation **sur la classe** (détection automatique). `@Bean` : annotation **sur une méthode** de configuration (déclaration explicite d'un bean, utile pour une classe tierce).  
   - `@Primary` : marque un bean comme **choix par défaut** si plusieurs existent. `@Qualifier("nom")` : choix **explicite** au point d'injection.  
   - `IPaiementService` est en lecture seule car un paiement est **rattaché à un contrat** (composition) : création/modification/suppression passent par `Contrat` (cascade `ALL` + `orphanRemoval`). Exposer ces opérations directement sur `Paiement` contournerait cette règle métier et casserait la cohérence.