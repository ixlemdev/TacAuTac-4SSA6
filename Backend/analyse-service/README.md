# MS-IA analyse-service (Tac au Tac)

Évaluation automatique d'une prise de parole. Service en **Python 3.12 + FastAPI**, port **8087**, base **MongoDB**, inscrit dans Eureka sous le nom `ANALYSE-SERVICE`.

## Ce qu'il fait

1. Il lit le message `audio.recu` dans Kafka et crée un document `EN_COURS` dans MongoDB.
2. Il télécharge l'audio chez MS3, avec un jeton de service (client Keycloak `analyse-service`).
3. Il écoute, mesure et note. Aucun score n'est tiré au hasard :

| Critère | Comment il est mesuré |
|---|---|
| Prononciation | certitude de **Whisper** pour chaque mot : il hésite quand un mot est mal prononcé |
| Fluidité | mots par minute, silences de plus de 0,6 s, hésitations (« euh ») |
| Intonation | variation de la hauteur de la voix, en demi-tons : près de 0, la voix est monotone |
| Lexique | variété des mots et part de mots peu courants (**wordfreq**) |
| Grammaire | erreurs trouvées par **LanguageTool**, dans notre propre conteneur |
| Cohérence | la réponse traite-t-elle la consigne ? (modèle **bge-reranker** multilingue, qui lit les deux ensemble) et mots de liaison |

4. Il enregistre le résultat et publie `analyse.terminee`, lu par MS3, MS4, MS5 et MS6.

Le formateur peut ensuite ajuster la note (`analyse.validee`). Si l'audio est supprimé, l'analyse l'est aussi (`enregistrement.supprime`).

## Quand quelque chose est en panne

| Panne | Résultat |
|---|---|
| MS-IA arrêté | les audios attendent dans Kafka, ils sont notés au redémarrage |
| MS3 arrêté | 3 tentatives, puis `analyse.echouee` et `audio.recu.DLT` ; l'apprenant peut relancer |
| MS2 ou LanguageTool arrêté | le critère est « non évalué », les autres sont notés |
| Silence, mauvaise langue, fichier illisible | `analyse.echouee` avec la raison |

## Lancement

Avec Docker, depuis `Backend` : `docker compose up -d --build`. Swagger : http://localhost:8080/swagger-ui.html, choisir `analyse-service`.

Tests des calculs :

```bash
docker build -t essai-ia .
docker run --rm -v "$PWD/tests":/srv/tests essai-ia sh -c "pip install -q pytest && python -m pytest tests"
```

## Deux règles comme à un vrai examen

- **Trop court** : moins de 10 secondes ou de 20 mots de parole, l'audio n'est pas noté (`analyse.echouee`, avec la raison).
- **Hors sujet** : la note globale est limitée à 40, même si la voix est parfaite. Le formateur peut lever cette limite en remontant la cohérence.

## Limites

L'évaluation est indicative, le formateur garde la décision finale. Whisper corrige parfois tout seul une petite faute, et le détail par phonème (wav2vec 2.0) du dossier n'est pas fait : ce modèle demande trop de mémoire. Le texte du feedback est construit à partir des scores, sans LLM.
