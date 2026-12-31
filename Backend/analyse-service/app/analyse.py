import asyncio

import httpx
from fastembed.rerank.cross_encoder import TextCrossEncoder

from app import audio, clients, notation
from app.feedback import rediger

_lecteur: TextCrossEncoder | None = None


MODELE_SUJET = "BAAI/bge-reranker-v2-m3-int8"


def charger_modeles():
    """Appele une fois, au demarrage."""
    global _lecteur
    audio.charger_whisper()
    _lecteur = TextCrossEncoder(MODELE_SUJET, threads=2)


def pertinence(consigne: str, reponse: str) -> float:
    """Plus la note est haute, plus la reponse traite la consigne."""
    return float(next(iter(_lecteur.rerank(consigne, [reponse]))))


async def analyser(demande: dict) -> dict:
    langue, niveau = demande["langue"], demande["niveau"]

    contenu = await clients.telecharger_audio(demande["enregistrementId"])

    # hors de la boucle asyncio
    ecoute = await asyncio.to_thread(audio.ecouter_audio, contenu, langue)
    texte = ecoute["transcription"]

    scores = {
        "prononciation": notation.score_prononciation(ecoute["mots"]),
        "fluidite": notation.score_fluidite(ecoute["motsParMinute"], ecoute["nbPauses"], ecoute["nbHesitations"],
                                            ecoute["dureeParoleSec"]),
        "intonation": notation.score_intonation(ecoute["variationVoix"]),
        "lexique": notation.score_lexique(texte, langue),
    }

    # sans LanguageTool : critere non evalue
    erreurs = []
    try:
        erreurs = await clients.corriger(texte, langue)
        scores["grammaire"] = notation.score_grammaire(len(erreurs), len(ecoute["mots"]))
    except httpx.HTTPError as erreur:
        print("LanguageTool indisponible, grammaire non evaluee :", repr(erreur))

    # sans MS2 : critere non evalue
    hors_sujet = False
    try:
        consigne = await clients.lire_consigne(demande["sujetId"])
        sujet = notation.score_sujet(await asyncio.to_thread(pertinence, consigne, texte))
        hors_sujet = sujet < notation.SEUIL_SUJET
        scores["coherence"] = notation.score_coherence(sujet, texte, langue)
    except httpx.HTTPError as erreur:
        print("contenu-service indisponible, coherence non evaluee :", repr(erreur))

    scores = notation.finaliser(scores, niveau, hors_sujet)
    return {
        "transcription": texte,
        "motsParMinute": ecoute["motsParMinute"],
        "nbPauses": ecoute["nbPauses"],
        "nbHesitations": ecoute["nbHesitations"],
        "variationVoix": ecoute["variationVoix"],
        "scores": scores,
        "horsSujet": hors_sujet,
        "mots": ecoute["mots"],
        "erreurs": erreurs,
        "feedback": rediger(scores, erreurs, ecoute, hors_sujet),
    }
