# MS5 — progression-service (Ramez Hafsi · H2 en mode fichier · Port 8085)

> **Projet :** Tac au Tac — Applications Web Distribuées (AWD, MT-41) · 4SSA6 · ESPRIT · 2026-2027  
> **Dépôt Git :** `TacAuTac-4SSA6`  
> **Responsable :** **Ramez Hafsi**  
> **Sources de référence :** `Dossier_Technique_TacAuTac.docx` (sections 2.4, 3.3, 4.6, 5.1, 5.3, 5.4, 6.2, 6.3) & `contrat-MS5-pour-Ramez (1).md` (Pièce 7)

---

## 1. Rôle et contexte borné (Bounded Context)

`progression-service` (MS5) gère **le suivi dans le temps et le niveau CECRL estimé** de chaque apprenant, **par langue** (`FR`, `EN`).

Responsabilités :
- Conserver l'historique des scores par critère (`prononciation`, `fluidite`, `intonation`, `lexique`, `grammaire`, `coherence` + `scoreGlobal`).
- Estimer le niveau CECRL (`B1`, `B2`, `C1`, `C2`) — **MS5 est la source de vérité du niveau estimé**.
- Détecter les apprenants en difficulté (**US8**) :
  - alerte `BAISSE_SCORE` après une **baisse ≥ 15 points** par rapport à la moyenne précédente ;
  - alerte `INACTIVITE` après **14 jours sans activité** ;
  - alerte `NIVEAU_ATTEINT` lorsque `niveauEstime >= niveauCible`.
- Alimenter les tableaux de bord apprenant (écart cible, moyennes par critère, courbe par période) et formateur (synthèse de groupe avec niveau et tendance `HAUSSE` / `STABLE` / `BAISSE`).
- Publier `niveau.estime.maj` (vers **MS1**, **MS6**) et `alerte.creee` (vers **MS6**).

---

## 2. Base de données : H2 en mode fichier (+ H2 en mémoire pour les tests)

Conformément à la section 5.1 du `Dossier_Technique_TacAuTac.docx` :
- **MySQL** est réservé à MS1, MS3 et MS4.
- **H2 en mode fichier** est la base embarquée de **MS5** (`tacautac_progression`, fichiers persistés dans `data/`, montés sur le volume Docker `ms5_h2_data:/app/data`).
- **H2 en mémoire** est utilisée pour les tests automatisés (`mvn test`).
- **MongoDB** est utilisée par MS-IA (Python 3.12 / FastAPI).

| Profil Spring | SGBD | URL JDBC | Usage |
| :--- | :--- | :--- | :--- |
| *(défaut)* | **H2 (mode fichier)** | `jdbc:h2:file:${H2_DATA_DIR:./data}/tacautac_progression;MODE=MySQL;DB_CLOSE_DELAY=-1;AUTO_SERVER=TRUE` | Exécution locale & Docker (`ms5_h2_data:/app/data`) |
| `h2` | **H2 (en mémoire)** | `jdbc:h2:mem:tacautac_progression;MODE=MySQL` | Tests manuels isolés sans fichier |
| `test` | **H2 (en mémoire)** | `jdbc:h2:mem:tacautac_progression_test;MODE=MySQL` | Tests automatisés (`mvn test`) |

Console H2 : `http://localhost:8085/h2-console`

---

## 3. Modèle de données

![Diagramme de classes MS5](../diagrams/classes-progression-service.png)

### `SuiviApprenant` (`suivi_apprenant`)
Contrainte d'unicité composite : **`UNIQUE(apprenant_id, langue)`** *(un suivi distinct par langue `FR` / `EN`, compatible avec l'appel synchrone MS1 → MS5)*.

| Champ | Type | Contraintes |
| :--- | :--- | :--- |
| `id` | `Long` | PK, AUTO_INCREMENT |
| `apprenantId` | `String` | NOT NULL, réf. MS1 (`sub` Keycloak) |
| `langue` | `Langue` (`FR`, `EN`) | NOT NULL |
| `niveauCible` | `NiveauCecrl` (`B1`..`C2`) | NOT NULL |
| `niveauEstime` | `NiveauCecrl` (`B1`..`C2`) | NULL (calculé) |
| `nbSeances` | `Integer` | NOT NULL, défaut `0` |
| `derniereActivite` | `LocalDateTime` | NULL |

### `HistoriqueScore` (`historique_score`)
| Champ | Type | Contraintes |
| :--- | :--- | :--- |
| `id` | `Long` | PK, AUTO_INCREMENT |
| `suivi` | `SuiviApprenant` | FK `suivi_id`, NOT NULL |
| `analyseId` | `String` | **UNIQUE**, NOT NULL *(idempotence Kafka)* |
| `enregistrementId` | `Long` | réf. MS3 |
| `source` | `SourceScore` (`ENTRAINEMENT`, `EXAMEN`) | NOT NULL |
| `niveauSujet` | `NiveauCecrl` | niveau du sujet évalué |
| `date` | `LocalDateTime` | NOT NULL |
| `prononciation`, `fluidite`, `intonation`, `lexique`, `grammaire`, `coherence` | `Double` | 6 critères CECRL (0 à 100) |
| `scoreGlobal` | `Double` | score moyen pondéré |
| `valideParFormateur` | `boolean` | défaut `false` |

### `Alerte` (`alerte`)
| Champ | Type | Contraintes |
| :--- | :--- | :--- |
| `id` | `Long` | PK, AUTO_INCREMENT |
| `suivi` | `SuiviApprenant` | FK `suivi_id`, NOT NULL |
| `type` | `TypeAlerte` (`BAISSE_SCORE`, `INACTIVITE`, `NIVEAU_ATTEINT`) | NOT NULL |
| `message` | `String` | TEXT |
| `date` | `LocalDateTime` | NOT NULL |
| `traitee` | `boolean` | défaut `false` |

