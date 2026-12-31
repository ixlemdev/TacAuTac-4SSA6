"""Les appels aux autres services. Leur adresse est demandee a Eureka, par leur nom."""
import os
import random
import time

import httpx

from app.config import (CLIENT_ID, CLIENT_SECRET, EUREKA_ENABLED, EUREKA_URL, KEYCLOAK_TOKEN_URI,
                        LANGUAGETOOL_URL)

http = httpx.AsyncClient(timeout=10)
_jeton = {"valeur": "", "expire": 0.0}

# LanguageTool signale aussi la ponctuation : a l'oral, elle ne compte pas
CATEGORIES_IGNOREES = ("PONCTUATION", "PUNCTUATION", "TYPO", "CASING", "CAT_TYPOGRAPHIE", "MISC")
CATEGORIES_LEXIQUE = ("STYLE", "CONFUSED", "COLLOCATIONS", "SEMANTICS", "REDUNDANCY", "PLEONASME", "HOMONYMES")


async def adresse(service: str) -> str:
    if not EUREKA_ENABLED:
        # sans Eureka : PROFIL_SERVICE_URL, CONTENU_SERVICE_URL, SEANCE_SERVICE_URL
        return os.environ[service.upper().replace("-", "_") + "_URL"]
    reponse = await http.get(f"{EUREKA_URL}/apps/{service.upper()}", headers={"Accept": "application/json"})
    # 404 d'Eureka : ce service n'est pas inscrit, donc il est arrete
    inscrites = [] if reponse.status_code == 404 else reponse.raise_for_status().json()["application"]["instance"]
    instances = [i for i in inscrites if i["status"] == "UP"]
    if not instances:
        raise httpx.ConnectError(f"{service} est absent d'Eureka")
    instance = random.choice(instances)
    return f"http://{instance['ipAddr']}:{instance['port']['$']}"


async def jeton_de_service() -> str:
    """MS-IA parle en son propre nom (role SERVICE). Le jeton est garde jusqu'a son expiration."""
    if time.time() > _jeton["expire"]:
        reponse = await http.post(KEYCLOAK_TOKEN_URI, data={
            "grant_type": "client_credentials", "client_id": CLIENT_ID, "client_secret": CLIENT_SECRET})
        reponse.raise_for_status()
        contenu = reponse.json()
        _jeton.update(valeur=contenu["access_token"], expire=time.time() + contenu["expires_in"] - 30)
    return _jeton["valeur"]


async def appeler(service: str, chemin: str, jeton: str | None = None, **parametres) -> httpx.Response:
    url = await adresse(service) + chemin
    reponse = await http.get(url, params=parametres, headers={"Authorization": f"Bearer {jeton or await jeton_de_service()}"})
    if reponse.status_code == 401 and jeton is None:
        # Keycloak a redemarre avec de nouvelles cles : redemander un jeton, une seule fois
        _jeton["expire"] = 0.0
        reponse = await http.get(url, params=parametres, headers={"Authorization": f"Bearer {await jeton_de_service()}"})
    reponse.raise_for_status()
    return reponse


async def telecharger_audio(enregistrement_id: int) -> bytes:
    return (await appeler("seance-service", f"/api/enregistrements/{enregistrement_id}/audio")).content


async def lire_consigne(sujet_id: int) -> str:
    sujet = (await appeler("contenu-service", f"/api/sujets/{sujet_id}")).json()
    return f"{sujet['titre']}. {sujet['consigne']}"


async def est_formateur_de(formateur_id: str, apprenant_id: str, jeton: str) -> bool:
    """MS1 repond a cette question avec le jeton du formateur lui-meme."""
    groupes = await appeler("profil-service", "/api/groupes", jeton, formateurId=formateur_id, membreId=apprenant_id)
    return len(groupes.json()) > 0


async def corriger(texte: str, langue: str) -> list[dict]:
    """LanguageTool tourne dans notre propre conteneur : la transcription ne sort pas de l'application."""
    reponse = await http.post(f"{LANGUAGETOOL_URL}/v2/check",
                              data={"language": "fr" if langue == "FR" else "en-US", "text": texte})
    reponse.raise_for_status()
    erreurs = []
    for trouvee in reponse.json()["matches"]:
        categorie = trouvee["rule"]["category"]["id"].upper()
        if categorie.startswith(CATEGORIES_IGNOREES) or trouvee["rule"]["issueType"] == "misspelling":
            continue
        debut = trouvee["offset"]
        erreurs.append({
            "type": "LEXIQUE" if any(mot in categorie for mot in CATEGORIES_LEXIQUE) else "GRAMMAIRE",
            "extrait": texte[debut:debut + trouvee["length"]].strip(),
            "correction": trouvee["replacements"][0]["value"] if trouvee["replacements"] else "",
            "explication": trouvee["message"],
        })
    return erreurs
