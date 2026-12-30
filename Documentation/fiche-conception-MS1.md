# Fiche de conception : MS1 profil-service

Responsable : Nada Matoussi · Port 8081 · Base MySQL `tacautac_profil` (utilisateur `profil_user`), H2 pour les tests
Nom Eureka : `PROFIL-SERVICE` · Route Gateway : `/api/profils/**`, `/api/etablissements/**`, `/api/groupes/**` vers `lb://PROFIL-SERVICE`

## 1. Responsabilité

Profil d'apprentissage de chaque utilisateur (langue et niveau visés, certification préparée), consentement à l'enregistrement de la voix, organisation pédagogique (établissements, groupes, membres).

User stories couvertes : **US1** (Must), **US11** (Must), **US13** (Should). MS1 sert aussi US2, US4, US7, US8, US9 en répondant aux appels des autres services.

## 2. Modèle de données

Voir le diagramme du dossier technique (section 4.2) et `diagramme-classes-MS1.puml`.

| Entité | Clé | Points clés |
|---|---|---|
| Profil | `id` String = `sub` Keycloak | rôle copié du JWT ; `niveauActuel` copie locale venant de MS5 ; `consentementVocal` false par défaut |
| Etablissement | `id` Long auto | nom, ville |
| Groupe | `id` Long auto | `@ManyToOne` Etablissement ; `formateurId` String (pas de clé étrangère, simple id) ; `@ManyToMany` Profil via table `groupe_membre` |

## 3. Règles métier

1. **Création du profil** : id, nom, prénom, e-mail et rôle sont lus dans le JWT (`sub`, `family_name`, `given_name`, `email`, `realm_access.roles`), jamais dans le corps. Deuxième création : 409.
2. **Consentement** : seul le propriétaire le change. Chaque changement met `dateConsentement` à maintenant. Sans consentement, MS3 refuse de démarrer une séance (la vérification est faite par MS3 via `GET /api/profils/{id}`).
3. **Groupe** : `formateurId` doit désigner un profil existant de rôle FORMATEUR, sinon 400. L'établissement doit exister, sinon 404.
4. **Membres** : seul un profil de rôle APPRENANT peut être ajouté (400 sinon) ; un membre déjà présent donne 409 ; retirer un non-membre donne 404.
5. **Recherche de groupes** : au moins un filtre (`formateurId` ou `membreId`), sinon 400. Les deux ensemble renvoient les groupes communs (utilisé par MS3 pour autoriser la réécoute).
6. **Niveau estimé** : à la réception de `niveau.estime.maj`, si `langue` égale la `langueCible` du profil, `niveauActuel` prend `nouveauNiveau`. Profil inconnu : l'événement est ignoré et journalisé. Le traitement est idempotent (réappliquer le même événement ne change rien).

## 4. Matrice d'accès

| Endpoint | APPRENANT | FORMATEUR | ADMIN | Service (client credentials) |
|---|---|---|---|---|
| POST /api/profils | oui (soi) | oui (soi) | oui (soi) | non |
| GET /api/profils/me | oui | oui | oui | non |
| GET /api/profils/{id} | propriétaire | oui | oui | oui |
| PUT /api/profils/{id} | propriétaire | propriétaire | propriétaire | non |
| PATCH /api/profils/{id}/consentement | propriétaire | propriétaire | propriétaire | non |
| POST /api/etablissements | non | non | oui | non |
| GET /api/etablissements/{id}/groupes | non | oui | oui | non |
| POST /api/groupes | non | non | oui | non |
| GET /api/groupes?formateurId=&membreId= | non | oui | oui | oui |
| GET /api/groupes/{id}/membres | non | formateur du groupe | oui | oui |
| POST /api/groupes/{id}/membres | non | formateur du groupe | oui | non |
| DELETE /api/groupes/{id}/membres/{profilId} | non | formateur du groupe | oui | non |

Les rôles viennent de `realm_access.roles` ; un jeton de service est reconnu par l'absence de rôle métier et la présence d'un rôle technique (par exemple `SERVICE`) à définir avec l'équipe dans le realm.

## 5. Communication

**Appelé en synchrone** (les appelants gèrent les replis Resilience4j) :

| Appelant | Endpoint | Champs utilisés |
|---|---|---|
| MS3 | GET /api/profils/{id} | consentementVocal, niveauActuel |
| MS3 | GET /api/groupes?formateurId=&membreId= | liste non vide = autorisé |
| MS4 | GET /api/profils/{id} | certificationVisee |
| MS5 | GET /api/groupes/{id}/membres | id, nom, prénom, niveaux |
| MS6 | GET /api/profils/{id} | email, prenom |
| MS6 | GET /api/groupes?membreId= | formateurId |

**MS1 n'appelle aucun autre service** (aucun client OpenFeign nécessaire).

**Kafka** : consomme `niveau.estime.maj` (groupe `profil-service`), payload `{apprenantId, langue, ancienNiveau, nouveauNiveau}`. Ne produit aucun événement.

## 6. Erreurs

Format commun `Erreur {timestamp, status, erreur, message, chemin}` renvoyé par un `@RestControllerAdvice` : 400 validation, 401 jeton, 403 accès, 404 introuvable, 409 conflit.

## 7. Points à valider avec l'équipe

- Nom du rôle technique des jetons de service dans Keycloak.
- Format JSON exact de `niveau.estime.maj` avec Ramez (MS5), notamment l'enum de `langue` (FR/EN).
- Que MS3 (Mohamed Islam) et MS6 (Oumayma) acceptent les champs de `ProfilResponse` tels quels.

## 8. Fichiers livrés

- `openapi-profil-service.yaml` : contrat OpenAPI 3.0 (12 opérations, validé).
- `diagramme-classes-MS1.puml` : classes par couche (entity, repository, dto, service, controller, kafka, config).
- `interactions-MS1.puml` : séquence des interactions avec les autres services.
