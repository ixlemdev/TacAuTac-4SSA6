"""MS-IA analyse-service : application FastAPI."""
import asyncio
from contextlib import asynccontextmanager
from http import HTTPStatus

import py_eureka_client.eureka_client as eureka_client
from fastapi import FastAPI, Request
from fastapi.exceptions import RequestValidationError
from fastapi.responses import JSONResponse
from starlette.exceptions import HTTPException

from app import messagerie
from app.analyse import charger_modeles
from app.base import base_joignable, creer_index
from app.config import EUREKA_ENABLED, EUREKA_URL, INSTANCE_HOST, NOM_SERVICE, PORT, VERSION
from app.routes import routes

URL_SERVICE = f"http://{INSTANCE_HOST}:{PORT}"
etat = {"modeles": False}


async def preparer():
    """En arriere-plan : l'API repond tout de suite, mais /health dit DOWN tant que tout n'est pas pret."""
    await asyncio.to_thread(charger_modeles)
    while not await base_joignable():
        print("MongoDB est injoignable, nouvel essai dans 3 secondes")
        await asyncio.sleep(3)
    await creer_index()
    etat["modeles"] = True
    print("Modeles charges, MS-IA est pret")
    # inscription dans Eureka seulement maintenant : la Gateway n'envoie rien a un service pas pret
    if EUREKA_ENABLED:
        await eureka_client.init_async(
            eureka_server=EUREKA_URL,
            app_name=NOM_SERVICE,
            instance_host=INSTANCE_HOST,
            instance_port=PORT,
            health_check_url=f"{URL_SERVICE}/health",
            status_page_url=f"{URL_SERVICE}/info",
        )
    await asyncio.gather(
        messagerie.ecouter("audio.recu", messagerie.audio_recu),
        messagerie.ecouter("enregistrement.supprime", messagerie.enregistrement_supprime),
    )


@asynccontextmanager
async def cycle_de_vie(app: FastAPI):
    travail = asyncio.create_task(preparer())
    travail.add_done_callback(lambda t: t.cancelled() or print("Arret du travail de fond :", repr(t.exception())))
    yield
    travail.cancel()
    await asyncio.gather(travail, return_exceptions=True)
    await messagerie.arreter_ecrivain()
    if EUREKA_ENABLED and etat["modeles"]:
        await eureka_client.stop_async()


app = FastAPI(
    title="MS-IA analyse-service",
    description="Evaluation automatique d'une prise de parole (Tac au Tac)",
    version=VERSION,
    lifespan=cycle_de_vie,
)
app.include_router(routes)


def probleme(code: int, detail: str, entetes: dict | None = None) -> JSONResponse:
    """Meme format d'erreur que les services Spring (ProblemDetail)."""
    return JSONResponse({"type": "about:blank", "title": HTTPStatus(code).phrase, "status": code, "detail": detail},
                        status_code=code, headers=entetes, media_type="application/problem+json")


@app.exception_handler(HTTPException)
async def erreur_http(requete: Request, erreur: HTTPException):
    return probleme(erreur.status_code, str(erreur.detail), erreur.headers)


@app.exception_handler(RequestValidationError)
async def demande_invalide(requete: Request, erreur: RequestValidationError):
    details = [f"{'.'.join(str(partie) for partie in e['loc'][1:])} : {e['msg']}" for e in erreur.errors()]
    return probleme(400, " ; ".join(details))


@app.get("/health", tags=["Supervision"], summary="UP quand les modeles sont charges et MongoDB joignable")
async def sante():
    composants = {"modeles": "UP" if etat["modeles"] else "DOWN",
                  "mongodb": "UP" if await base_joignable() else "DOWN"}
    pret = all(valeur == "UP" for valeur in composants.values())
    return JSONResponse({"status": "UP" if pret else "DOWN", "components": composants},
                        status_code=200 if pret else 503)


@app.get("/info", tags=["Supervision"])
def informations():
    # meme format que /actuator/info des services Spring (info.app.*)
    return {"app": {"name": NOM_SERVICE, "version": VERSION,
                    "description": "MS-IA : evaluation automatique de la prise de parole", "team": "Tac au Tac"}}
