import asyncio
import json
import os

from aiokafka import AIOKafkaConsumer
from aiokafka.errors import KafkaConnectionError

KAFKA_BOOTSTRAP = os.getenv("KAFKA_BOOTSTRAP", "localhost:9092")


async def ecouter():
    # si Kafka est eteint, reessayer toutes les 5 secondes
    while True:
        try:
            await lire_les_messages()
        except KafkaConnectionError:
            print("Kafka est injoignable, nouvel essai dans 5 secondes")
            await asyncio.sleep(5)


async def lire_les_messages():
    lecteur = AIOKafkaConsumer(
        "audio.recu",
        bootstrap_servers=KAFKA_BOOTSTRAP,
        group_id="analyse-service",
        auto_offset_reset="earliest",
    )
    try:
        await lecteur.start()
        print("MS-IA écoute audio.recu")
        async for message in lecteur:
            traiter(message.value)
    finally:
        await lecteur.stop()


def traiter(contenu: bytes):
    try:
        audio = json.loads(contenu)
    except ValueError:
        print("Message illisible, ignoré :", contenu)
        return
    print("Audio reçu :", audio)