"""Analyse d'un audio. Pour l'instant les scores sont simules, la vraie IA viendra plus tard."""
import asyncio
import os
import random
import uuid


class AnalyseImpossible(Exception):
    """L'audio ne peut pas etre note."""


async def analyser(audio: dict) -> dict:
    # faire semblant de travailler (hatta lin nkamlou l motor ai)
    await asyncio.sleep(3)

    if os.getenv("ECHEC_SIMULE") == "true":
        raise AnalyseImpossible("audio inaudible")

    scores = {
        "prononciation": random.randint(50, 95),
        "fluidite": random.randint(50, 95),
        "intonation": random.randint(50, 95),
        "lexique": random.randint(50, 95),
        "grammaire": random.randint(50, 95),
        "coherence": random.randint(50, 95),
    }
    return {
        "analyseId": str(uuid.uuid4()),
        "enregistrementId": audio["enregistrementId"],
        "apprenantId": audio["apprenantId"],
        "langue": audio["langue"],
        "niveau": audio["niveau"],
        "contexte": audio["contexte"],
        "examenId": audio["examenId"],
        **scores,
        "scoreGlobal": round(sum(scores.values()) / 6, 1),
        "niveauEstime": audio["niveau"],
    }