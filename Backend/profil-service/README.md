# MS1 — profil-service

- **Responsable** : Étudiant 1 (_nom à compléter_)
- **Port** : 8081 · **Base** : H2 (mémoire) · **Swagger** : http://localhost:8081/swagger-ui.html
- **Console H2** : http://localhost:8081/h2-console (JDBC URL `jdbc:h2:mem:profildb`, user `sa`, sans mot de passe)

## Responsabilité
Données métier des utilisateurs que Keycloak ne gère pas : langue et niveau cible, niveau actuel,
certification visée, consentement vocal, groupes de formateurs et établissements.
L'authentification (login, mot de passe, rôles) reste dans Keycloak ; on garde seulement `keycloakId` (claim `sub` du JWT).

## Modèle
- `Profil` — keycloakId, nom, prénom, email, rôle, langueCible, niveauActuel, niveauCible, certificationVisee, consentementVocal, dateInscription
- `Groupe` — nom, langue, niveau, formateurId · relation N-N avec `Profil` (table `groupe_membres`)
- `Etablissement` — nom, ville · relation 1-N avec `Groupe`
- Enums : `Role` (APPRENANT, FORMATEUR, ADMIN), `Langue` (FR, EN), `NiveauCECRL` (A2…C2)

## API
| Méthode | URI | Codes |
|---|---|---|
| POST | /api/profils | 201, 400, 409 |
| GET | /api/profils/me | 200, 401 |
| GET | /api/profils/{id} | 200, 404 |
| PUT | /api/profils/{id} | 200, 400, 404 |
| PATCH | /api/profils/{id}/consentement | 204, 404 |
| POST | /api/groupes | 201, 400, 403 |
| POST | /api/groupes/{id}/membres | 204, 404, 409 |
| GET | /api/groupes/{id}/membres | 200, 404 |

## Interactions
- **Appelé en synchrone (OpenFeign)** par seance-service, examen-service, progression-service, notification-service.
- **Consomme** `niveau.estime.maj` (Kafka, publié par progression-service) pour mettre à jour `niveauActuel`.
- N'appelle aucun autre service.

## État (séance 4)
Projet créé, entités et contrat d'API en place. Les endpoints renvoient **501 Not Implemented** :
la logique métier commence en séance 5, après validation de la conception.

## Lancer
```bash
mvn spring-boot:run
```
Eureka, Config Server et Kafka sont optionnels pour démarrer (des erreurs de connexion Eureka dans les logs sont normales s'il n'est pas lancé).
