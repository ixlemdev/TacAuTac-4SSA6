"""L'analyse d'un audio, etape par etape."""
import asyncio

import httpx
import numpy as np
from fastembed import TextEmbedding

from app import audio, clients, notation
from app.feedback import rediger

_sens: TextEmbedding | None = None


def charger_modeles():
    """Fait une seule fois, au demarrage du service."""
    global _sens
    audio.charger_whisper()
    _sens = TextEmbedding("sentence-transformers/paraphrase-multilingual-MiniLM-L12-v2")


def ressemblance(texte1: str, texte2: str) -> float:
    """Compare le sens de deux textes : pres de 1 = meme sujet, pres de 0 = rien a voir."""
    a, b = _sens.embed([texte1, texte2])
    return float(np.dot(a, b) / (np.linalg.norm(a) * np.linalg.norm(b)))


async def analyser(demande: dict) -> dict:
    langue, niveau = demande["langue"], demande["niveau"]

    # 1. l'audio est chez MS3
    contenu = await clients.telecharger_audio(demande["enregistrementId"])

    # 2. transcription et mesures, dans un autre fil : l'API continue de repondre pendant le calcul
    ecoute = await asyncio.to_thread(audio.ecouter_audio, contenu, langue)
    texte = ecoute["transcription"]

    # 3. la voix
    scores = {
        "prononciation": notation.score_prononciation(ecoute["mots"]),
        "fluidite": notation.score_fluidite(ecoute["motsParMinute"], ecoute["nbPauses"], ecoute["nbHesitations"],
                                            ecoute["dureeParoleSec"]),
        "intonation": notation.score_intonation(ecoute["variationVoix"]),
        "lexique": notation.score_lexique(texte, langue),
    }

    # 4. la grammaire : sans LanguageTool, le critere reste "non evalue"
    erreurs = []
    try:
        erreurs = await clients.corriger(texte, langue)
        scores["grammaire"] = notation.score_grammaire(len(erreurs), len(ecoute["mots"]))
    except httpx.HTTPError as erreur:
        print("LanguageTool indisponible, grammaire non evaluee :", repr(erreur))

    # 5. le rapport avec la consigne : sans MS2, le critere reste "non evalue"
    try:
        consigne = await clients.lire_consigne(demande["sujetId"])
        proche = await asyncio.to_thread(ressemblance, consigne, texte)
        scores["coherence"] = notation.score_coherence(proche, texte, langue)
    except (httpx.HTTPError, IndexError) as erreur:
        print("contenu-service indisponible, coherence non evaluee :", repr(erreur))

    scores = notation.finaliser(scores, niveau)
    return {
        "transcription": texte,
        "motsParMinute": ecoute["motsParMinute"],
        "nbPauses": ecoute["nbPauses"],
        "nbHesitations": ecoute["nbHesitations"],
        "variationVoix": ecoute["variationVoix"],
        "scores": scores,
        "mots": ecoute["mots"],
        "erreurs": erreurs,
        "feedback": rediger(scores, erreurs, ecoute),
    }
