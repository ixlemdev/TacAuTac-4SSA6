# TacAuTac-4SSA6 : Tac au Tac, plateforme d'entraînement à l'expression orale (FR / EN, CECRL B1 à C2)

Mini-projet du module Applications Web Distribuées (AWD, MT-41), ESPRIT, classe 4SSA6, année 2026-2027.

## Sujet

L'oral est la compétence la plus déterminante aux examens de langue, et la moins entraînée : en classe, chaque apprenant ne parle que quelques minutes, et hors de la classe il n'a presque jamais de retour sur sa prononciation ou sa fluidité.

**Tac au Tac** fait parler l'apprenant depuis son navigateur, analyse chaque prise de parole par intelligence artificielle (transcription, prononciation, fluidité, intonation, lexique, grammaire, cohérence) et le prépare, niveau par niveau, aux certifications orales (DELF, DALF, TCF, Cambridge, IELTS, TOEFL). Le formateur suit ses groupes et garde la décision finale sur les notes.

Acteurs : apprenant, formateur, administrateur d'établissement. L'apprenant est prévenu en temps réel dès que son feedback est prêt et peut programmer des rappels d'entraînement. Les fonctionnalités sont décrites par 17 user stories dans le [dossier technique](Documentation/Dossier_Technique_TacAuTac.docx#25-user-stories).

## Membres

| Membre | Microservice | Port | Base | Fiche de conception |
| --- | --- | --- | --- | --- |
| Nada Matoussi | MS1 `profil-service` | 8081 | MySQL | [Fiche_MS1_profil-service.docx](Documentation/services/Fiche_MS1_profil-service.docx) |
| Aziz Kthiri | MS2 `contenu-service` | 8082 | H2 (fichier) | [Fiche_MS2_contenu-service.docx](Documentation/services/Fiche_MS2_contenu-service.docx) |
| Mohamed Islam Athmani | MS3 `seance-service` | 8083 | MySQL | [Fiche_MS3_seance-service.docx](Documentation/services/Fiche_MS3_seance-service.docx) |
| Adem Chebaane | MS4 `examen-service` | 8084 | MySQL | [Fiche_MS4_examen-service.docx](Documentation/services/Fiche_MS4_examen-service.docx) |
| Ramez Hafsi | MS5 `progression-service` | 8085 | H2 (fichier) | [Fiche_MS5_progression-service.docx](Documentation/services/Fiche_MS5_progression-service.docx) |
| Oumayma Bahba | MS6 `notification-service` | 8086 | H2 (fichier) | [Fiche_MS6_notification-service.docx](Documentation/services/Fiche_MS6_notification-service.docx) |
| Équipe | MS-IA `analyse-service` (microservice avancé commun, en Python / FastAPI) | 8087 | MongoDB | [Fiche_MS-IA_analyse-service.docx](Documentation/services/Fiche_MS-IA_analyse-service.docx) |

## Architecture

![Architecture globale](Documentation/Diagrams/architecture-globale.png)

| Composant | Technologie | Port |
| --- | --- | --- |
| Frontend | Angular + MediaRecorder API | 4200 |
| API Gateway | Spring Cloud Gateway | 8080 |
| Eureka | Spring Cloud Netflix Eureka Server | 8761 |
| Keycloak | realm `tacautac` | 8180 |
| Kafka | mode KRaft | 9092 |
| MySQL | MS1, MS3, MS4 : un schéma et un utilisateur par service | 3306 |
| H2 (mode fichier) | MS2, MS5, MS6 : base embarquée dans le service, fichiers dans `data/` | |
| MongoDB | base `tacautac_analyse` (MS-IA) | 27017 |
| LanguageTool, Mailpit | grammaire (MS-IA), e-mails de test (MS6) | 8010, 8025 |
| Docker Compose ou Kubernetes | lancement global | |

- Interactions (appels synchrones et topics Kafka) : [interactions.png](Documentation/Diagrams/interactions.png)
- Tous les diagrammes : [Documentation/Diagrams](Documentation/Diagrams)
- Dossier technique : [Word](Documentation/Dossier_Technique_TacAuTac.docx)

## Structure du dépôt

```
TacAuTac-4SSA6/
├── Backend/                 un projet par microservice : Spring Boot, et Python pour MS-IA
│   ├── profil-service/  contenu-service/  seance-service/  examen-service/
│   ├── progression-service/  notification-service/  analyse-service/
│   ├── eureka-server/       annuaire des microservices (port 8761)
│   ├── api-gateway/         point d'entrée unique (port 8080)
│   ├── keycloak/            realm tacautac exporté : rôles, clients, comptes de test
│   ├── mysql-init/          scripts SQL des bases MySQL et de leurs utilisateurs
│   ├── compose.yaml         toute l'application avec Docker Compose
│   └── k8s/                 toute l'application avec Kubernetes
├── Frontend/                application Angular
├── Documentation/
│   ├── Diagrams/            diagrammes (PNG) et leurs sources
│   ├── services/            fiches de conception des microservices (Word)
│   ├── captures/            captures d'écran et extraits de logs des ateliers
│   ├── postman/             collections Postman et audio de test
│   └── Dossier_Technique_TacAuTac.docx 
└── README.md
```

