"""Kafka : MS-IA lit audio.recu et enregistrement.supprime, et publie le resultat des analyses."""
import asyncio
import json

from aiokafka import AIOKafkaConsumer, AIOKafkaProducer
from aiokafka.errors import KafkaError
from httpx import HTTPError, HTTPStatusError
from pymongo import ReturnDocument
from pymongo.errors import DuplicateKeyError

from app.analyse import analyser
from app.audio import AnalyseImpossible
from app.base import analyses, maintenant
from app.config import KAFKA_BOOTSTRAP, NB_TENTATIVES_MAX
from app.notation import CRITERES

ecrivain: AIOKafkaProducer | None = None
_verrou = asyncio.Lock()


async def ecouter(topic: str, traiter):
    """Lit un topic sans fin. Si Kafka est arrete, reessaie toutes les 5 secondes."""
    while True:
        lecteur = AIOKafkaConsumer(
            topic,
            bootstrap_servers=KAFKA_BOOTSTRAP,
            group_id="analyse-service",
            auto_offset_reset="earliest",
            # le message est marque "lu" apres le travail : rien n'est perdu si MS-IA s'arrete au milieu
            enable_auto_commit=False,
        )
        try:
            await demarrer_ecrivain()
            await lecteur.start()
            print("MS-IA ecoute", topic)
            async for message in lecteur:
                try:
                    contenu = json.loads(message.value)
                    await traiter(contenu)
                except (ValueError, KeyError, TypeError) as erreur:
                    print("Message illisible, ignore :", message.value, repr(erreur))
                await lecteur.commit()
        except asyncio.CancelledError:
            raise
        except Exception as erreur:
            print(f"{topic} : nouvel essai dans 5 secondes ({erreur!r})")
            await asyncio.sleep(5)
        finally:
            await lecteur.stop()


async def demarrer_ecrivain():
    global ecrivain
    # deux topics sont ecoutes en meme temps : le verrou evite de creer deux ecrivains
    async with _verrou:
        if ecrivain is None:
            nouveau = AIOKafkaProducer(bootstrap_servers=KAFKA_BOOTSTRAP)
            try:
                await nouveau.start()
            except KafkaError:
                await nouveau.stop()
                raise
            ecrivain = nouveau


async def arreter_ecrivain():
    if ecrivain is not None:
        await ecrivain.stop()


async def publier(topic: str, contenu: dict):
    # meme cle = meme apprenant = meme partition : ses messages restent dans l'ordre
    cle = str(contenu["apprenantId"]).encode()
    await ecrivain.send_and_wait(topic, key=cle, value=json.dumps(contenu).encode())
    print("Message envoye dans", topic, ":", contenu)


async def audio_recu(demande: dict):
    print("Audio recu :", demande)
    document = await ouvrir(demande)
    if document["statut"] == "TERMINEE":
        # message recu deux fois : on renvoie le resultat, sans refaire l'analyse
        await publier("analyse.terminee", message_terminee(document))
        return
    if document["statut"] == "ECHEC":
        return

    raison = ""
    for tentative in range(1, NB_TENTATIVES_MAX + 1):
        await analyses.update_one({"_id": document["_id"]}, {"$set": {"nbTentatives": tentative}})
        try:
            resultat = await analyser(demande)
        except AnalyseImpossible as erreur:
            raison = str(erreur)
            break
        except HTTPStatusError as erreur:
            raison = f"seance-service a repondu {erreur.response.status_code}"
            if erreur.response.status_code == 404:
                raison = "enregistrement introuvable"
                break
        except (HTTPError, IndexError):
            # IndexError : aucune instance de MS3 dans Eureka
            raison = "seance-service est indisponible"
        else:
            await terminer(document["_id"], resultat)
            return
        print(f"Tentative {tentative} : {raison}")
        if tentative < NB_TENTATIVES_MAX:
            await asyncio.sleep(3 * tentative)
    else:
        # les 3 tentatives ont echoue : le message est garde a part, pour etre etudie
        await publier("audio.recu.DLT", demande)
    await echouer(document["_id"], raison)


async def ouvrir(demande: dict) -> dict:
    """Cree le document EN_COURS, ou retrouve celui qui existe deja."""
    document = {
        "enregistrementId": demande["enregistrementId"],
        "apprenantId": demande["apprenantId"],
        "sujetId": demande.get("sujetId"),
        "langue": demande["langue"],
        "niveau": demande["niveau"],
        "contexte": demande.get("contexte") or "ENTRAINEMENT",
        "examenId": demande.get("examenId"),
        "partie": demande.get("partie"),
        "statut": "EN_COURS",
        "nbTentatives": 0,
    }
    try:
        await analyses.insert_one(document)
        return document
    except DuplicateKeyError:
        return await analyses.find_one({"enregistrementId": demande["enregistrementId"]})


async def terminer(identifiant, resultat: dict):
    document = await analyses.find_one_and_update(
        {"_id": identifiant},
        {"$set": {**resultat, "statut": "TERMINEE", "raisonEchec": None, "dateAnalyse": maintenant()}},
        return_document=ReturnDocument.AFTER)
    # None : l'apprenant a supprime son audio pendant l'analyse, il n'y a plus personne a prevenir
    if document:
        await publier("analyse.terminee", message_terminee(document))


async def echouer(identifiant, raison: str):
    document = await analyses.find_one_and_update(
        {"_id": identifiant},
        {"$set": {"statut": "ECHEC", "raisonEchec": raison, "dateAnalyse": maintenant()}},
        return_document=ReturnDocument.AFTER)
    if document:
        await publier("analyse.echouee", {**entete(document), "raison": raison})


async def relancer(document: dict):
    """Remet l'audio dans la file : l'analyse suit exactement le meme chemin que la premiere fois."""
    champs = ["enregistrementId", "apprenantId", "sujetId", "langue", "niveau", "contexte", "examenId", "partie"]
    await publier("audio.recu", {champ: document.get(champ) for champ in champs})


async def enregistrement_supprime(message: dict):
    """La transcription est aussi une donnee personnelle : elle part avec l'audio."""
    resultat = await analyses.delete_one({"enregistrementId": message["enregistrementId"]})
    print("Enregistrement supprime :", message, "- analyses effacees :", resultat.deleted_count)


def entete(document: dict) -> dict:
    return {
        "analyseId": str(document["_id"]),
        "enregistrementId": document["enregistrementId"],
        "apprenantId": document["apprenantId"],
        "contexte": document["contexte"],
        "examenId": document["examenId"],
    }


def message_terminee(document: dict) -> dict:
    return {**entete(document), "langue": document["langue"], "niveau": document["niveau"],
            "partie": document["partie"], **notes(document["scores"])}


def message_validee(document: dict) -> dict:
    validation = document["validation"]
    return {**entete(document), **notes(validation["scoresAjustes"]), "formateurId": validation["formateurId"]}


def notes(scores: dict) -> dict:
    return {**{critere: scores[critere] for critere in CRITERES},
            "scoreGlobal": scores["global"], "niveauEstime": scores["niveauEstime"]}
