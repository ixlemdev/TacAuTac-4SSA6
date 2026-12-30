"""Qui appelle, et a-t-il le droit de lire cette analyse ? Le jeton Keycloak est verifie ici aussi."""
import asyncio

import httpx
import jwt
from fastapi import Depends, HTTPException
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer

from app import clients
from app.config import KEYCLOAK_ISSUER, KEYCLOAK_JWK_SET_URI

porteur = HTTPBearer(auto_error=False, description="Jeton Keycloak du realm tacautac")
# les cles publiques de Keycloak sont gardees en memoire
cles = jwt.PyJWKClient(KEYCLOAK_JWK_SET_URI, cache_keys=True)


class Utilisateur:
    def __init__(self, contenu: dict, jeton: str):
        self.id = contenu["sub"]
        self.roles = contenu.get("realm_access", {}).get("roles", [])
        self.jeton = jeton

    async def verifier_lecture(self, apprenant_id: str):
        """L'apprenant lui-meme, ou un formateur qui l'a dans un de ses groupes."""
        if self.id != apprenant_id:
            await self.verifier_formateur(apprenant_id)

    async def verifier_formateur(self, apprenant_id: str):
        if "FORMATEUR" not in self.roles:
            raise HTTPException(403, "Cette analyse appartient a un autre apprenant")
        try:
            autorise = await clients.est_formateur_de(self.id, apprenant_id, self.jeton)
        except (httpx.HTTPError, IndexError):
            raise HTTPException(503, "profil-service est indisponible : impossible de verifier le groupe")
        if not autorise:
            raise HTTPException(403, "Cet apprenant n'est dans aucun de vos groupes")


def decoder(jeton: str) -> dict:
    cle = cles.get_signing_key_from_jwt(jeton).key
    return jwt.decode(jeton, cle, algorithms=["RS256"], issuer=KEYCLOAK_ISSUER, options={"verify_aud": False})


async def utilisateur(entete: HTTPAuthorizationCredentials | None = Depends(porteur)) -> Utilisateur:
    if entete is None:
        raise HTTPException(401, "Jeton absent", headers={"WWW-Authenticate": "Bearer"})
    try:
        contenu = await asyncio.to_thread(decoder, entete.credentials)
    except jwt.PyJWKClientConnectionError:
        raise HTTPException(503, "Keycloak est indisponible")
    except jwt.PyJWTError:
        raise HTTPException(401, "Jeton invalide ou expire", headers={"WWW-Authenticate": "Bearer"})
    return Utilisateur(contenu, entete.credentials)
