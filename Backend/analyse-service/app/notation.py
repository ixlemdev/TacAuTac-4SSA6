"""Transformer les mesures en scores de 0 a 100. Que du calcul : rien n'est tire au hasard."""
import re

from wordfreq import zipf_frequency

NIVEAUX = ["B1", "B2", "C1", "C2"]
CRITERES = ["prononciation", "fluidite", "intonation", "lexique", "grammaire", "coherence"]

CONNECTEURS = {
    "FR": ["d'abord", "ensuite", "puis", "enfin", "cependant", "mais", "pourtant", "parce que", "car", "donc",
           "par exemple", "en conclusion", "en revanche", "de plus", "c'est pourquoi", "alors que", "pour conclure"],
    "EN": ["first", "then", "finally", "however", "but", "because", "so that", "therefore", "for example",
           "in conclusion", "moreover", "on the other hand", "although", "also", "to sum up", "secondly"],
}


def echelle(valeur: float, bas: float, haut: float) -> float:
    """bas donne 0, haut donne 100, et proportionnel entre les deux."""
    return max(0.0, min(100.0, (valeur - bas) / (haut - bas) * 100))


def score_prononciation(mots: list[dict]) -> float:
    """Whisper hesite quand un mot est mal prononce : sa certitude moyenne sert de mesure."""
    return echelle(sum(mot["scorePrononciation"] for mot in mots) / len(mots), 40, 95)


def score_fluidite(mots_par_minute: float, pauses: int, hesitations: int, duree_sec: float) -> float:
    if mots_par_minute < 110:
        debit = echelle(mots_par_minute, 40, 110)
    else:
        debit = 100 - echelle(mots_par_minute, 190, 280)
    minutes = max(duree_sec / 60, 0.25)
    regularite = max(0.0, 100 - 4 * pauses / minutes - 6 * hesitations / minutes)
    return 0.6 * debit + 0.4 * regularite


def score_intonation(variation: float) -> float:
    return echelle(variation, 0.5, 3.5)


def decouper(texte: str) -> list[str]:
    return re.findall(r"[a-zà-öø-ÿœæ]+", texte.lower())


def score_lexique(texte: str, langue: str) -> float:
    """Variete (mots differents) et richesse (part de mots moins courants)."""
    mots = decouper(texte)
    fenetres = [mots[i:i + 40] for i in range(max(1, len(mots) - 39))]
    variete = sum(len(set(f)) / len(f) for f in fenetres) / len(fenetres)
    differents = set(mots)
    recherches = [m for m in differents if len(m) > 3 and zipf_frequency(m, langue.lower()) < 5]
    richesse = len(recherches) / len(differents)
    return (0.5 * echelle(variete, 0.4, 0.8) + 0.5 * echelle(richesse, 0, 0.35)) * longueur(mots)


def score_grammaire(nb_erreurs: int, nb_mots: int) -> float:
    return max(0.0, 100 - 6 * nb_erreurs * 100 / max(nb_mots, 20))


def score_coherence(ressemblance: float, texte: str, langue: str) -> float:
    """Le sujet est-il traite (ressemblance de sens avec la consigne) et les idees sont-elles reliees ?"""
    phrase = " " + re.sub(r"[^\w']+", " ", texte.lower().replace("’", "'")) + " "
    liens = sum(1 for connecteur in CONNECTEURS[langue] if f" {connecteur} " in phrase)
    # relier ses idees ne rapporte rien si elles sont hors sujet : on multiplie au lieu d'additionner
    sujet = echelle(ressemblance, 0.25, 0.6)
    return sujet * (0.7 + 0.1 * min(liens, 3)) * longueur(decouper(texte))


def longueur(mots: list[str]) -> float:
    """Une reponse de deux phrases ne montre pas assez pour avoir la note maximale."""
    return 0.5 + 0.5 * min(1.0, len(mots) / 50)


def finaliser(scores: dict, niveau: str) -> dict:
    """Ajoute le score global (moyenne des criteres evalues) et le niveau estime."""
    scores = {critere: None if scores.get(critere) is None else round(scores[critere], 1) for critere in CRITERES}
    evalues = [score for score in scores.values() if score is not None]
    scores["global"] = round(sum(evalues) / len(evalues), 1)
    rang = NIVEAUX.index(niveau)
    if scores["global"] >= 80:
        rang += 1
    elif scores["global"] < 50:
        rang -= 1
    scores["niveauEstime"] = NIVEAUX[max(0, min(rang, len(NIVEAUX) - 1))]
    return scores
