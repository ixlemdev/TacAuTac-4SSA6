"""Expliquer les scores a l'apprenant : ce qui va, ce qu'il faut travailler, et les phrases corrigees."""
from app.notation import CRITERES

CONSEILS = {
    "prononciation": ("Tes mots sont faciles a comprendre.",
                      "Articule davantage, surtout les mots signales en rouge."),
    "fluidite": ("Tu parles avec un bon rythme.",
                 "Entraine-toi a parler sans longs silences, a une vitesse reguliere."),
    "intonation": ("Ta voix monte et descend naturellement.",
                   "Fais varier ta voix : elle est un peu monotone."),
    "lexique": ("Ton vocabulaire est varie.",
                "Evite de repeter les memes mots et utilise un vocabulaire plus precis."),
    "grammaire": ("Tes phrases sont correctes.",
                  "Relis les corrections proposees plus bas."),
    "coherence": ("Tu reponds bien au sujet et tes idees sont reliees.",
                  "Reponds plus directement a la consigne et relie tes idees (d'abord, cependant, en conclusion)."),
}


def rediger(scores: dict, erreurs: list[dict], ecoute: dict) -> dict:
    forts = [CONSEILS[critere][0] for critere in CRITERES if scores[critere] is not None and scores[critere] >= 70]
    # le critere le plus faible en premier
    faibles = sorted((critere for critere in CRITERES if scores[critere] is not None and scores[critere] < 70),
                     key=lambda critere: scores[critere])
    texte = (f"Score global : {scores['global']}/100, niveau estime {scores['niveauEstime']}. "
             f"Tu as parle a {round(ecoute['motsParMinute'])} mots par minute, avec {ecoute['nbPauses']} pause(s). ")
    texte += f"Ta priorite : {faibles[0]}." if faibles else "Continue ainsi, tous les criteres sont bons."
    non_evalues = [critere for critere in CRITERES if scores[critere] is None]
    if non_evalues:
        texte += f" Non evalue cette fois : {', '.join(non_evalues)}."
    return {
        "pointsForts": forts,
        "axesDeTravail": [CONSEILS[critere][1] for critere in faibles],
        "reformulations": [f"{e['extrait']} -> {e['correction']}" for e in erreurs if e["correction"]],
        "texteRedige": texte,
    }
