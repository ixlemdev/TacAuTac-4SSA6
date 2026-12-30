# MS4 · Épreuve orale et attestation

Port 8084, Java 17, Spring Boot 3.5.6, MySQL. La Gateway expose neuf opérations sur huit chemins. La page de démonstration utilise le même hôte que l’API. Elle ne stocke aucun jeton dans le navigateur.

## Reproduire la validation

Depuis Backend/examen-service avec Java 17 et Maven, lancer `mvn clean verify`. Les tests utilisent H2, des identités de test et un broker Kafka KRaft embarqué. Aucun compte Keycloak ni enregistrement réel n’est nécessaire pour cette commande.

- `mvn -Dtest=CommunicationTest test` appelle deux serveurs HTTP simulés via OpenFeign, vérifie le relais du jeton, transmet deux événements dans l’ordre inverse et lit le résultat sur examen.termine. Deux scores de 80 donnent 20/25.
- `mvn -Dtest=ExamenServiceApplicationTests test` vérifie les accès, le parcours REST, les transitions, la panne de MS2, les doublons, le résultat anticipé, la correction, l’échec, la documentation, le QR décodé depuis le PDF et la révocation.

### Démonstration avec les services de l’équipe

1. Démarrer MySQL sur 3306, Eureka sur 8761, la Gateway sur 8080, Keycloak sur 8180, Kafka sur 9092 et Contenu sur 8082. Fournir le profil MS1 si la requête omet la langue ou la certification.
2. Dans PowerShell depuis ce dossier, exécuter `$env:SUJETS_DEMO='1,2,3,4'` puis `mvn spring-boot:run`. Cette liste correspond aux données initiales MS2. Le service tire un sujet actif par langue et niveau parmi ces identifiants. Ce mode ne filtre pas par certification. Supprimer la variable quand MS2 exposera GET /api/sujets/tirage avec langue, niveau et certification.
3. Attendre l’apparition de EXAMEN-SERVICE dans Eureka et le rafraîchissement de la Gateway. Ouvrir [Swagger](http://localhost:8080/swagger-ui.html), choisir examen-service (MS4) et consulter [OpenAPI](http://localhost:8080/docs/examen).
4. Ouvrir [Épreuve blanche](http://localhost:8080/api/examens/demo/index.html) avec un jeton APPRENANT. Créer une épreuve FR, B2, DELF. Démarrer le passage. Le chronomètre local mesure la durée de l’étape. Les dates sont aussi enregistrées en base. Aucune durée éliminatoire n’est imposée.
5. Associer les deux identifiants distincts des enregistrements MS3, puis actualiser le bilan. Le champ examenId et le contexte EXAMEN doivent suivre le dépôt jusqu’à MS-IA. Dans la révision 7bd7d2f, CreationSeanceRequest de MS3 ne reçoit pas encore ces informations. En attendant l’intégration, le test CommunicationTest démontre le flux Kafka. Des identifiants inventés ne déclenchent aucune analyse.
6. Importer Examen.postman_collection.json dans Postman. Fournir learnerToken et adminToken dans un environnement local privé. La collection enregistre les identifiants des réponses 201. Pour reprendre une session existante, régler id et commencer au bilan. Émettre avec ADMIN, télécharger le PDF avec le propriétaire, vérifier publiquement le code, révoquer avec ADMIN puis vérifier à nouveau. Ne jamais publier les jetons.

### Variables et sécurité

| Variable | Utilisation |
| --- | --- |
| DB_HOST, DB_PORT, DB_USERNAME, DB_PASSWORD | Connexion locale par défaut à tacautac_examen sur localhost:3306. Utiliser un compte dédié en équipe. |
| EUREKA_ENABLED, EUREKA_URL | Inscription et découverte. Pour démarrer seul, désactiver Eureka et définir CONTENU_URL et PROFIL_URL pour les appels directs. |
| KAFKA_ENABLED, KAFKA_BOOTSTRAP | Consommateurs et publication activés par défaut. Sans broker, mettre KAFKA_ENABLED à false. |
| KEYCLOAK_ISSUER, KEYCLOAK_JWK_SET_URI | Émetteur exact du JWT et URL des clés publiques accessible depuis MS4. Realm par défaut tacautac. |
| GATEWAY_URL | Adresse de la Gateway utilisée par Swagger et le QR. Pour scanner sur un téléphone, indiquer une adresse accessible depuis celui-ci avant de générer le PDF. |

L’identité provient du champ sub. Les rôles APPRENANT, ADMIN et FORMATEUR proviennent de realm_access.roles. La lecture par un formateur exige le champ apprenants contenant les identifiants autorisés. Configurer ce mapper avec l’équipe Keycloak. À défaut, l’accès aux autres apprenants reste interdit. Le QR public montre le statut, la date, le niveau et la mention indicative sans identifiant personnel.

### Docker Compose

Dans ce dossier, exécuter `mvn clean verify`, puis dans le terminal qui utilise Docker, définir DB_PASSWORD et lancer `docker compose up --build -d`. Sous WSL, utiliser `read -rsp 'Mot de passe MySQL MS4 ' DB_PASSWORD && export DB_PASSWORD`. Conserver la même valeur pour le volume existant. Vérifier [la santé](http://localhost:8084/actuator/health) puis arrêter avec `docker compose down`.

Ce Compose isole MS4 et MySQL et ne publie pas le port MySQL. Pour le réseau commun, relier les conteneurs des autres services, renseigner les URL et activer Eureka et Kafka. Le conteneur ne crée pas de realm, de broker ou de profil utilisateur. Éviter de démarrer simultanément deux instances sur 8084. En cas de fusion, conserver les entrées Swagger des autres équipes et adapter les indices de routes si nécessaire.

## Points à défendre à l’oral

- **Pourquoi Feign et Kafka ?** Le sujet est indispensable pour créer l’épreuve. Feign attend MS2 avec un délai et un circuit breaker. Les analyses peuvent arriver plus tard et dans le désordre. Kafka permet de répondre pendant ce calcul.
- **Pourquoi deux identifiants audio ?** Le message Python ne contient pas le type de partie. À la transition PASSAGE vers EN_ANALYSE, monologueId et interactionId relient chaque résultat à la bonne partie. Un résultat arrivé pendant PASSAGE est conservé en base jusqu’à cette transition.
- **Comment traiter les doublons ?** Verrou sur la session, identifiant d’analyse unique et contrôle de la partie déjà notée. Après validation par le formateur, une correction reçue sur analyse.validee avec analyseId, examenId et scoreGlobal recalcule la note. Une note devenue insuffisante révoque l’attestation.
- **Comment calculer la note ?** Somme des scores sur 100 divisée par 8. Hypothèse pédagogique à confirmer avec l’équipe, réussite à partir de 12,5/25 et estimation d’un niveau inférieur sinon, avec A1 comme plancher. Ce résultat ne constitue pas une certification officielle.
- **Et si Kafka tombe ?** La transaction enregistre le résultat et le message à publier ensemble. Une tâche réessaie toutes les cinq secondes et supprime le message après accusé de réception. La livraison est au moins une fois. MS5 et MS6 doivent tolérer les répétitions et les corrections.
- **Pourquoi 401, 403, 409 et 503 ?** Jeton absent ou invalide, accès interdit à une identité connue, transition ou émission en conflit, dépendance indisponible.
