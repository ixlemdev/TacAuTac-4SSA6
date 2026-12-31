"""Les scores suivent-ils vraiment la qualite de la parole ?   Lancer : python -m pytest tests"""
import numpy as np

from app.audio import mesurer_debit, variation_voix
from app.feedback import rediger
from app.notation import (SEUIL_SUJET, finaliser, score_coherence, score_fluidite, score_grammaire, score_intonation,
                          score_lexique, score_prononciation, score_sujet)

RICHE = ("Le télétravail présente beaucoup d'avantages. D'abord, on gagne du temps car on évite les transports. "
         "Cependant, il existe des inconvénients : la solitude et la difficulté de garder le lien avec ses collègues. "
         "En conclusion, deux journées hebdomadaires constituent un excellent équilibre entre efficacité et présence.")
PAUVRE = "C'est bien. Les gens c'est bien. Moi c'est bien. C'est bien le travail, c'est bien."


def test_vocabulaire_riche_mieux_note_que_pauvre():
    assert score_lexique(RICHE, "FR") > score_lexique(PAUVRE, "FR") + 30


def test_hors_sujet_mal_note():
    # notes du modele mesurees : sur le sujet, puis la meme reponse pour un autre sujet
    assert score_coherence(score_sujet(6.7), RICHE, "FR") > 80
    assert score_sujet(-10.9) < SEUIL_SUJET < score_sujet(-8.8)


def test_hors_sujet_plafonne_la_note():
    scores = {"prononciation": 98, "fluidite": 100, "intonation": 78, "lexique": 79, "grammaire": 100, "coherence": 0}
    assert finaliser(dict(scores), "B2")["global"] > 70
    plafonne = finaliser(dict(scores), "B2", hors_sujet=True)
    assert plafonne["global"] == 40 and plafonne["niveauEstime"] == "B1"


def test_chaque_erreur_de_grammaire_coute_des_points():
    assert score_grammaire(0, 50) == 100
    assert score_grammaire(3, 50) < score_grammaire(1, 50) < 100


def test_debit_trop_lent_ou_plein_de_pauses():
    normal = score_fluidite(140, 2, 0, 30)
    assert normal > 85
    assert score_fluidite(60, 2, 0, 30) < normal - 25
    assert score_fluidite(140, 12, 5, 30) < normal - 20


def test_mots_hesitants():
    mots = [{"mot": m, "debutSec": i, "finSec": i + 0.3, "scorePrononciation": 90} for i, m in
            enumerate(["Je", "euh,", "pense", "um", "bien"])]
    mesures = mesurer_debit(mots)
    assert mesures["nbHesitations"] == 2
    assert mesures["nbPauses"] == 4
    assert score_prononciation(mots) > 85


def son(frequences):
    phase = 2 * np.pi * np.cumsum(frequences) / 16000
    return (0.3 * np.sin(phase)).astype(np.float32)


def test_voix_monotone_contre_voix_expressive():
    temps = np.arange(32000) / 16000
    monotone = variation_voix(son(np.full(32000, 150.0)))
    expressive = variation_voix(son(150 * 2 ** (np.sin(2 * np.pi * temps) * 5 / 12)))
    assert monotone < 0.3
    assert expressive > 2.5
    assert score_intonation(monotone) == 0 and score_intonation(expressive) > 65


def test_critere_non_evalue_ignore_dans_la_moyenne():
    scores = finaliser({"prononciation": 80, "fluidite": 90, "intonation": 70, "lexique": 80, "grammaire": 80}, "B2")
    assert scores["coherence"] is None
    assert scores["global"] == 80
    assert scores["niveauEstime"] == "C1"
    texte = rediger(scores, [], {"motsParMinute": 120, "nbPauses": 1})["texteRedige"]
    assert "cohérence" in texte


def test_un_critere_faible_empeche_le_niveau_superieur():
    scores = {"prononciation": 98, "fluidite": 100, "intonation": 78, "lexique": 80, "grammaire": 100, "coherence": 62}
    assert finaliser(scores, "B2")["niveauEstime"] == "B2"


def test_niveau_reste_entre_b1_et_c2():
    faible = {critere: 20 for critere in ["prononciation", "fluidite", "intonation", "lexique", "grammaire", "coherence"]}
    assert finaliser(faible, "B1")["niveauEstime"] == "B1"
