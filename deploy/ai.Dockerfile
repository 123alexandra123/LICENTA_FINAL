FROM python:3.11-slim

ENV PYTHONUNBUFFERED=1 \
    PIP_NO_CACHE_DIR=1 \
    HF_HOME=/app/AI_MODEL/.hf_cache

WORKDIR /app/AI_MODEL

RUN apt-get update \
    && apt-get install -y --no-install-recommends build-essential libgomp1 curl \
    && rm -rf /var/lib/apt/lists/*

COPY AI_MODEL/requirements.txt ./

RUN pip install --no-cache-dir -r requirements.txt

COPY AI_MODEL/ ./

EXPOSE 5000 5001
