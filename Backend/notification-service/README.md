# MS6 notification-service (Tac au Tac)

Prévient les utilisateurs de ce qui les concerne. Le service réagit aux événements **Kafka** des autres services et n'est appelé par aucun d'eux.
Spring Boot 3.5, Java 17, H2 en mode fichier, port **8086**.

## Événements lus (groupe `notification-service`)

| Topic | Producteur | Notification créée |
| --- | --- | --- |
| `analyse.terminee` | MS-IA | `FEEDBACK_PRET` |
| `analyse.echouee` | MS-IA | `ANALYSE_ECHOUEE` |
| `analyse.validee` | MS-IA | `NOTE_VALIDEE` |
| `examen.termine` | MS4 | `EPREUVE_TERMINEE` |
| `niveau.estime.maj` | MS5 | `NIVEAU_ATTEINT`, seulement si le niveau monte |
| `alerte.creee` | MS5 | `ALERTE_APPRENANT`, pour chaque formateur de l'apprenant |

- **Doublons** : la contrainte unique (`destinataire_id`, `evenement_source`) garantit une seule notification par événement.
- **Erreurs** : 3 nouveaux essais, puis le message est rangé dans `<topic>.DLT`. Un JSON illisible y va directement.
- **Service arrêté** : les messages attendent dans Kafka et sont lus au redémarrage.

## Appels à profil-service (OpenFeign, trouvé par Eureka)

| Appel | Quand |
| --- | --- |
| `GET /api/groupes?membreId=` | à une alerte, pour trouver les formateurs |
| `GET /api/profils/{id}` | avant un e-mail, pour lire l'adresse |

MS6 s'identifie avec son propre jeton Keycloak (client credentials, rôle `SERVICE`). Resilience4j ouvre le circuit pendant 10 s si la moitié des appels échouent. Si MS1 est en panne, l'e-mail reste en attente et l'alerte part dans `alerte.creee.DLT`.

## Canaux et rappels

- **Temps réel** : Server-Sent Events, actif par défaut.
- **E-mail** : inactif par défaut. Il est enregistré dans la même transaction que la notification, puis envoyé toutes les 30 s (3 tentatives). Il contient le titre et un lien, jamais le score.
- **Rappel d'entraînement** : vérifié chaque minute, une fois par jour au plus, et pas si l'apprenant s'est déjà entraîné ce jour-là.

## API (`/api/notifications`, aussi par la Gateway sur le port 8080)

| Méthode | URI | Rôle |
| --- | --- | --- |
| GET | `/api/notifications?lue=&page=` | mes notifications, les plus récentes d'abord |
| POST | `/api/notifications` | envoyer un message à un utilisateur (rôle `ADMIN`) |
| GET | `/api/notifications/{id}` | une de mes notifications |
| GET | `/api/notifications/compteur` | nombre de non lues |
| GET | `/api/notifications/flux` | temps réel (Server-Sent Events) |
| PATCH | `/api/notifications/{id}` | marquer lue, corps `{"lue":true}` |
| PATCH | `/api/notifications` | tout marquer lu |
| DELETE | `/api/notifications/{id}` | supprimer |
| GET, PUT | `/api/notifications/preferences` | canaux et types désactivés |
| GET, PUT, DELETE | `/api/notifications/rappel` | rappel d'entraînement (rôle `APPRENANT`) |

## Sécurité

Chaque requête porte un jeton JWT du realm `tacautac`. L'utilisateur est le `sub` du jeton et ses rôles viennent de `realm_access.roles`. Swagger, `/actuator/health` et `/actuator/info` sont publics.

Le profil Spring `dev` remplace Keycloak par les en-têtes `X-Utilisateur-Id` et `X-Utilisateur-Roles`, comme dans profil-service. Il ouvre aussi la console H2. Il ne sert qu'aux essais en local.

Le realm de test est dans [keycloak/tacautac-realm.json](keycloak/tacautac-realm.json) : comptes `apprenant1`, `formateur1` et `admin1`, mot de passe identique au nom. Ces comptes et le secret `notification-secret-dev` sont réservés au développement.

## Lancer dans IntelliJ

1. Kafka sur le port 9092.
2. Keycloak sur le port 8180, avec le realm ci-dessus dans `data/import` et l'option `--import-realm`.
3. Pour voir les e-mails : Mailpit, SMTP 1025, page http://localhost:8025
4. `eureka-server`, `profil-service`, puis la configuration **notification-service (8086, Keycloak)**, puis `api-gateway`.
5. Swagger : http://localhost:8086/swagger-ui.html, bouton Authorize. Par la Gateway : http://localhost:8080/swagger-ui.html, choisir `notification-service (MS6)`.

Sans Keycloak : configuration **notification-service (8086, dev sans Keycloak)**, **api-gateway (8080, dev sans Keycloak)** et profil-service en profil `dev`.

## Lancer avec Docker

`docker compose up -d --build` démarre MS6, Kafka, Keycloak, Mailpit, Eureka et la Gateway. profil-service n’y est pas : les e-mails restent en attente et les alertes partent dans le DLT. Pour toute l’application (7 microservices et leurs bases), lancer la même commande depuis `Backend`, avec `Backend/compose.yaml`.

## Tests

`./mvnw test` : 32 tests, sans rien installer (Kafka en mémoire, faux Keycloak et faux profil-service).