---

## 4. Contrat d'API REST

Swagger UI : `http://localhost:8085/swagger-ui.html`  
Erreurs au format **ProblemDetail (RFC 7807)**.

### Routes exposées via l'API Gateway (`/api/progression/**` → `lb://PROGRESSION-SERVICE`)
| Méthode | URI | Description | Accès |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/progression/apprenants/{id}?langue=` | Niveau estimé, **écart avec la cible**, **moyennes par critère** | propriétaire, FORMATEUR du groupe |
| `POST` | `/api/progression/apprenants/{id}?langue=&niveauCible=` | Initialiser ou récupérer le suivi | propriétaire, services |
| `GET` | `/api/progression/apprenants/{id}/historique?critere=&du=&au=` | **Courbe d'un critère sur une période** | propriétaire, FORMATEUR du groupe |
| `GET` | `/api/progression/apprenants/{id}/alertes?traitee=false` | Alertes d'un apprenant | propriétaire, FORMATEUR du groupe |
| `GET` | `/api/progression/groupes/{id}` | Synthèse d'un groupe : **niveau et tendance** de chaque membre | FORMATEUR du groupe, ADMIN |
| `GET` | `/api/progression/groupes/{id}/alertes?traitee=false` | Alertes des membres d'un groupe | FORMATEUR du groupe |
| `PATCH` | `/api/progression/alertes/{id}` (`{"traitee":true}`) | Marquer une alerte traitée | FORMATEUR du groupe |

### Route inter-services MS1 → MS5 (Pièce 7, via Eureka `progression-service`)
| Méthode | URI | Réponse `200` | Si absent |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/progressions/{apprenantId}/niveau?langue=EN` | `{"apprenantId":"a1","langue":"EN","niveau":"B1"}` | `404` *(fallback MS1 renvoie `null`)* |

---

## 5. Interactions (Synchrone & Asynchrone)

### Appels synchrones (OpenFeign via Eureka + Resilience4j : timeout 3 s, CB 50 % / 10 appels)
| Sens | Partenaire | Endpoint | Comportement si indisponible |
| :--- | :--- | :--- | :--- |
| **Sortant** (MS5 → MS1) | `profil-service` | `GET /api/groupes/{id}/membres` | `200` avec synthèse partielle (`profilServiceDisponible=false`, `"groupe indisponible"`) |
| **Entrant** (MS1 → MS5) | `profil-service` | `GET /api/progressions/{apprenantId}/niveau?langue=...` | Fallback côté MS1 (`null`) ; rempli ensuite par `niveau.estime.maj` |

### Événements Kafka (bus sur `:9092`)
| Sens | Topic | Partenaires | Contenu principal |
| :--- | :--- | :--- | :--- |
| **Consommé** | `analyse.terminee` | MS-IA → MS5 | `analyseId`, `enregistrementId`, `apprenantId`, `langue`, `contexte`, `niveau`, `prononciation`, `fluidite`, `intonation`, `lexique`, `grammaire`, `coherence`, `scoreGlobal` |
| **Consommé** | `analyse.validee` | MS-IA → MS5 | `analyseId`, scores ajustés, `formateurId` |
| **Consommé** | `examen.termine` | MS4 → MS5 | `examenId`, `apprenantId`, `langue`, `certification`, `noteEstimee`, `niveauAtteint` |
| **Consommé** | `enregistrement.supprime` | MS3 → MS5 | `enregistrementId`, `analyseId?`, `apprenantId` (RGPD) |
| **Produit** | `niveau.estime.maj` | MS5 → **MS1, MS6** | `apprenantId`, `langue`, `ancienNiveau`, `nouveauNiveau` |
| **Produit** | `alerte.creee` | MS5 → **MS6** | `alerteId`, `apprenantId`, `type`, `message`, `date` |

---

## 6. Sécurité, configuration et planification

- **SecurityConfig** (`OAuth2 Resource Server` + `@EnableMethodSecurity`) :
  - `/actuator/health/**`, `/actuator/info`, `/v3/api-docs/**`, `/swagger-ui/**`, `/h2-console/**` : **publics**.
  - Routes `/api/progression/apprenants/{id}/**` : accessibles uniquement à l'apprenant propriétaire (`#id == authentication.name`) ou aux rôles `FORMATEUR` / `ADMIN`.
  - Routes `/api/progression/groupes/**` et `PATCH /api/progression/alertes/{id}` : réservées aux rôles `FORMATEUR` / `ADMIN`.
- **Docker & Keycloak :**
  - `issuer-uri` : `${KEYCLOAK_ISSUER_URI:http://localhost:8180/realms/tacautac}`
  - `jwk-set-uri` : `${KEYCLOAK_JWK_SET_URI:http://localhost:8180/realms/tacautac/protocol/openid-connect/certs}` *(dans Docker : `http://keycloak:8080/realms/tacautac/protocol/openid-connect/certs`)*
- **Appel MS5 → MS1 (token de service) :** `FeignAuthInterceptor` obtient un JWT `client_credentials` (`keycloak-service`) via `OAuth2AuthorizedClientManager` pour appeler `profil-service` (avec `spring.cloud.openfeign.circuitbreaker.enabled=true`).
- **Tâche planifiée (`@Scheduled`) :** `InactiviteScheduler` exécute quotidiennement (`0 0 8 * * *`, configurable via `INACTIVITE_CRON`) la détection d'inactivité ≥ 14 jours et publie `alerte.creee`.
