"""MongoDB : une analyse = un document de la collection "analyses"."""
from datetime import datetime, timezone

from bson import ObjectId
from pymongo import AsyncMongoClient

from app.config import MONGODB_URI

client = AsyncMongoClient(MONGODB_URI, serverSelectionTimeoutMS=3000, tz_aware=True)
analyses = client.get_default_database("tacautac_analyse")["analyses"]


async def creer_index():
    # un seul document par enregistrement, meme si le message Kafka arrive deux fois
    await analyses.create_index("enregistrementId", unique=True)
    await analyses.create_index("apprenantId")


async def base_joignable() -> bool:
    try:
        await client.admin.command("ping")
        return True
    except Exception:
        return False


def maintenant() -> datetime:
    return datetime.now(timezone.utc)


async def trouver(analyse_id: str) -> dict | None:
    if not ObjectId.is_valid(analyse_id):
        return None
    return await analyses.find_one({"_id": ObjectId(analyse_id)})
