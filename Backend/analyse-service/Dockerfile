FROM python:3.12-slim
WORKDIR /srv
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt

# modeles d'IA telecharges pendant la construction : le conteneur demarre vite, et sans Internet
ENV HF_HOME=/modeles FASTEMBED_CACHE_PATH=/modeles/fastembed
ARG WHISPER_MODEL=base
ENV WHISPER_MODEL=$WHISPER_MODEL
RUN python -c "import os; from faster_whisper import WhisperModel; WhisperModel(os.environ['WHISPER_MODEL'], device='cpu', compute_type='int8')" \
 && python -c "from fastembed import TextEmbedding; TextEmbedding('sentence-transformers/paraphrase-multilingual-MiniLM-L12-v2')"
ENV HF_HUB_OFFLINE=1

COPY app ./app
# afficher les print tout de suite dans docker logs ; deux coeurs suffisent au calcul
ENV PYTHONUNBUFFERED=1 OMP_NUM_THREADS=2
EXPOSE 8087
CMD ["uvicorn", "app.main:app", "--host", "0.0.0.0", "--port", "8087"]
