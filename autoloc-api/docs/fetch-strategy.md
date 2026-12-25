# Stratégie Fetch & Cascade — AutoLoc

## Vue d'ensemble

Ce document justifie les choix de **fetch** (LAZY/EAGER) et de **cascade** (CascadeType) retenus pour chaque association JPA du modèle AutoLoc.

## Tableau récapitulatif

| Association | Fetch | Cascade | Justification |
|---|---|---|---|
| **Contrat → Paiement** | LAZY | ALL + orphanRemoval | Un paiement n'existe que rattaché à son contrat (composition). Supprimer un contrat doit supprimer ses paiements. `orphanRemoval` permet aussi de supprimer un paiement retiré de la liste. |
| **Agence → Vehicule** | LAZY | Aucune | Un véhicule survit à la suppression de son agence (peut être réaffecté). Charger les véhicules d'une agence n'est utile que si on en a besoin. |
| **Agence → Employe** | LAZY | Aucune | Un employé survit à la suppression de son agence. La liste des employés n'est pas systématiquement nécessaire. |
| **Vehicule ↔ Equipement** | LAZY | Aucune | Les équipements sont partagés entre plusieurs véhicules (GPS, siège bébé...). Supprimer un véhicule ne doit pas supprimer les équipements. `Set` pour éviter les doublons. |
| **Client → Reservation** | LAZY | PERSIST | Créer un client avec ses réservations les sauvegarde en cascade. Pas de REMOVE : on garde l'historique des réservations. |
| **Reservation → Vehicule** | LAZY | Aucune | Association unidirectionnelle : une réservation connaît son véhicule, mais un véhicule n'a pas besoin de connaître ses réservations. |
| **Reservation ↔ Contrat** | LAZY | ALL côté Reservation | Un contrat n'existe pas sans sa réservation. Supprimer la réservation → supprime le contrat (et ses paiements via cascade). `@OneToOne` = contrainte unique. |
| **Vehicule → Maintenance** | LAZY | PERSIST | Créer un véhicule avec ses maintenances les sauvegarde. Pas de REMOVE : l'historique des maintenances est conservé après suppression du véhicule. |

## Principes retenus

### Fetch

- **LAZY partout** : par défaut, on ne charge une association que si on y accède explicitement (`contrat.getPaiements()`). Évite les requêtes lourdes inutiles et les problèmes de performance.
- **Exception** : aucune. Toutes les associations sont en LAZY pour rester cohérent avec les bonnes pratiques JPA.

### Cascade

- **Cascade `ALL` + `orphanRemoval`** uniquement pour les vraies compositions (`Contrat ↔ Paiement`, `Reservation ↔ Contrat`) où l'enfant ne peut pas exister sans le parent.
- **Cascade `PERSIST`** pour les associations où l'enfant peut exister sans le parent, mais où on veut pouvoir créer l'enfant en même temps que le parent (`Client → Reservation`, `Vehicule → Maintenance`).
- **Aucune cascade** pour les associations partagées ou réversibles (`Agence → Vehicule`, `Agence → Employe`, `Vehicule ↔ Equipement`).

### orphanRemoval

- Utilisé uniquement sur `Contrat → Paiement` : retirer un paiement de la liste le supprime en base (même si le contrat n'est pas supprimé).
- Ne pas confondre avec `cascade = REMOVE` : `cascade REMOVE` supprime l'enfant quand le parent est supprimé ; `orphanRemoval` supprime l'enfant quand il est retiré de la collection.

## Conséquences

- **Performance** : LAZY évite de charger des graphes d'objets inutiles. Pour les besoins d'affichage avec associations, utiliser des requêtes JPQL avec `JOIN FETCH` (Atelier 7).
- **Intégrité** : les cascades garantissent que les compositions sont cohérentes (pas de paiement orphelin, pas de contrat sans réservation).
- **Attention** : hors transaction, accéder à une association LAZY peut lever une `LazyInitializationException`. À traiter par des requêtes dédiées (Atelier 7).