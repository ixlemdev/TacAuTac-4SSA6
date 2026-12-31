# Tac au Tac - Frontend (Angular)

Une seule application pour les trois rôles. Elle parle seulement à la **Gateway** (port 8080), avec le jeton donné par **Keycloak**.

| Rôle | Pages |
|---|---|
| APPRENANT | profil et consentement, s'entraîner, mes séances, résultat, progression, examen blanc, parcours, groupes |
| FORMATEUR | suivi des groupes, écoute et correction de la note, sujets, parcours, groupes |
| ADMIN | établissements, groupes, attestations |
| tous | notifications en direct, préférences, rappel d'entraînement |

## Lancer

Avec toute l'application, depuis `Backend` : `docker compose up -d --build`, puis http://localhost:4200.
Comptes de test : `apprenant1`, `apprenant2`, `formateur1`, `admin1` (mot de passe = nom du compte).

Pour modifier le front, garder le backend dans Docker, puis :

```bash
docker compose -f ../Backend/compose.yaml stop front
npm install
npm start
```

## Comment ça marche

1. `core/session.service.ts` envoie l'utilisateur chez Keycloak (code d'autorisation + PKCE). Le mot de passe n'arrive jamais dans Angular.
2. `core/en-tetes.interceptor.ts` ajoute `Authorization: Bearer <jeton>` à chaque appel `/api`, et renouvelle le jeton avant sa fin (5 minutes).
3. `core/api.service.ts` et `core/profil-api.service.ts` contiennent tous les appels.
4. `core/notifications-direct.service.ts` garde une connexion ouverte avec MS6 (Server-Sent Events) : pas besoin de recharger la page.

Le menu montre seulement les pages du rôle, mais la vraie sécurité est dans les services : ils répondent 403 si le rôle n'est pas le bon.

## Travailler sur profil-service seul, sans Keycloak

Dans `src/environments/environment.ts` : `modeDev: true` et `apiUrl: ''`. Lancer profil-service avec le profil `dev`, puis `npm start`.
La barre jaune en haut choisit l'utilisateur simulé.
