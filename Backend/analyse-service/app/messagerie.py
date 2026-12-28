import asyncio
import json
import os

from aiokafka import AIOKafkaConsumer, AIOKafkaProducer
from aiokafka.errors import KafkaConnectionError

from app.analyse import analyser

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
    ecrivain = AIOKafkaProducer(bootstrap_servers=KAFKA_BOOTSTRAP)
    try:
        await lecteur.start()
        await ecrivain.start()
        print("MS-IA écoute audio.recu")
        async for message in lecteur:
            await traiter(message.value, ecrivain)
    finally:
        await lecteur.stop()
        await ecrivain.stop()


async def traiter(contenu: bytes, ecrivain: AIOKafkaProducer):
    try:
        audio = json.loads(contenu)
        print("Audio reçu :", audio)
        resultat = await analyser(audio)
    except (ValueError, KeyError, TypeError):
        print("Message illisible, ignoré :", contenu)
        return
    await ecrivain.send_and_wait(
        "analyse.terminee",
        key=resultat["apprenantId"].encode(),
        value=json.dumps(resultat).encode(),
    )
    print("Analyse envoyée :", resultat)