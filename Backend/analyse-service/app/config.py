"""Configuration lue dans les variables d'environnement, avec une valeur par defaut pour le poste local."""
import os
import socket

NOM_SERVICE = "analyse-service"
VERSION = "1.0.0"
PORT = int(os.getenv("PORT", "8087"))

EUREKA_URL = os.getenv("EUREKA_URL", "http://localhost:8761/eureka")
EUREKA_ENABLED = os.getenv("EUREKA_ENABLED", "true").lower() == "true"


def mon_adresse_ip() -> str:
    try:
        return socket.gethostbyname(socket.gethostname())
    except OSError:
        return "localhost"


# s'inscrire dans Eureka avec l'adresse IP, comme prefer-ip-address=true dans les services Spring :
# avec un nom, la Gateway garderait l'ancienne adresse en memoire apres un redemarrage du conteneur
INSTANCE_HOST = os.getenv("INSTANCE_HOST") or mon_adresse_ip()

KAFKA_BOOTSTRAP = os.getenv("KAFKA_BOOTSTRAP", "localhost:9092")
MONGODB_URI = os.getenv("MONGODB_URI", "mongodb://localhost:27017/tacautac_analyse")

KEYCLOAK_ISSUER = os.getenv("KEYCLOAK_ISSUER", "http://localhost:8180/realms/tacautac")
KEYCLOAK_JWK_SET_URI = os.getenv("KEYCLOAK_JWK_SET_URI", KEYCLOAK_ISSUER + "/protocol/openid-connect/certs")
KEYCLOAK_TOKEN_URI = os.getenv("KEYCLOAK_TOKEN_URI", KEYCLOAK_ISSUER + "/protocol/openid-connect/token")
CLIENT_ID = os.getenv("KEYCLOAK_CLIENT_ID", "analyse-service")
CLIENT_SECRET = os.getenv("KEYCLOAK_CLIENT_SECRET", "analyse-secret-dev")

WHISPER_MODEL = os.getenv("WHISPER_MODEL", "base")
LANGUAGETOOL_URL = os.getenv("LANGUAGETOOL_URL", "http://localhost:8010")

NB_TENTATIVES_MAX = 3
