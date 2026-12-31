"""L'API REST : lire, valider et relancer les analyses."""
from fastapi import APIRouter, Depends, HTTPException
from pymongo import ReturnDocument

from app import messagerie
from app.base import analyses, maintenant, trouver
from app.modeles import Analyse, DemandeValidation, Probleme
from app.notation import CRITERES, SEUIL_SUJET, finaliser
from app.securite import Utilisateur, utilisateur


def erreurs(*codes: int) -> dict:
    textes = {400: "Demande invalide", 401: "Jeton absent ou invalide", 403: "Acces refuse",
              404: "Analyse introuvable", 409: "Impossible dans cet état", 503: "Service indisponible"}
    return {code: {"description": textes[code], "model": Probleme} for code in codes}


routes = APIRouter(prefix="/api/analyses", tags=["Analyses"], responses=erreurs(401, 403, 503))


async def obtenir(analyse_id: str) -> dict:
    document = await trouver(analyse_id)
    if document is None:
        raise HTTPException(404, f"Analyse introuvable : {analyse_id}")
    return document


@routes.get("", summary="Rechercher des analyses", responses=erreurs(400))
async def rechercher(enregistrementId: int | None = None, apprenantId: str | None = None,
                     moi: Utilisateur = Depends(utilisateur)) -> list[Analyse]:
    filtre = {cle: valeur for cle, valeur in
              {"enregistrementId": enregistrementId, "apprenantId": apprenantId}.items() if valeur is not None}
    if not filtre:
        raise HTTPException(400, "Indiquez enregistrementId, apprenantId ou les deux")
    if apprenantId:
        await moi.verifier_lecture(apprenantId)
    documents = await analyses.find(filtre).sort("_id", -1).to_list(100)
    if documents and not apprenantId:
        await moi.verifier_lecture(documents[0]["apprenantId"])
    return [Analyse.depuis(document) for document in documents]


@routes.get("/{analyse_id}", summary="Resultat complet d'une analyse", responses=erreurs(404))
async def consulter(analyse_id: str, moi: Utilisateur = Depends(utilisateur)) -> Analyse:
    document = await obtenir(analyse_id)
    await moi.verifier_lecture(document["apprenantId"])
    return Analyse.depuis(document)


@routes.patch("/{analyse_id}/validation", summary="Valider ou ajuster la note (formateur du groupe)",
              responses=erreurs(400, 404, 409))
async def valider(analyse_id: str, demande: DemandeValidation, moi: Utilisateur = Depends(utilisateur)) -> Analyse:
    document = await obtenir(analyse_id)
    await moi.verifier_formateur(document["apprenantId"])
    if document["statut"] != "TERMINEE":
        raise HTTPException(409, "Seule une analyse terminée peut être validée")
    # les scores de l'IA restent dans "scores" : on voit ce que le formateur a change
    ajustes = {critere: document["scores"][critere] if getattr(demande, critere) is None else getattr(demande, critere)
               for critere in CRITERES}
    # le formateur leve le "hors sujet" en remontant la coherence
    hors_sujet = document.get("horsSujet", False) and (ajustes["coherence"] or 0) < SEUIL_SUJET
    validation = {
        "formateurId": moi.id,
        "scoresAjustes": finaliser(ajustes, document["niveau"], hors_sujet),
        "commentaire": demande.commentaire,
        "dateValidation": maintenant(),
    }
    document = await analyses.find_one_and_update({"_id": document["_id"]}, {"$set": {"validation": validation}},
                                                  return_document=ReturnDocument.AFTER)
    if document is None:
        raise HTTPException(404, f"Analyse introuvable : {analyse_id}")
    await messagerie.publier("analyse.validee", messagerie.message_validee(document))
    return Analyse.depuis(document)


@routes.post("/{analyse_id}/relances", status_code=202, summary="Relancer une analyse en echec",
             responses=erreurs(404, 409))
async def relancer(analyse_id: str, moi: Utilisateur = Depends(utilisateur)) -> Analyse:
    document = await obtenir(analyse_id)
    await moi.verifier_lecture(document["apprenantId"])
    # le filtre sur ECHEC evite deux relances en meme temps
    document = await analyses.find_one_and_update(
        {"_id": document["_id"], "statut": "ECHEC"},
        {"$set": {"statut": "EN_COURS", "raisonEchec": None, "nbTentatives": 0}},
        return_document=ReturnDocument.AFTER)
    if document is None:
        raise HTTPException(409, "Cette analyse n'est pas en echec")
    await messagerie.relancer(document)
    return Analyse.depuis(document)
