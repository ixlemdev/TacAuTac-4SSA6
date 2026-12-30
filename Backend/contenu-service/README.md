# MS2 contenu-service (Tac au Tac)

Catalogue pédagogique : banque de sujets d'oral avec leurs questions de relance, et parcours construits par les formateurs (parcours, modules, exercices).
MS2 n'appelle aucun service et prévient les autres par Kafka quand un sujet est créé ou archivé. Il est lu par `seance-service` (MS3) et `examen-service` (MS4), et le sera par `analyse-service` (MS-IA).

## Technologies

Java 17, Spring Boot 3.5.6, Spring Cloud 2025.0.0 (client Eureka, client Config), Spring Data JPA, H2 en mode fichier, Spring Kafka, Spring Security (jetons Keycloak), springdoc OpenAPI, Actuator. Port **8082**.

## Structure

```
src/main/java/com/tacautac/contenu/
├── controller/   SujetController, ParcoursController
├── service/      règles métier et transactions
├── repository/   requêtes JPA
├── entity/       Sujet, QuestionRelance, Parcours, ModuleParcours, Exercice et énumérations
├── dto/          corps des requêtes (validés) et des réponses
├── exception/    exceptions métier et GestionErreurs (format ProblemDetail)
├── messaging/    SujetProducer : envoi des messages Kafka
├── securite/     utilisateur connecté, en-têtes du profil dev, réponses 401 et 403
└── config/       sécurité, OpenAPI, topics Kafka, sujets de départ
```

## Lancer

Seul Java 17 est nécessaire. Sous Windows, dans PowerShell, depuis `Backend/contenu-service` :

```powershell
# seul, sans Keycloak ni Eureka
$env:SPRING_PROFILES_ACTIVE='dev'; $env:EUREKA_ENABLED='false'; .\mvnw.cmd spring-boot:run
```

- Swagger : http://localhost:8082/swagger-ui.html
- Dans IntelliJ : configuration **contenu-service (8082, dev sans Keycloak)** (avec Eureka).
- Avec toute l'application : démarrer Eureka, Keycloak, `contenu-service` sans profil, puis la Gateway. Les routes de MS2 existent déjà dans la Gateway.

### Avec Docker

| Commande (depuis `Backend/contenu-service`) | Démarre |
| --- | --- |
| `docker compose up -d --build` | MS2, Eureka, Gateway, Keycloak, Kafka, Prometheus et Grafana (environ 3 Go de mémoire) |
| `docker compose -f compose.dev.yaml up -d --build` | MS2 seul, sans jeton |

MS2 garde sa propre base H2 dans le volume `donnees-contenu` et ne publie aucun port : on y accède par la Gateway. Si le port 8080 est pris, définir `GATEWAY_PORT`.

`bash verifier.sh` contrôle ensuite toute la chaîne : Eureka, jeton Keycloak, API par la Gateway (collection Postman), Swagger, messages Kafka, Prometheus et Grafana.

**KillerCoda** (playground Ubuntu, mémoire limitée : MS2 seul), une fois la branche sur GitHub :

```bash
git clone -b contenu-projet https://github.com/ixlemdev/TacAuTac-4SSA6.git
cd TacAuTac-4SSA6/Backend/contenu-service
ADRESSE=0.0.0.0 docker compose -f compose.dev.yaml up -d --build
curl http://localhost:8082/api/sujets/1
```

Puis ouvrir le port 8082 dans le menu **Traffic / Ports**, chemin `/swagger-ui.html`.

## Configuration

| Variable | Défaut | Rôle |
| --- | --- | --- |
| `H2_DIR` | `./data` | dossier du fichier `tacautac_contenu.mv.db` |
| `DB_USERNAME`, `DB_PASSWORD` | `sa`, vide | identifiants H2 |
| `EUREKA_ENABLED`, `EUREKA_URL` | `true`, `http://localhost:8761/eureka` | annuaire |
| `KAFKA_BOOTSTRAP` | `localhost:9092` | broker Kafka, facultatif |
| `CONFIG_SERVER_URL` | `http://localhost:8888` | Config Server, facultatif |
| `KEYCLOAK_ISSUER` | `http://localhost:8180/realms/tacautac` | émetteur attendu des jetons |
| `KEYCLOAK_JWK_SET_URI` | `<issuer>/protocol/openid-connect/certs` | clés publiques de Keycloak |

