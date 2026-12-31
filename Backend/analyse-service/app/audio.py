"""Ecouter l'audio : Whisper ecrit ce qui est dit, et on mesure la melodie de la voix."""
import io
import re

import numpy as np
from faster_whisper import WhisperModel, decode_audio

from app.config import WHISPER_MODEL
from app.notation import DUREE_MIN_SEC, MOTS_MIN

FREQUENCE = 16000
HESITATIONS = {"euh", "heu", "hum", "hmm", "ben", "bah", "uh", "um", "er", "erm"}


class AnalyseImpossible(Exception):
    """L'audio ne peut pas etre note : recommencer ne changerait rien."""


_whisper: WhisperModel | None = None


def charger_whisper():
    global _whisper
    _whisper = WhisperModel(WHISPER_MODEL, device="cpu", compute_type="int8")


def ecouter_audio(contenu: bytes, langue: str) -> dict:
    """Rend la transcription, les mots avec leur position, et les mesures de la voix."""
    try:
        signal = decode_audio(io.BytesIO(contenu), sampling_rate=FREQUENCE)
    except Exception as erreur:
        raise AnalyseImpossible("fichier audio illisible") from erreur

    verifier_langue(signal, langue)
    segments, _ = _whisper.transcribe(
        signal,
        language=langue.lower(),
        word_timestamps=True,
        # ignorer les silences : sur du silence, Whisper invente du texte
        vad_filter=True,
        condition_on_previous_text=False,
    )
    segments = list(segments)
    mots = regrouper([mot for segment in segments for mot in segment.words or []])
    if not mots:
        raise AnalyseImpossible("aucune parole reconnue")
    debit = mesurer_debit(mots)
    if len(mots) < MOTS_MIN or debit["dureeParoleSec"] < DUREE_MIN_SEC:
        raise AnalyseImpossible(f"réponse trop courte ({len(mots)} mots en {round(debit['dureeParoleSec'])} s) : "
                                f"il faut au moins {MOTS_MIN} mots et {DUREE_MIN_SEC} secondes de parole")
    return {
        "transcription": " ".join(segment.text.strip() for segment in segments),
        "mots": mots,
        "variationVoix": variation_voix(signal),
        **debit,
    }


def verifier_langue(signal: np.ndarray, attendue: str):
    parlee, probabilite, _ = _whisper.detect_language(signal)
    if parlee != attendue.lower() and probabilite > 0.8:
        raise AnalyseImpossible(f"la langue parlée ({parlee.upper()}) n'est pas celle du sujet ({attendue})")


def regrouper(mots) -> list[dict]:
    """Whisper coupe "l'avantage" en deux morceaux : on les recolle. Le score est sa certitude, de 0 a 100."""
    resultat = []
    for mot in mots:
        score = float(mot.probability) * 100
        if resultat and not mot.word.startswith(" "):
            precedent = resultat[-1]
            precedent["mot"] += mot.word
            precedent["finSec"] = round(float(mot.end), 2)
            precedent["scorePrononciation"] = round((precedent["scorePrononciation"] + score) / 2, 1)
        else:
            resultat.append({
                "mot": mot.word.strip(),
                "debutSec": round(float(mot.start), 2),
                "finSec": round(float(mot.end), 2),
                "scorePrononciation": round(score, 1),
            })
    return resultat


def mesurer_debit(mots: list[dict]) -> dict:
    duree = max(mots[-1]["finSec"] - mots[0]["debutSec"], 1)
    silences = [suivant["debutSec"] - mot["finSec"] for mot, suivant in zip(mots, mots[1:])]
    return {
        "dureeParoleSec": round(duree, 1),
        "motsParMinute": round(len(mots) * 60 / duree, 1),
        "nbPauses": sum(1 for silence in silences if silence > 0.6),
        "nbHesitations": sum(1 for mot in mots if re.sub(r"\W", "", mot["mot"].lower()) in HESITATIONS),
    }


def variation_voix(signal: np.ndarray) -> float:
    """Ecart type de la hauteur de la voix, en demi-tons. Pres de 0 : voix monotone (robot)."""
    taille, pas = 640, 320  # fenetres de 40 ms, toutes les 20 ms
    grave, aigu = FREQUENCE // 400, FREQUENCE // 70  # une voix va de 70 a 400 Hz
    seuil = 0.3 * np.sqrt(np.mean(signal ** 2))
    hauteurs = []
    for debut in range(0, len(signal) - taille, pas):
        fenetre = signal[debut:debut + taille]
        if np.sqrt(np.mean(fenetre ** 2)) < seuil:
            continue
        fenetre = fenetre - fenetre.mean()
        # la voix se repete a chaque periode : on cherche le decalage ou le son se ressemble le plus
        ressemblance = np.correlate(fenetre, fenetre, "full")[taille - 1:]
        periode = grave + int(np.argmax(ressemblance[grave:aigu]))
        if ressemblance[0] > 0 and ressemblance[periode] / ressemblance[0] > 0.5:
            hauteurs.append(FREQUENCE / periode)
    if len(hauteurs) < 10:
        return 0.0
    demi_tons = 12 * np.log2(np.array(hauteurs) / np.median(hauteurs))
    # au-dela d'une octave : erreur de mesure, pas une vraie intonation
    demi_tons = demi_tons[np.abs(demi_tons) < 12]
    return round(float(np.std(demi_tons)), 2)
