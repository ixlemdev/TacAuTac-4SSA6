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
| Config Server | Spring Cloud Config, dossier `Backend/config-repo` | 8888 |
| Keycloak | realm `tacautac` | 8180 |
| Kafka | mode KRaft | 9092 |
| MySQL | MS1, MS3, MS4 : un schéma et un utilisateur par service | 3306 |
| H2 (mode fichier) | MS2, MS5, MS6 : base embarquée dans le service, fichiers dans `data/` | |
| MongoDB | base `tacautac_analyse` (MS-IA) | 27017 |
| Docker Compose | lancement global | |

- Interactions (appels synchrones et topics Kafka) : [interactions.png](Documentation/Diagrams/interactions.png)
- Tous les diagrammes : [Documentation/Diagrams](Documentation/Diagrams)
- Dossier technique : [Markdown](Documentation/Dossier_Technique_TacAuTac.md), [Word](Documentation/Dossier_Technique_TacAuTac.docx), [PDF](Documentation/Dossier_Technique_TacAuTac.pdf)

## Structure du dépôt

```
TacAuTac-4SSA6/
├── Backend/                 un projet par microservice : Spring Boot, et Python pour MS-IA
│   ├── profil-service/  contenu-service/  seance-service/  examen-service/
│   ├── progression-service/  notification-service/  analyse-service/
│   ├── eureka-server/       annuaire des microservices (port 8761)
│   ├── api-gateway/         point d'entrée unique (port 8080)
│   └── mysql-init/          scripts SQL des bases MySQL et de leurs utilisateurs
├── Frontend/                application Angular
├── Documentation/
│   ├── Presentation/        support de la présentation
│   ├── Diagrams/            diagrammes (PNG) et leurs sources
│   ├── services/            fiches de conception des microservices (Word)
│   ├── captures/            captures d'écran et extraits de logs des ateliers
│   ├── postman/             collection Postman de l'atelier API Gateway
│   └── Dossier_Technique_TacAuTac.docx 
└── README.md
```

## Lancement

Prérequis : Java 17 pour les services Spring Boot, MySQL démarré dans XAMPP (port 3306) pour MS1, MS3 et MS4, Python 3.12 pour MS-IA. Les services en H2 (MS2, MS5, MS6) n'ont besoin d'aucune base à installer. Maven n'est pas nécessaire : chaque projet Spring Boot contient son Maven Wrapper (`mvnw`).

```bash
cd Backend/seance-service
./mvnw test                                    # test sur H2, sans MySQL
EUREKA_ENABLED=false ./mvnw spring-boot:run    # démarre le service seul
```

- Swagger de chaque service : `http://localhost:<port>/swagger-ui.html`
- Sous Windows : `mvnw.cmd` au lieu de `./mvnw`.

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

- Routes chargées : http://localhost:8080/actuator/gateway/routes
- Configuration statique (adresse écrite en dur, Partie 2) puis dynamique avec Eureka (`lb://`, Partie 3) : voir l'historique git de la branche `atelier/gateway`.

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


## Gestion de projet

Tableau GitHub Projects du dépôt (onglet **Projects** TacAuTac)

## Sources de données

Common Voice (CC0), speechocean762 (CC BY 4.0), L2-ARCTIC (CC BY-NC 4.0), Multilingual LibriSpeech (CC BY 4.0), CECRL volume complémentaire 2020 (Conseil de l'Europe), exemples de sujets DELF (format seulement). Aucune voix d'apprenant réel n'est enregistrée. Détails et licences : section 7 du dossier technique.