## Lancement

Il faut seulement **Docker Desktop** (8 Go de mémoire pour Docker). Ni Java, ni Node, ni MySQL.

```bash
cd Backend
docker compose up -d --build     # la première fois : long, les modèles d'IA sont téléchargés
```

| Adresse | Contenu |
| --- | --- |
| http://localhost:4200 | l'application |
| http://localhost:8080/swagger-ui.html | Swagger des 7 services, par la Gateway |
| http://localhost:8761 | Eureka |
| http://localhost:8180 | Keycloak (`admin` / `admin`) |
| http://localhost:8025 | les e-mails envoyés par MS6 |

Comptes de test : `apprenant1`, `apprenant2`, `formateur1`, `admin1` (mot de passe = nom du compte).

Les microservices, les bases et Kafka ne publient aucun port : on passe toujours par la Gateway. Arrêter : `docker compose down` (avec `-v`, les données sont effacées aussi). Avec Prometheus (9090, MS2 et MS3) et Grafana (3000, MS2) : `docker compose --profile supervision up -d`. Pour voir le contenu des bases dans le navigateur, MySQL (8090), MongoDB (8091) et H2 (8092) : `docker compose --profile bases up -d`.

![Grafana](Documentation/captures/supervision-grafana.png)

### Le scénario complet

| Étape | Qui | Page | Ce qui se passe |
| --- | --- | --- | --- |
| 1 | tous | connexion | Keycloak donne un jeton avec le rôle ; MS1 crée le profil |
| 2 | admin | Établissements, Groupes | MS1 : un établissement, un groupe, son formateur, ses apprenants |
| 3 | formateur | Sujets, Parcours | MS2 : une consigne, puis un exercice sur un critère |
| 4 | apprenant | Mon profil | il accepte l'enregistrement de sa voix, sinon MS3 répond 403 |
| 5 | apprenant | S'entraîner | MS3 demande le profil à MS1 et le sujet à MS2 (OpenFeign), garde l'audio, envoie `audio.recu` (Kafka) |
| 6 | | | MS-IA écoute l'audio, le note (refus sous 10 secondes, 40 au plus si c'est hors sujet) et envoie `analyse.terminee` à MS3, MS4, MS5 et MS6 |
| 7 | apprenant | Résultat | MS6 le prévient en direct ; il lit ses six notes et ses erreurs |
| 8 | formateur | Suivi des groupes | il écoute, corrige la note ; `analyse.validee` met à jour MS3, MS4 et MS5 |
| 9 | apprenant | Examen blanc | MS4 : deux prises de parole, une note sur 25 |
| 10 | admin | Attestations | MS4 délivre un PDF, dont le code se vérifie sans compte |

| Parler au micro | Le résultat, quelques secondes après |
| --- | --- |
| ![Enregistrement](Documentation/captures/front-enregistrement.png) | ![Résultat](Documentation/captures/front-resultat.png) |

| Le formateur suit son groupe | L'examen blanc et son attestation |
| --- | --- |
| ![Suivi](Documentation/captures/front-suivi.png) | ![Examen](Documentation/captures/front-examen-resultat.png) |

**Tester tout le scénario** : collection Postman [Scenario_complet](Documentation/postman/Scenario_complet.postman_collection.json), 36 requêtes par la Gateway. Dans Postman, choisir `reponse-teletravail.wav` dans les trois dépôts d'audio (onglet **Body**). En ligne de commande :

```bash
cd Documentation/postman
docker run --rm --network host -v "$PWD":/etc/newman:ro postman/newman:6-alpine run Scenario_complet.postman_collection.json --working-dir /etc/newman
```

![Résultat du scénario](Documentation/captures/scenario-newman.png)

Des voix prêtes à envoyer sont dans [`Documentation/audios-demo`](Documentation/audios-demo) : une ou deux par sujet, une hors sujet et une trop courte. Elles sont créées par la synthèse vocale de macOS.

**Quand un service est arrêté**

| Service arrêté | Ce qui se passe |
| --- | --- |
| MS-IA | le dépôt est accepté, l'audio attend dans Kafka et il est noté au redémarrage |
| MS1 ou MS2 | MS3 répond 503 en expliquant pourquoi ; la synthèse de MS5 s'affiche sans les membres |
| LanguageTool ou MS2 pendant l'analyse | la note est donnée sans la grammaire ou la cohérence |
| MS3 pendant l'analyse | 3 essais, puis échec ; l'apprenant peut relancer |

## Découverte des services avec Eureka

Atelier « Implémentation Eureka server », réalisé par l'équipe : Nada Matoussi, Aziz Kthiri, Mohamed Islam Athmani, Adem Chebaane, Ramez Hafsi et Oumayma Bahba.

