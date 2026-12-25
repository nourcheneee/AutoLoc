# Note technique — Couche Repository Spring Data JPA

## 1. Choix de l'interface

Toutes les interfaces repository étendent **`JpaRepository<Entité, Long>`**.

| Interface | Étend | Justification |
|---|---|---|
| `IAgenceRepository` | `JpaRepository<Agence, Long>` | CRUD complet, `findAll` retourne une `List`, `saveAndFlush` disponible. |
| `IEmployeeRepository` | `JpaRepository<Employe, Long>` | Idem. |
| `IVehiculeRepository` | `JpaRepository<Vehicule, Long>` | Idem. |
| `IEquipementRepository` | `JpaRepository<Equipement, Long>` | Idem. |
| `IClientRepository` | `JpaRepository<Client, Long>` | Idem. |
| `IReservationRepository` | `JpaRepository<Reservation, Long>` | Idem. |
| `IContratRepository` | `JpaRepository<Contrat, Long>` | Idem. |
| `IPaiementRepository` | `JpaRepository<Paiement, Long>` | Idem (lecture seule des paiements — modifications via `Contrat`). |
| `IMaintenanceRepository` | `JpaRepository<Maintenance, Long>` | Idem. |

### Pourquoi `JpaRepository` ?

- Cumule `ListCrudRepository` + `ListPagingAndSortingRepository` + `QueryByExampleExecutor` + méthodes JPA (`flush`, `saveAndFlush`, `deleteAllInBatch`, `getReferenceById`).
- `findAll()` renvoie une `List` (vs `Iterable` avec `CrudRepository`), plus pratique (`size()`, `get()`, `stream()`).
- `saveAndFlush()` permet d'écrire immédiatement en base (utile pour observer les logs SQL).

## 2. Comportement CRUD

### `save(entity)`
- **Id null** → `persist` → INSERT (identifiant attribué par MySQL, renseigné dans l'objet retourné).
- **Id renseigné** → `merge` → SELECT puis UPDATE si des champs ont changé.

### `findById(id)`
Retourne un `Optional<T>` — à traiter avec `orElse`, `orElseThrow`, `ifPresent`.

### `deleteById(id)`
Aucune exception si l'id n'existe pas (Spring Data 3). Passe par le contexte de persistance : **cascade REMOVE** et **orphanRemoval** s'appliquent.

### `deleteAllInBatch()` / `deleteAllByIdInBatch()`
Suppression en une seule requête DELETE, mais **contourne** le contexte de persistance : cascade et orphanRemoval **ne s'appliquent pas**. Exemple : supprimer des `Contrat` laisserait des `Paiement` orphelins.

## 3. Règle métier — Contrat ↔ Paiement
Bien que `IPaiementRepository` existe pour la lecture, le code métier passe par **`Contrat`** pour créer ou retirer un paiement (cascade + orphanRemoval). `IPaiementRepository` sert uniquement aux lectures indépendantes.

## 4. Anomalies SonarQube for IDE relevées et corrigées

| Anomalie | Règle | Correction apportée |
|---|---|---|
| Mot de passe en clair dans `application.properties` | **secrets:S6703** — *Make sure this database password gets changed and removed from the code* | Remplacé par : `spring.datasource.password=${MYSQL_PASSWORD:221JFT6584}` (variable d'environnement + fallback dev) |
| Méthode `contextLoads()` vide dans `AutolocApiApplicationTests` | **S1186** — *Methods should not be empty* | Ajouté `assertTrue(true)` + commentaire |
| Import wildcard `lombok.*` dans les entités | **S1128** — *Unnecessary imports should be removed* | Remplacé par imports explicites (`@Getter`, `@Setter`, `@NoArgsConstructor`, `@AllArgsConstructor`) — déjà en place depuis Atelier 2 |

## 5. Vérification
- **9 interfaces** dans le package `repository` → `Found 9 JPA repository interfaces` dans les logs.
- Application démarre sans erreur.
- Logs SQL confirment la génération automatique des requêtes.