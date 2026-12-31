import re

from wordfreq import zipf_frequency

NIVEAUX = ["B1", "B2", "C1", "C2"]
CRITERES = ["prononciation", "fluidite", "intonation", "lexique", "grammaire", "coherence"]

# hors sujet en dessous
SEUIL_SUJET = 45
NOTE_MAX_HORS_SUJET = 40.0
# minimum de parole pour noter
DUREE_MIN_SEC = 10
MOTS_MIN = 20

CONNECTEURS = {
    "FR": ["d'abord", "ensuite", "puis", "enfin", "cependant", "mais", "pourtant", "parce que", "car", "donc",
           "par exemple", "en conclusion", "en revanche", "de plus", "c'est pourquoi", "alors que", "pour conclure"],
    "EN": ["first", "then", "finally", "however", "but", "because", "so that", "therefore", "for example",
           "in conclusion", "moreover", "on the other hand", "although", "also", "to sum up", "secondly"],
}


def echelle(valeur: float, bas: float, haut: float) -> float:
    """bas -> 0, haut -> 100."""
    return max(0.0, min(100.0, (valeur - bas) / (haut - bas) * 100))


def score_prononciation(mots: list[dict]) -> float:
    """Certitude moyenne de Whisper."""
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
    """Variete et richesse du vocabulaire."""
    mots = decouper(texte)
    fenetres = [mots[i:i + 40] for i in range(max(1, len(mots) - 39))]
    variete = sum(len(set(f)) / len(f) for f in fenetres) / len(fenetres)
    differents = set(mots)
    recherches = [m for m in differents if len(m) > 3 and zipf_frequency(m, langue.lower()) < 5]
    richesse = len(recherches) / len(differents)
    return (0.5 * echelle(variete, 0.4, 0.8) + 0.5 * echelle(richesse, 0, 0.35)) * longueur(mots)


def score_grammaire(nb_erreurs: int, nb_mots: int) -> float:
    return max(0.0, 100 - 6 * nb_erreurs * 100 / max(nb_mots, 20))


def score_sujet(pertinence: float) -> float:
    """Bornes calibrees sur une quarantaine de reponses : environ -11 hors sujet, plus de -8 sur le sujet."""
    return echelle(pertinence, -11, -7)


def score_coherence(sujet: float, texte: str, langue: str) -> float:
    phrase = " " + re.sub(r"[^\w']+", " ", texte.lower().replace("’", "'")) + " "
    liens = sum(1 for connecteur in CONNECTEURS[langue] if f" {connecteur} " in phrase)
    # multiplicatif : les connecteurs ne comptent pas hors sujet
    return sujet * (0.7 + 0.1 * min(liens, 3)) * longueur(decouper(texte))


def longueur(mots: list[str]) -> float:
    """Penalise les reponses tres courtes."""
    return 0.5 + 0.5 * min(1.0, len(mots) / 50)


def finaliser(scores: dict, niveau: str, hors_sujet: bool = False) -> dict:
    scores = {critere: None if scores.get(critere) is None else round(scores[critere], 1) for critere in CRITERES}
    evalues = [score for score in scores.values() if score is not None]
    scores["global"] = round(sum(evalues) / len(evalues), 1)
    # hors sujet : note plafonnee
    if hors_sujet:
        scores["global"] = min(scores["global"], NOTE_MAX_HORS_SUJET)
    rang = NIVEAUX.index(niveau)
    # niveau superieur : bonne note et aucun critere faible
    if scores["global"] >= 80 and min(evalues) >= 65:
        rang += 1
    elif scores["global"] < 50:
        rang -= 1
    scores["niveauEstime"] = NIVEAUX[max(0, min(rang, len(NIVEAUX) - 1))]
    return scores
