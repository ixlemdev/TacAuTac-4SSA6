"""Les formes des reponses et des demandes (elles remplissent aussi la page Swagger)."""
from datetime import datetime
from enum import StrEnum

from pydantic import BaseModel, Field


class Statut(StrEnum):
    EN_COURS = "EN_COURS"
    TERMINEE = "TERMINEE"
    ECHEC = "ECHEC"


class Scores(BaseModel):
    """De 0 a 100. null = critere non evalue (un service etait arrete)."""
    prononciation: float | None = None
    fluidite: float | None = None
    intonation: float | None = None
    lexique: float | None = None
    grammaire: float | None = None
    coherence: float | None = None
    global_: float = Field(alias="global")
    niveauEstime: str


class Mot(BaseModel):
    mot: str
    debutSec: float
    finSec: float
    scorePrononciation: float


class Erreur(BaseModel):
    type: str
    extrait: str
    correction: str
    explication: str


class Feedback(BaseModel):
    pointsForts: list[str]
    axesDeTravail: list[str]
    reformulations: list[str]
    texteRedige: str


class Validation(BaseModel):
    formateurId: str
    scoresAjustes: Scores
    commentaire: str
    dateValidation: datetime


class Analyse(BaseModel):
    id: str
    enregistrementId: int
    apprenantId: str
    sujetId: int | None = None
    langue: str
    niveau: str
    contexte: str
    examenId: int | None = None
    partie: str | None = None
    statut: Statut
    raisonEchec: str | None = None
    nbTentatives: int = 0
    dateAnalyse: datetime | None = None
    transcription: str | None = None
    motsParMinute: float | None = None
    nbPauses: int | None = None
    nbHesitations: int | None = None
    variationVoix: float | None = None
    scores: Scores | None = None
    horsSujet: bool = False
    mots: list[Mot] = []
    erreurs: list[Erreur] = []
    feedback: Feedback | None = None
    validation: Validation | None = None

    @classmethod
    def depuis(cls, document: dict) -> "Analyse":
        return cls(id=str(document["_id"]), **{cle: valeur for cle, valeur in document.items() if cle != "_id"})


Note = Field(default=None, ge=0, le=100)


class DemandeValidation(BaseModel):
    """Un critere absent garde le score de l'IA."""
    prononciation: float | None = Note
    fluidite: float | None = Note
    intonation: float | None = Note
    lexique: float | None = Note
    grammaire: float | None = Note
    coherence: float | None = Note
    commentaire: str = Field(default="", max_length=1000)


class Probleme(BaseModel):
    """Format d'erreur commun aux services (RFC 7807)."""
    type: str = "about:blank"
    title: str
    status: int
    detail: str