**Base de données** : rien à installer, les tables sont créées au démarrage. Console, en profil `dev` seulement : http://localhost:8082/h2-console, URL JDBC `jdbc:h2:file:./data/tacautac_contenu;MODE=MySQL;DATABASE_TO_LOWER=TRUE`, utilisateur `sa`.

Quatre sujets de départ sont insérés si la base est vide. Une base créée avant cette version garde ses anciens sujets, sans auteur, certification ni relances : pour repartir des sujets de départ, arrêter le service et supprimer le dossier `data/` (tout le contenu saisi est perdu).

## API

Par la Gateway (http://localhost:8080) ou directement sur 8082.

| Méthode | URI | Accès | Codes |
| --- | --- | --- | --- |
| GET | `/api/sujets?langue=&niveau=&type=&certification=&page=&size=` | connecté | 200, 400 |
| GET | `/api/sujets/{id}` | ouvert (voir Sécurité) | 200, 404 |
| GET | `/api/sujets/tirage?langue=&niveau=&certification=` | connecté | 200, 400, 404 |
| POST | `/api/sujets` | FORMATEUR | 201, 400, 403 |
| PUT | `/api/sujets/{id}` | FORMATEUR auteur, ADMIN | 200, 400, 403, 404 |
| DELETE | `/api/sujets/{id}` | FORMATEUR auteur, ADMIN | 204, 403, 404 |
| POST | `/api/parcours` | FORMATEUR | 201, 400, 403 |
| GET | `/api/parcours?langue=&niveauCible=` | connecté | 200, 400 |
| GET | `/api/parcours/{id}` | connecté | 200, 404 |
| PUT, DELETE | `/api/parcours/{id}` | FORMATEUR auteur, ADMIN | 200 ou 204, 400, 403, 404 |
| POST | `/api/parcours/{id}/modules` | FORMATEUR auteur | 201, 400, 403, 404 |
| GET | `/api/modules/{id}` | connecté | 200, 404 |
| PUT, DELETE | `/api/modules/{id}` | FORMATEUR auteur, ADMIN | 200 ou 204, 400, 403, 404 |
| POST | `/api/modules/{id}/exercices` | FORMATEUR auteur | 201, 400, 403, 404 |
| GET | `/api/exercices/{id}` | connecté | 200, 404 |
| PUT, DELETE | `/api/exercices/{id}` | FORMATEUR auteur, ADMIN | 200 ou 204, 400, 403, 404 |
| GET | `/api/exercices/recommandes?critere=&niveau=` | connecté | 200, 400 |

Sans jeton valide, un endpoint protégé répond 401.

**Règles**

- `DELETE` archive le sujet (`actif = false`). Il n'est plus proposé (recherche, tirage, recommandations) mais reste lisible par son identifiant.
- `PUT` remplace tous les champs et toutes les relances.
- `tempsParoleSec` : 10 à 60. `tempsPreparationSec` : 0 à 1800, facultatif.
- Tirage : `langue` et `niveau` obligatoires. `certification` est facultative et comparée exactement, majuscules comprises. Les sujets de départ utilisent `DELF` et `IELTS`, sans le niveau.
- Un exercice exige un sujet existant (sinon 404) et actif (sinon 400).
- Sans `ordre`, un module ou un exercice est placé à la fin ; en modification, il garde sa position.
- Supprimer un parcours supprime ses modules et ses exercices, jamais les sujets.
- Un exercice peut garder un sujet archivé depuis, mais pas en choisir un.
- Recommandations : le niveau est celui du sujet de l'exercice.

### Exemple

```http
POST /api/sujets
Authorization: Bearer <jeton FORMATEUR>
Content-Type: application/json

{"titre":"Au service après-vente","langue":"FR","niveau":"B2","typeTache":"JEU_DE_ROLE",
 "certification":"DELF","consigne":"Convainquez le vendeur d'échanger l'article.",
 "tempsPreparationSec":600,"tempsParoleSec":60,"relances":[{"texte":"Avez-vous une preuve d'achat ?"}]}
```

```http
201 Created
Location: /api/sujets/5

{"id":5,"titre":"Au service après-vente","langue":"FR","niveau":"B2","typeTache":"JEU_DE_ROLE",
 "certification":"DELF","consigne":"Convainquez le vendeur d'échanger l'article.","documentDeclencheur":null,
 "tempsPreparationSec":600,"tempsParoleSec":60,"actif":true,"formateurId":"f0f0f0f0-0001-4000-8000-000000000101",
 "relances":[{"id":6,"texte":"Avez-vous une preuve d'achat ?","ordre":1}]}
```

Les erreurs suivent ProblemDetail (RFC 7807), avec le détail par champ :

```json
{"type":"about:blank","title":"Bad Request","status":400,"detail":"Champs invalides : tempsParoleSec",
 "instance":"/api/sujets","erreurs":{"tempsParoleSec":"doit être inférieur ou égal à 60"}}
```

La recherche renvoie `{"content":[...],"page":{"size":20,"number":0,"totalElements":3,"totalPages":1}}`.

## Sécurité

Le jeton JWT du realm `tacautac` donne l'utilisateur (`sub`) et ses rôles (`realm_access.roles`). L'auteur d'un sujet ou d'un parcours vient du jeton, jamais du corps de la requête. Swagger, `/actuator/health` et `/actuator/info` sont publics.

Le profil `dev` remplace Keycloak par les en-têtes `X-Utilisateur-Id` et `X-Utilisateur-Roles`. Il ne sert qu'en local.

**Écarts avec la fiche de conception**, à lever avec l'équipe :

| Endpoint | Fiche | Ici | Pourquoi |
| --- | --- | --- | --- |
| `GET /api/sujets/{id}` | utilisateur connecté, services | ouvert | `seance-service` appelle sans jeton |
| `GET /api/sujets/tirage` | services seulement | utilisateur connecté | `examen-service` relaie le jeton de l'apprenant |
| CRUD des parcours, modules et exercices | création et lecture | modification et suppression aussi | CRUD complet demandé par la grille |
| Kafka | aucun événement | 2 topics publiés | ajout demandé pour MS2 ; topics à ajouter au dossier technique |

## Événements Kafka

L'atelier « Communication asynchrone » utilise RabbitMQ ; le projet applique le même principe avec Kafka. MS2 est producteur, comme Job dans l'énoncé.

| Topic | Quand | Message (JSON, clé = `sujetId`) | Consommateur |
| --- | --- | --- | --- |
| `sujet.cree` | un sujet est créé | `{"sujetId":5,"titre":"...","langue":"FR","niveau":"B2","typeTache":"DEBAT","certification":"DELF","formateurId":"..."}` | aucun pour l'instant |
| `sujet.archive` | un sujet actif est archivé | `{"sujetId":5,"titre":"...","formateurId":"..."}` | aucun pour l'instant |

- Le message part seulement quand le sujet est sauvegardé en base (`@TransactionalEventListener`).
- L'envoi se fait en arrière-plan : si Kafka est arrêté, l'API répond normalement, mais le message est perdu et l'erreur est écrite dans les logs.
- La lecture d'un sujet reste synchrone (OpenFeign) : MS3 et MS4 ont besoin de la réponse tout de suite.

Voir les messages, avec Docker :

```powershell
docker run -d --name tacautac-kafka -p 9092:9092 apache/kafka:3.9.1
docker exec -it tacautac-kafka /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic sujet.cree --from-beginning
```

## Swagger par la Gateway

http://localhost:8080/swagger-ui.html, choisir **contenu-service (MS2)**, puis **Authorize** avec un jeton Keycloak. La Gateway lit la description sur `/docs/contenu`.

À la fusion : les branches de MS4 et MS6 utilisent aussi la route 9 et l'entrée Swagger 2. Garder toutes les entrées et les renuméroter sans trou.

## Supervision

Prometheus lit `/actuator/prometheus` toutes les 5 s. Grafana affiche le tableau de bord **MS2 contenu-service** sans compte, sur http://localhost:3000 : état du service, requêtes par code HTTP, temps de réponse, erreurs, mémoire, connexions H2 et messages Kafka.

## Intégration continue

[contenu-service.yml](../../.github/workflows/contenu-service.yml) : à chaque push, GitHub Actions lance les tests, puis démarre la version Docker complète et exécute `verifier.sh`.

## Tests

`.\mvnw.cmd test` : 45 tests, sans rien installer (H2 et Kafka en mémoire, faux Keycloak).

Postman : [MS2_contenu-service.postman_collection.json](../../Documentation/postman/MS2_contenu-service.postman_collection.json). Renseigner les comptes du realm de test dans les variables de la collection, puis lancer les dossiers dans l'ordre. Le dossier 0 récupère les jetons.
