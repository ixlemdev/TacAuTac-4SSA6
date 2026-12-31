"""Expliquer les scores a l'apprenant : ce qui va, ce qu'il faut travailler, et les phrases corrigees."""
from app.notation import CRITERES

CONSEILS = {
    "prononciation": ("Tes mots sont faciles à comprendre.",
                      "Articule davantage, surtout les mots signalés en rouge."),
    "fluidite": ("Tu parles avec un bon rythme.",
                 "Entraîne-toi à parler sans longs silences, à une vitesse régulière."),
    "intonation": ("Ta voix monte et descend naturellement.",
                   "Fais varier ta voix : elle est un peu monotone."),
    "lexique": ("Ton vocabulaire est varié.",
                "Évite de répéter les mêmes mots et utilise un vocabulaire plus précis."),
    "grammaire": ("Tes phrases sont correctes.",
                  "Relis les corrections proposées plus bas."),
    "coherence": ("Tu réponds bien au sujet et tes idées sont reliées.",
                  "Réponds plus directement à la consigne et relie tes idées (d'abord, cependant, en conclusion)."),
}

NOMS = {"prononciation": "prononciation", "fluidite": "fluidité", "intonation": "intonation",
        "lexique": "vocabulaire", "grammaire": "grammaire", "coherence": "cohérence"}


def rediger(scores: dict, erreurs: list[dict], ecoute: dict, hors_sujet: bool = False) -> dict:
    forts = [CONSEILS[critere][0] for critere in CRITERES if scores[critere] is not None and scores[critere] >= 70]
    # le critere le plus faible en premier
    faibles = sorted((critere for critere in CRITERES if scores[critere] is not None and scores[critere] < 70),
                     key=lambda critere: scores[critere])
    texte = (f"Score global : {scores['global']}/100, niveau estimé {scores['niveauEstime']}. "
             f"Tu as parlé à {round(ecoute['motsParMinute'])} mots par minute, avec {ecoute['nbPauses']} longue(s) pause(s). ")
    if hors_sujet:
        texte = "Hors sujet : ta réponse ne parle pas du sujet demandé, la note est limitée à 40. " + texte
    texte += f"Ta priorité : {NOMS[faibles[0]]}." if faibles else "Continue ainsi, tous les critères sont bons."
    non_evalues = [critere for critere in CRITERES if scores[critere] is None]
    if non_evalues:
        texte += f" Non évalué cette fois : {', '.join(NOMS[c] for c in non_evalues)}."
    return {
        "pointsForts": forts,
        "axesDeTravail": [CONSEILS[critere][1] for critere in faibles],
        "reformulations": [f"{e['extrait']} -> {e['correction']}" for e in erreurs if e["correction"]],
        "texteRedige": texte,
    }
