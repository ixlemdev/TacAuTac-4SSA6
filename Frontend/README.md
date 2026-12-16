# Tac au Tac - Frontend (Angular)

Pages du MS1 **profil-service** : Mon profil, consentement vocal, groupes, établissements.

## Lancer en local (sans Keycloak)

1. Backend (dans `Backend/profil-service`) :
   `mvnw spring-boot:run -Dspring-boot.run.profiles=dev`  → http://localhost:8081
2. Frontend (dans `Frontend`) :
   `npm install` (une seule fois), puis `npm start`  → http://localhost:4200

`npm start` utilise `proxy.conf.json` : les appels `/api/...` partent vers le port 8081,
donc pas besoin de configurer CORS.

En mode dev, la barre jaune en haut choisit l'utilisateur simulé (APPRENANT, FORMATEUR, ADMIN).
L'intercepteur `core/en-tetes.interceptor.ts` envoie les en-têtes `X-Utilisateur-Id` et `X-Utilisateur-Roles`.

Pour passer par la Gateway (port 8080) : `npm run start:gateway`.

## Organisation

- `src/app/core` : modèles (contrat OpenAPI), service HTTP, intercepteur, utilisateur dev
- `src/app/features/profil` : page Mon profil + consentement
- `src/app/features/groupes` : recherche de groupes, membres, création (ADMIN)
- `src/app/features/etablissements` : création (ADMIN) et groupes d'un établissement

Les autres microservices ajoutent leurs pages dans `src/app/features/<nom>` et une route dans `app.routes.ts`.