- **Serveur** : `Backend/eureka-server` (Spring Boot 3.5.6, Spring Cloud 2025.0.0), annoté `@EnableEurekaServer`, port 8761. Il ne s'inscrit pas chez lui-même (`eureka.client.register-with-eureka=false`, `eureka.client.fetch-registry=false`).
- **Clients** : chaque microservice Spring Boot est annoté `@EnableDiscoveryClient` et a le même bloc dans son `application.properties` (le MS-IA, en Python, s'inscrit avec `py-eureka-client` au démarrage de FastAPI, voir `Backend/analyse-service/app/main.py`) :

```properties
eureka.client.enabled=${EUREKA_ENABLED:true}
eureka.client.register-with-eureka=true
eureka.client.fetch-registry=true
eureka.client.service-url.defaultZone=${EUREKA_URL:http://localhost:8761/eureka}
eureka.instance.prefer-ip-address=true
```

![Dashboard Eureka](Documentation/captures/eureka-dashboard.png)

*Dashboard Eureka (http://localhost:8761) : les 7 microservices sont inscrits, et `seance-service` tourne en deux instances (ports 8083 et 8093).*

Pour reproduire, lancer chaque commande dans son propre terminal (MySQL démarré) :

```bash
# 1. Serveur Eureka, puis ouvrir http://localhost:8761
cd Backend/eureka-server && ./mvnw spring-boot:run
# 2. Un microservice (les autres se lancent de la même façon, dans leur dossier)
cd Backend/seance-service && ./mvnw spring-boot:run
# 3. Deuxième instance de seance-service sur le port 8093
cd Backend/seance-service && ./mvnw spring-boot:run -Dspring-boot.run.arguments=--server.port=8093
# 4. Vérification : les ports 8083 et 8093 doivent être UP
curl -s http://localhost:8761/eureka/apps/SEANCE-SERVICE | grep -E "<port|<status>"
```

Une instance apparaît dans le dashboard après 30 à 60 secondes. Sans MySQL, `seance-service` peut tourner sur une base en mémoire : `SPRING_PROFILES_ACTIVE=h2 ./mvnw spring-boot:run`. Le MS-IA se lance avec `uvicorn app.main:app --host 0.0.0.0 --port 8087` (voir `Backend/analyse-service/README.md`).

## API Gateway

Atelier n°6 « Implémentation API Gateway », réalisé par l'équipe : Nada Matoussi, Aziz Kthiri, Mohamed Islam Athmani, Adem Chebaane, Ramez Hafsi et Oumayma Bahba.

`Backend/api-gateway` (Spring Cloud Gateway, port **8080**) est le seul point d'entrée du Frontend. Elle s'inscrit dans Eureka et transmet chaque requête au service propriétaire de l'URL, trouvé par son nom (`lb://`).

| Préfixe d'URL | Service |
| --- | --- |
| `/api/profils/**`, `/api/groupes/**`, `/api/etablissements/**` | `lb://profil-service` |
| `/api/sujets/**`, `/api/parcours/**`, `/api/modules/**`, `/api/exercices/**` | `lb://contenu-service` |
| `/api/seances/**`, `/api/enregistrements/**` | `lb://seance-service` (circuit breaker `seanceCB`) |
| `/api/examens/**`, `/api/attestations/**` | `lb://examen-service` |
| `/api/progression/**` | `lb://progression-service` |
| `/api/notifications/**` | `lb://notification-service` |
| `/api/analyses/**` | `lb://analyse-service` (MS-IA, Python) |

- Routes chargées : http://localhost:8080/actuator/gateway/routes (jeton `ADMIN`, ou profil `dev`)
- Sécurité : la Gateway vérifie le jeton Keycloak (realm `tacautac`) et le transmet au service ; sans jeton, elle répond 401. Avec le profil Spring `dev`, aucun jeton n'est demandé
- Configuration statique (adresse écrite en dur, Partie 2) puis dynamique avec Eureka (`lb://`, Partie 3) : voir les commits `ed1dca5` (routes statiques) et `9b359d9` (routes dynamiques).

**Question 2.b : algorithme de load balancing par défaut.** Avec deux instances de `seance-service` (8083 et 8093), les logs de la Gateway montrent pour 10 requêtes : 8083, 8093, 8083, 8093… Chaque instance est choisie à tour de rôle : c'est **Round Robin** (`RoundRobinLoadBalancer`), la stratégie par défaut de Spring Cloud LoadBalancer. Extrait : [gateway-round-robin.txt](Documentation/captures/gateway-round-robin.txt).

**Question 3 : autres algorithmes et Random pour seance-service.** Spring Cloud LoadBalancer propose Round Robin (par défaut) et Random ; on peut aussi filtrer ou pondérer la liste des instances : Weighted (poids par instance), zone préférée (Zone Preference), même instance que la requête précédente (Same Instance / Request-based Sticky Session), et instances en bonne santé seulement (Health Check). Netflix Ribbon offrait aussi Weighted Response Time et Zone Avoidance. Random est appliqué **uniquement** à `seance-service` avec `@LoadBalancerClient(name = "seance-service", configuration = RandomLoadBalancerConfig.class)` (classes `LoadBalancerConfig` et `RandomLoadBalancerConfig`) ; la classe de configuration n'est pas annotée `@Configuration`, sinon elle s'appliquerait à tous les services. Résultat : ordre aléatoire pour seance (32 requêtes vers 8083 et 28 vers 8093 sur 60), alors que le MS-IA lancé en deux instances reste en Round Robin. Extrait : [gateway-random-seance.txt](Documentation/captures/gateway-random-seance.txt).

**Partie 4 : documentation et tests.** Portail Swagger unique : http://localhost:8080/swagger-ui.html (springdoc WebFlux dans la Gateway, qui lit `/docs/seance` et `/docs/analyse`).

![Swagger unifié : seance-service](Documentation/captures/gateway-swagger-seance.png)

![Swagger unifié : MS-IA analyse-service](Documentation/captures/gateway-swagger-analyse.png)

Collection Postman (8 requêtes envoyées à la Gateway, avec un test de statut chacune) : [Atelier_API_Gateway.postman_collection.json](Documentation/postman/Atelier_API_Gateway.postman_collection.json), à importer dans Postman (**Import**), puis **Run collection**.

**Bonus : circuit breaker.** Si `seance-service` ne répond plus, le disjoncteur `seanceCB` s'ouvre et la Gateway renvoie aussitôt un repli (503, « Service seance temporairement indisponible ») ; état visible sur http://localhost:8080/actuator/circuitbreakers. Test CLOSED → OPEN → HALF_OPEN → CLOSED : [gateway-circuit-breaker.txt](Documentation/captures/gateway-circuit-breaker.txt).

Pour tout lancer : Eureka, puis les services (au moins `seance-service` et le MS-IA), puis la Gateway :

```bash
cd Backend/api-gateway && ./mvnw spring-boot:run
```

## Communication synchrone avec OpenFeign

Atelier n°3 « Communication Synchrone avec Eureka et OpenFeign », réalisé par l'équipe : Nada Matoussi, Aziz Kthiri, Mohamed Islam Athmani, Adem Chebaane, Ramez Hafsi et Oumayma Bahba.

L'atelier est appliqué à notre projet : `seance-service` (MS3) joue le rôle de `candidature`. Avant de démarrer une séance, il appelle deux autres microservices par leur nom Eureka, sans URL ni port écrits en dur :

| Client Feign | Service appelé | Endpoint | Données utilisées |
| --- | --- | --- | --- |
| `ProfilClient` | `profil-service` (MS1) | `GET /api/profils/{id}` | existence du profil, `consentementVocal` |
| `ContenuClient` | `contenu-service` (MS2) | `GET /api/sujets/{id}` | `actif`, `langue`, `niveau` |

**API des séances**

| Méthode | URL | Description | Codes |
| --- | --- | --- | --- |
| GET | `/api/seances` | historique paginé, filtres facultatifs `apprenantId`, `sujetId`, `statut`, `page`, `size` | 200, 400, 403 |
| GET | `/api/seances/{id}` | une séance avec le profil et le sujet (2 appels Feign) | 200, 403, 404, 502, 503 |
| POST | `/api/seances` | démarrer une séance (règles ci-dessous) | 201, 400, 403, 404, 409, 502, 503 |
| PUT | `/api/seances/{id}` | changer `dateDebut`, ou clore avec `statut` = `TERMINEE` | 200, 400, 403, 404, 409 |
| PATCH | `/api/seances/{id}/statut` | clore la séance (`{"statut":"TERMINEE"}`) | 200, 403, 404, 409 |
| DELETE | `/api/seances/{id}` | supprimer la séance et ses enregistrements | 204, 403, 404 |

**Règles vérifiées au démarrage d'une séance**

| Règle | Sinon |
| --- | --- |
| le profil de l'apprenant existe | 404 |
| l'apprenant a donné son consentement vocal | 403 |
| le sujet existe | 404 |
| le sujet est actif | 409 |
| pas d'autre séance `EN_COURS` du même apprenant sur ce sujet | 409 |
| `dateDebut` n'est pas dans le futur | 400 |

L'atelier demande une contrainte d'unicité sur le couple. Ici un apprenant peut refaire un sujet une fois sa séance terminée : la règle porte donc seulement sur les séances `EN_COURS`, et elle est vérifiée dans `SeanceService`.

**Erreurs distantes** (classes du package `exception`)

| Situation | Exception | Réponse |
| --- | --- | --- |
| profil ou sujet introuvable | `RessourceIntrouvableException`, créée par notre `ErrorDecoder` à partir du 404 | 404 |
| service arrêté, absent d'Eureka ou trop lent (plus de 3 s) | `ServiceIndisponibleException`, créée par le fallback Feign | 503 |
| JSON illisible pour le DTO | `DecodeException` | 502 |

![Dashboard Eureka](Documentation/captures/feign-eureka-dashboard.png)

*Dashboard Eureka pendant les tests : `profil-service` tourne en deux instances (8081 et 8091). `contenu-service` et `seance-service` sont ici sur les ports de test 8092 et 8093.*

**Résultat des 6 tests de l'atelier**

| 1. POST réussi (201) | 2. Doublon refusé (409) |
| --- | --- |
| ![POST 201](Documentation/captures/feign-post-201.png) | ![POST 409](Documentation/captures/feign-post-409.png) |

| 3. Sujet désactivé (409) | 4. Apprenant inexistant (404) |
| --- | --- |
| ![Sujet désactivé 409](Documentation/captures/feign-post-409-sujet-inactif.png) | ![POST 404](Documentation/captures/feign-post-404.png) |

| 5. `profil-service` arrêté (503) | Séance enrichie avec le profil et le sujet (200) |
| --- | --- |
| ![POST 503](Documentation/captures/feign-post-503.png) | ![GET séance](Documentation/captures/feign-get-seance.png) |

6. Appels Feign visibles dans la console de `seance-service` :

![Appels Feign dans la console](Documentation/captures/feign-appels-console.png)

**Bonus**

- **Deux instances de `profil-service`** : les 10 appels Feign vont tour à tour vers 8081 et 8091 (round robin).

  ![Round robin](Documentation/captures/feign-round-robin.png)

- **Resilience4j et fallback Feign** : `ProfilClientFallback` et `ContenuClientFallback`. Si la moitié des derniers appels échoue, le circuit s'ouvre et le service en panne n'est plus appelé pendant 10 s. État visible sur http://localhost:8083/actuator/circuitbreakers, ici avec `profil-service` arrêté :

  ![Circuit ouvert](Documentation/captures/feign-circuit-breaker.png)

- **`ErrorDecoder` personnalisé** : `DecodeurErreursFeign` transforme les 404 distants en exception métier.

**Lancer la démonstration**, une commande par terminal. L'API de `profil-service` était alors sur la branche `profil-service` de Nada : on la récupérait dans un dossier à part.

```bash
git fetch && git worktree add ../tacautac-profil origin/profil-service
# 1. Eureka
cd Backend/eureka-server && ./mvnw spring-boot:run
# 2. profil-service, profil "dev" : base H2 en mémoire, sans Keycloak
cd ../tacautac-profil/Backend/profil-service && SPRING_PROFILES_ACTIVE=dev EUREKA_CLIENT_ENABLED=true sh mvnw spring-boot:run -Dlombok.version=1.18.42
# 3. contenu-service
cd Backend/contenu-service && ./mvnw spring-boot:run
# 4. seance-service (h2 : sans MySQL)
cd Backend/seance-service && SPRING_PROFILES_ACTIVE=h2 ./mvnw spring-boot:run
```

Le profil `dev` démarre avec une base vide : créer un profil et donner son consentement, puis démarrer une séance (attendre environ une minute que les services se voient dans Eureka).

```bash
ID=a1b2c3d4-0001-4000-8000-000000000001
curl -X POST http://localhost:8081/api/profils -H 'Content-Type: application/json' -H "X-Utilisateur-Id: $ID" -H 'X-Utilisateur-Roles: APPRENANT' -H 'X-Utilisateur-Nom: Ben-Ali' -H 'X-Utilisateur-Prenom: Sara' -H 'X-Utilisateur-Email: sara@example.com' -d '{"langueCible":"FR","niveauCible":"B2"}'
curl -X PATCH http://localhost:8081/api/profils/$ID/consentement -H 'Content-Type: application/json' -H "X-Utilisateur-Id: $ID" -H 'X-Utilisateur-Roles: APPRENANT' -d '{"consentementVocal":true}'
curl -i -X POST http://localhost:8083/api/seances -H 'Content-Type: application/json' -d "{\"apprenantId\":\"$ID\",\"sujetId\":1}"
```

Ces commandes datent d'avant l'atelier Keycloak. Depuis, `seance-service` demande un jeton et appelle les autres services avec un jeton de service : pour lancer la démonstration actuelle, voir [Docker et Docker Compose](#docker-et-docker-compose).

## Communication asynchrone avec Kafka

Atelier « Communication asynchrone », réalisé par l'équipe : Nada Matoussi, Aziz Kthiri, Mohamed Islam Athmani, Adem Chebaane, Ramez Hafsi et Oumayma Bahba.

L'énoncé utilise RabbitMQ. Nous appliquons le même principe avec Kafka, le bus d'événements prévu par l'architecture du projet. Une analyse audio est longue : `seance-service` (MS3) prévient `analyse-service` (MS-IA) par un message et répond tout de suite à l'apprenant.

| Énoncé (RabbitMQ) | Notre projet (Kafka) |
| --- | --- |
| Job, producteur | `seance-service`, en Java (`KafkaTemplate`) |
| Candidat, consommateur | `analyse-service`, en Python (`aiokafka`) |
| queue `jobQueue` | topic `audio.recu` |
| `RabbitTemplate`, `@RabbitListener` | `KafkaTemplate`, `@KafkaListener` |

**Les topics**

| Topic | Producteur | Consommateur | Quand |
| --- | --- | --- | --- |
| `audio.recu` | `seance-service` | `analyse-service` | un audio est déposé |
| `analyse.terminee` | `analyse-service` | MS3, MS4, MS5, MS6 | l'audio a reçu ses scores |
| `analyse.echouee` | `analyse-service` | MS3, MS4, MS6 | l'audio n'a pas pu être analysé |
| `analyse.validee` | `analyse-service` | MS3, MS4, MS5, MS6 | le formateur a validé ou corrigé la note |
| `enregistrement.supprime` | `seance-service` | MS-IA, MS5 | un audio est supprimé |
| `examen.termine` | `examen-service` | MS5, MS6 | une épreuve est notée |
| `niveau.estime.maj` | `progression-service` | MS1, MS6 | le niveau estimé a changé |
| `alerte.creee` | `progression-service` | MS6 | un apprenant est en difficulté, ou a atteint son niveau |
| `sujet.cree`, `sujet.archive` | `contenu-service` | personne pour l'instant | un sujet est créé ou archivé |
| `audio.recu.DLT` | `analyse-service` | personne | l'analyse a échoué 3 fois, le message est mis de côté |

Les messages sont en JSON simple, lisible en Java comme en Python. Ils contiennent l'identifiant de l'enregistrement, jamais le fichier audio.

Pendant cet atelier, les scores étaient simulés. Depuis, `analyse-service` fait une vraie analyse de la voix : voir [son README](Backend/analyse-service/README.md).

**API des enregistrements**

| Méthode | URL | Description | Codes |
| --- | --- | --- | --- |
| POST | `/api/seances/{id}/enregistrements` | déposer un audio (`fichier`, `dureeSec`) | 202, 400, 404, 409, 413, 415 |
| GET | `/api/seances/{id}/enregistrements` | audios d'une séance, avec leur statut et leur score | 200, 404 |
| GET | `/api/enregistrements/{id}/audio` | réécouter ou télécharger l'audio | 200, 403, 404 |
| DELETE | `/api/enregistrements/{id}` | supprimer un audio et son fichier | 204, 403, 404 |

**1. Dépôt d'un audio** : la réponse est `202 Accepted`, car l'analyse n'est pas encore faite.

![Dépôt 202](Documentation/captures/kafka-depot-202.png)

**2. La boucle complète** : l'audio passe de `EN_ATTENTE` à `TERMINEE`, et la séance de `EN_ANALYSE` à `ANALYSEE`.

![Boucle complète](Documentation/captures/kafka-boucle.png)

**3. Test de la communication asynchrone** : `analyse-service` est arrêté pendant le dépôt. Le message attend dans Kafka et il est traité au redémarrage.

![MS-IA arrêté puis redémarré](Documentation/captures/kafka-msia-eteint.png)

**4. Échec de l'analyse** : la séance passe en `ECHEC_ANALYSE`.

![Échec](Documentation/captures/kafka-echec.png)

**5. Suppression d'un audio** : le fichier et la ligne en base sont effacés, et un message prévient les autres services.

![Suppression](Documentation/captures/kafka-suppression.png)

*Pendant les captures, `seance-service` est sur le port de test 8093.*

**Deux règles dans `seance-service`**

- Le message part seulement quand l'enregistrement est sauvegardé en base (`@TransactionalEventListener`).
- Un résultat reçu deux fois n'est pris en compte qu'une fois (consommateur idempotent).

**Limite connue** : si Kafka est arrêté pendant le dépôt, l'audio reste `EN_ATTENTE` (`audio.recu` n'est pas renvoyé).

**Lancer la démonstration**, une commande par terminal, avec Docker démarré (depuis l'atelier Keycloak, un jeton est demandé : voir plutôt [Docker et Docker Compose](#docker-et-docker-compose)) :

```bash
# 1. Kafka (les fois suivantes : docker start tacautac-kafka)
docker run -d --name tacautac-kafka -p 9092:9092 apache/kafka:3.9.1
# 2. Eureka
cd Backend/eureka-server && ./mvnw spring-boot:run
# 3. seance-service (h2 : sans MySQL), une seule instance
cd Backend/seance-service && SPRING_PROFILES_ACTIVE=h2 ./mvnw spring-boot:run
# 4. analyse-service (ajouter ECHEC_SIMULE=true devant .venv pour tester l'échec)
cd Backend/analyse-service && .venv/bin/pip install -r requirements.txt && .venv/bin/uvicorn app.main:app --host 0.0.0.0 --port 8087
```

Puis déposer un audio et regarder son statut quelques secondes après :

```bash
curl -i -F "fichier=@mon-audio.wav;type=audio/wav" -F dureeSec=4 http://localhost:8083/api/seances/1/enregistrements
curl http://localhost:8083/api/seances/1/enregistrements
```

## Sécurité avec Keycloak

Ateliers « Sécurisation d'une API Gateway avec Keycloak » et « Sécurisation d'un microservice », appliqués à la Gateway et à `seance-service` (MS3). La sécurité de la Gateway vient du travail d'Oumayma Bahba (branche `notification-projet`).

Un utilisateur se connecte auprès de Keycloak et reçoit un jeton JWT, signé, valable 5 minutes. Il l'envoie à chaque requête. La Gateway le vérifie, puis le transmet au microservice, qui le vérifie aussi et regarde le rôle.

| Énoncé | Notre projet |
| --- | --- |
| realm `JobBoardKeycloack` | realm `tacautac`, exporté dans [`Backend/keycloak/tacautac-realm.json`](Backend/keycloak/tacautac-realm.json) |
| client `gateway` | client `gateway` (Client Credentials) |
| client `candidat-service` | client `seance-service` : il sert à tester avec un utilisateur, et à MS3 pour obtenir son jeton de service |
| rôles `user` et `admin` | rôles du realm : `APPRENANT`, `FORMATEUR`, `ADMIN`, et `SERVICE` pour les appels entre microservices |
| utilisateurs Ahmed et Amine | `apprenant1`, `apprenant2`, `formateur1`, `admin1` (mot de passe = nom, comptes de test seulement) |

**Qui peut faire quoi dans `seance-service`**

| Action | APPRENANT | FORMATEUR | ADMIN | SERVICE (MS-IA) |
| --- | --- | --- | --- | --- |
| démarrer une séance, déposer un audio | oui, à son nom | non | non | non |
| modifier, clore, supprimer | ses séances | non | non | non |
| lire une séance | ses séances | apprenants de ses groupes | toutes | non |
| écouter un audio | ses audios | apprenants de ses groupes | tous | oui |

- Sans jeton, ou avec un jeton faux ou expiré : **401**. Avec un jeton valide mais pas le droit : **403**.
- L'apprenant est lu dans le jeton, jamais dans la requête : personne ne peut ouvrir une séance au nom d'un autre.
- Les groupes d'un formateur sont demandés à `profil-service`. S'il est arrêté : 503, et l'écoute est refusée.
- Publics : Swagger, `/actuator/health` et `/actuator/info`. Les autres endpoints Actuator sont réservés à ADMIN.
- `CorsConfig` autorise le Front (http://localhost:4200) à appeler la Gateway depuis le navigateur.

![Swagger avec le bouton Authorize](Documentation/captures/keycloak-swagger-seance.png)

## Docker et Docker Compose

Ateliers « Micro Service avec Docker » et « Application multi-conteneurs ».

`seance-service`, `eureka-server`, `api-gateway` et `analyse-service` ont chacun leur `Dockerfile`. Le jar est fabriqué dans un premier conteneur Maven : il n'y a ni Java ni Maven à installer.

**`seance-service` seul** (base en mémoire, port 8093 de la machine vers le port 8083 du conteneur) :

```bash
cd Backend/seance-service
docker build -t seance-service .
docker run -d -p 8093:8083 --name seanceContainer -e SPRING_PROFILES_ACTIVE=h2 -e EUREKA_ENABLED=false -e SPRING_KAFKA_LISTENER_AUTO_STARTUP=false -e SPRING_KAFKA_ADMIN_AUTO_CREATE=false seance-service
```

**Tout ce qu'il faut à MS3, en une commande** ([`docker-compose.yml`](Backend/seance-service/docker-compose.yml) : MySQL, Kafka, Keycloak, Eureka, Gateway, MS1, MS2, MS3, MS-IA) :

```bash
cd Backend/seance-service
docker compose up -d --build     # attendre environ une minute que les services soient dans Eureka
docker compose down              # arrêter ; ajouter -v pour effacer aussi la base et les audios
```

| Adresse | Contenu |
| --- | --- |
| http://localhost:8761 | dashboard Eureka |
| http://localhost:8080/swagger-ui.html | Swagger de tous les services, par la Gateway |
| http://localhost:8180 | Keycloak (`admin` / `admin`) |

Seuls ces trois ports sont ouverts : MS3 n'est accessible que par la Gateway. `depends_on` et `healthcheck` font démarrer chaque service quand ceux dont il a besoin sont prêts. La base et les audios sont dans des volumes : ils survivent à un redémarrage.

![Eureka sous Docker](Documentation/captures/docker-eureka.png)

**Tests** : collection Postman [Ateliers_Keycloak_Docker_MS3](Documentation/postman/Ateliers_Keycloak_Docker_MS3.postman_collection.json), 34 requêtes envoyées à la Gateway, des jetons jusqu'au score de MS-IA. Dans Postman, avant de lancer la collection : ouvrir « Deposer l'audio », onglet **Body**, choisir `voix-test.wav` sur la ligne `fichier`, puis enregistrer la requête. Sans ce fichier, le dépôt répond 400 et les requêtes suivantes échouent aussi. En ligne de commande :

```bash
cd Documentation/postman
docker run --rm --network host -v "$PWD":/etc/newman:ro postman/newman:6-alpine run Ateliers_Keycloak_Docker_MS3.postman_collection.json --working-dir /etc/newman
```

![Parcours complet](Documentation/captures/keycloak-parcours-newman.png)

**Docker Hub** : l'image de `seance-service` est publiée sur [ixlem/seance-service](https://hub.docker.com/r/ixlem/seance-service), pour les processeurs Intel et ARM (un Mac récent est en ARM, la plupart des serveurs sont en Intel).

```bash
docker login
cd Backend/seance-service && docker buildx build --platform linux/amd64,linux/arm64 -t ixlem/seance-service:1.0 --push .
```

Sur n'importe quelle machine avec Docker, sans le code :

```bash
docker run -d -p 8083:8083 --name seanceContainer -e SPRING_PROFILES_ACTIVE=h2 -e EUREKA_ENABLED=false -e SPRING_KAFKA_LISTENER_AUTO_STARTUP=false -e SPRING_KAFKA_ADMIN_AUTO_CREATE=false ixlem/seance-service:1.0
```

## Kubernetes

Docker Compose lance des conteneurs sur **une** machine. Kubernetes fait la même chose, et en plus il **surveille** : on lui dit « je veux 2 `seance-service` », et il en recrée un dès qu'il en manque.

```bash
cd Backend
docker compose build      # fabriquer les images, si ce n'est pas déjà fait
./k8s/demarrer.sh         # crée le cluster, y copie les images et lance tout
```

Le script crée un petit cluster (k3s) dans un seul conteneur Docker. Les adresses sont les mêmes qu'avec Compose, donc une seule des deux versions tourne à la fois.

| Docker Compose | Kubernetes ([`Backend/k8s`](Backend/k8s)) |
| --- | --- |
| un service dans `compose.yaml` | un **Deployment** (combien de copies, quelle image) et un **Service** (une adresse fixe) |
| MySQL, MongoDB, Kafka | un **StatefulSet** : le pod garde son nom et son disque |
| `environment` | une **ConfigMap** pour les réglages, un **Secret** pour les mots de passe |
| `volumes` | un **PersistentVolumeClaim** |
| `ports` | un Service de type **LoadBalancer** |
| `healthcheck` | **readinessProbe** (prêt à recevoir des demandes) et **livenessProbe** (sinon il est relancé) |
| `depends_on` | un **initContainer** qui attend que les autres répondent |

Résultats de nos essais avec 2 copies de `seance-service` : 200 demandes réparties à peu près en deux moitiés (101 et 99), aucune demande perdue quand une copie est tuée ou pendant une mise à jour, et les données restent quand MySQL est tué.

![Pods et services](Documentation/captures/kubernetes-pods.png)

![Eureka dans le cluster](Documentation/captures/kubernetes-eureka.png)

**Voir et piloter les pods sans commande** : l'application gratuite [Headlamp](https://headlamp.dev) (`brew install --cask headlamp` sur Mac) trouve le cluster `tacautac` toute seule après `demarrer.sh`. Elle montre l'état, le processeur et la mémoire de chaque pod, et permet de supprimer un pod, d'ajouter une copie ou de redémarrer un service avec un bouton.

![Pods et consommation dans Headlamp](Documentation/captures/kubernetes-headlamp.png)

**À essayer** (`export KUBECONFIG=$PWD/k8s/kubeconfig.yaml` d'abord) :

```bash
kubectl -n tacautac get pods -o wide                                 # tout ce qui tourne
kubectl -n tacautac delete $(kubectl -n tacautac get pods -l app=seance-service -o name | head -1)   # tuer une copie de MS3 : une autre arrive
kubectl -n tacautac scale deployment seance-service --replicas=3     # une copie de plus, visible dans Eureka
kubectl -n tacautac rollout restart deployment seance-service        # mise à jour sans coupure
```

Si le cluster intégré de Docker Desktop est activé (Settings, Kubernetes), `kubectl apply -k .` suffit en principe ; nous avons testé avec le script.

## Gestion de projet

Tableau GitHub Projects du dépôt (onglet **Projects** TacAuTac)

## Sources de données

Common Voice (CC0), speechocean762 (CC BY 4.0), L2-ARCTIC (CC BY-NC 4.0), Multilingual LibriSpeech (CC BY 4.0), CECRL volume complémentaire 2020 (Conseil de l'Europe), exemples de sujets DELF (format seulement). Aucune voix d'apprenant réel n'est enregistrée. Détails et licences : section 7 du dossier technique.



