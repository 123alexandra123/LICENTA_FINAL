"""implementeaza asistentul conversational veterinar, de la extragerea simptomelor pana la raspunsul final"""

import os
import sys
import logging
from pathlib import Path

BASE_DIR = Path(__file__).resolve().parent
DEFAULT_HF_HOME = str((BASE_DIR / ".hf_cache").resolve())

if hasattr(sys.stdout, "reconfigure"):
    sys.stdout.reconfigure(encoding="utf-8", errors="replace")
if hasattr(sys.stderr, "reconfigure"):
    sys.stderr.reconfigure(encoding="utf-8", errors="replace")


os.environ.pop('SSLKEYLOGFILE', None)
os.environ.setdefault('HF_HOME', DEFAULT_HF_HOME)
import re
import json
import argparse
import unicodedata
from datetime import datetime

import numpy as np
import pandas as pd
import joblib
import threading
import warnings
warnings.filterwarnings("ignore")

logging.basicConfig(
    level=os.getenv("LOG_LEVEL", "INFO").upper(),
    format="%(asctime)s %(levelname)s %(name)s - %(message)s"
)
logger = logging.getLogger("vet_chat")
from final_model_runtime import load_models as load_final_models
from final_model_runtime import predict as predict_final_model

from prompts_ro import SYSTEM_PROMPT, SYSTEM_PROMPT_VET, TRIGGER_PHRASES
from prompts_en import SYSTEM_PROMPT_EN, SYSTEM_PROMPT_VET_EN, TRIGGER_PHRASES_EN


MODEL_DIR = str(BASE_DIR / "models_final_model")
HOMEFOCUS_DIR = str(BASE_DIR / "models_final_model")
VET_CHAT_API_VERSION = "vet-chat-2026-06-01-bilingual-sync-8"
SERVER_BOOT_TIMESTAMP = datetime.now().isoformat(timespec="seconds")
REQUESTED_OLLAMA_MODEL = os.getenv("OLLAMA_MAIN_MODEL", "gemma4:latest")
REQUESTED_OLLAMA_MODEL_FAST = os.getenv("OLLAMA_FAST_MODEL", "gemma3:4b")
OLLAMA_STARTUP_TIMEOUT = int(os.getenv("OLLAMA_STARTUP_TIMEOUT", "600"))
OLLAMA_MODEL = REQUESTED_OLLAMA_MODEL
OLLAMA_MODEL_FAST = REQUESTED_OLLAMA_MODEL_FAST
OLLAMA_READY = False
MATCH_THRESHOLD = 0.62
TOP_K_MATCHES = 5


def _unique_models(*groups):
    """
    combina modelele cerute cu modelele de rezerva si pastreaza fiecare model o singura data

    @param groups listele de modele care trebuie puse in ordinea de incercare
    @return lista finala de modele, fara duplicate
    """
    ordered = []
    seen = set()
    for group in groups:
        for model_name in group:
            candidate = str(model_name or "").strip()
            if candidate and candidate not in seen:
                ordered.append(candidate)
                seen.add(candidate)
    return ordered


_OLLAMA_PREFERRED = _unique_models(
    [REQUESTED_OLLAMA_MODEL, REQUESTED_OLLAMA_MODEL_FAST],
    [
        "qwen2.5:1.5b",
        "gemma3:1b",
        "gemma3:270m-it-qat",
        "qwen2.5:0.5b",
        "gemma4:latest",
        "gemma4",
        "gemma3:4b",
        "gemma3:12b",
        "mistral:7b",
        "qwen3:8b",
    ],
)
_OLLAMA_PREFERRED_FAST = _unique_models(
    [REQUESTED_OLLAMA_MODEL_FAST, REQUESTED_OLLAMA_MODEL],
    [
        "gemma3:1b",
        "gemma3:270m-it-qat",
        "qwen2.5:0.5b",
        "qwen2.5:1.5b",
        "gemma3:4b",
        "gemma4",
        "qwen3:8b",
        "mistral:7b",
    ],
)


def _available_ollama_models():
    """
    citeste modelele instalate in serviciul Ollama local

    @return multimea numelor de modele disponibile local
    """
    try:
        import ollama
        return {item.get("model", "") for item in ollama.list().get("models", []) if item.get("model")}
    except Exception:
        return set()


def _matches_available_model(candidate, available_names):
    """
    verifica daca modelul cerut corespunde unuia dintre modelele disponibile

    @param candidate modelul cerut in configurarea aplicatiei
    @param available_names modelele gasite in Ollama local
    @return true daca modelul cerut poate fi folosit, altfel false
    """
    candidate = str(candidate or "").strip()
    if not candidate:
        return False
    if candidate in available_names:
        return True
    if ":" in candidate:
        base = candidate.split(":", 1)[0]
        return any(name == candidate or name.startswith(base + ":") for name in available_names)
    return any(name == candidate or name.startswith(candidate + ":") for name in available_names)


def _wait_for_ollama_models(required_models, timeout_seconds=600, poll_seconds=3):
    """
    asteapta pana cand modelele necesare devin disponibile sau expira timpul alocat

    @param required_models modelele Ollama necesare pentru pornirea normala a asistentului
    @param timeout_seconds timpul maxim de asteptare, in secunde
    @param poll_seconds intervalul dintre doua verificari consecutive
    @return true daca modelele au fost gasite la timp, altfel false
    """
    import time

    timeout_seconds = max(int(timeout_seconds or 0), 0)
    deadline = time.time() + timeout_seconds
    last_status = None

    while True:
        available_names = _available_ollama_models()
        if available_names:
            missing = [model for model in required_models if model and not _matches_available_model(model, available_names)]
            if not missing:
                return True
            status = "lipsesc modelele: " + ", ".join(missing)
        else:
            status = "API-ul Ollama nu raspunde inca"

        if status != last_status:
            print("[startup] Astept Ollama - " + status)
            last_status = status

        if time.time() >= deadline:
            print(
                "[startup] Timeout dupa "
                + str(timeout_seconds)
                + "s. Continui cu selectie best-effort a modelelor Ollama."
            )
            return False

        time.sleep(poll_seconds)

def _pick_best_ollama_model(preferred_list, fallback):
    """
    alege primul model disponibil din ordinea de preferinta configurata

    @param preferred_list modelele incercate in ordinea preferata
    @param fallback modelul folosit daca nu se gaseste niciun model preferat
    @return numele modelului Ollama ales pentru rulare
    """
    try:
        available_names = _available_ollama_models()
        for candidate in preferred_list:
            if _matches_available_model(candidate, available_names):
                if candidate in available_names:
                    return candidate
                base = candidate.split(":", 1)[0]
                for name in available_names:
                    if name.startswith(base + ":"):
                        return name
    except Exception:
        pass
    return fallback


OLLAMA_MODEL = _pick_best_ollama_model(_OLLAMA_PREFERRED, REQUESTED_OLLAMA_MODEL)
OLLAMA_MODEL_FAST = _pick_best_ollama_model(_OLLAMA_PREFERRED_FAST, REQUESTED_OLLAMA_MODEL_FAST)
OLLAMA_READY = _wait_for_ollama_models(
    [OLLAMA_MODEL_FAST, OLLAMA_MODEL],
    timeout_seconds=OLLAMA_STARTUP_TIMEOUT,
)
print(f"Ollama main model  : {OLLAMA_MODEL}")
print(f"Ollama fast model  : {OLLAMA_MODEL_FAST}")
if not OLLAMA_READY:
    print(
        "[startup] Modelele configurate in .env nu au fost confirmate la timp; "
        "vet-chat continua cu selectia disponibila local."
    )


print("Se incarca modelul final...")
HOMEFOCUS_LOADED = False
homefocus_diagnosis_model = None
homefocus_severity_model = None
homefocus_metadata = {}

try:
    homefocus_diagnosis_model, homefocus_severity_model, homefocus_metadata = load_final_models(MODEL_DIR)
    MODELS_LOADED = True
    HOMEFOCUS_LOADED = True
    print("Modelul final a fost incarcat pentru vet-chat.")
except Exception as e:
    print("EROARE la incarcare model final: " + str(e))
    MODELS_LOADED = False


def load_matching_symptom_vocabulary():
    """
    incarca vocabularul folosit la recunoasterea simptomelor din conversatie

    @return lista simptomelor cunoscute si sursa din care au fost incarcate
    """
    dataset_path = BASE_DIR / "dataset" / "final_dataset.csv"
    try:
        df = pd.read_csv(
            str(dataset_path),
            usecols=lambda c: str(c).startswith("symptom"),
        )
        symptoms = set()
        for column in df.columns:
            values = (
                df[column]
                .dropna()
                .astype(str)
                .str.strip()
                .str.lower()
            )
            symptoms.update(v for v in values if v)
        if symptoms:
            return sorted(symptoms), f"{dataset_path} ({len(symptoms)} symptoms)"
    except Exception as exc:
        print("WARN: Nu am putut incarca vocabularul final din dataset: " + str(exc))

    try:
        with open(BASE_DIR / "symptom_canonical.json", "r", encoding="utf-8") as f:
            fallback = [str(item).strip().lower() for item in json.load(f) if str(item).strip()]
        return fallback, "symptom_canonical.json fallback"
    except Exception:
        return [], "no symptom vocabulary available"


canonical_symptoms, CANONICAL_SOURCE = load_matching_symptom_vocabulary()


_EMBED_MODEL_NAME = "paraphrase-multilingual-mpnet-base-v2"
_EMBED_FALLBACK   = "all-MiniLM-L6-v2"

try:
    from sentence_transformers import SentenceTransformer
    try:
        embed_model = SentenceTransformer(_EMBED_MODEL_NAME)
        print(f"Sentence-transformer incarcat: {_EMBED_MODEL_NAME}")
    except Exception:
        embed_model = SentenceTransformer(_EMBED_FALLBACK)
        print(f"Fallback la {_EMBED_FALLBACK}")

    if canonical_symptoms:
        raw_embs   = embed_model.encode(canonical_symptoms, show_progress_bar=False,
                                        batch_size=64, normalize_embeddings=True)
        canon_embs = raw_embs
    else:
        canon_embs = np.array([])
    print(
        "Embeddings incarcate si normalizate pentru "
        + str(len(canonical_symptoms))
        + " simptome din vocabularul final ("
        + CANONICAL_SOURCE
        + ")."
    )
except Exception as e:
    print("EROARE sentence-transformers: " + str(e))
    embed_model = None
    canon_embs  = np.array([])


RO_EN = {
    "febra": "fever", "temperatura ridicata": "high fever", "temperatura mare": "high fever",
    "pierdere in greutate": "weight loss", "scadere in greutate": "weight loss",
    "slabire": "weight loss",
    "diaree": "diarrhea", "scaun lichid": "diarrhea",
    "tuse": "coughing", "tuseste": "coughing",
    "stranut": "nasal discharge", "stranuturi": "nasal discharge",
    "durere": "pain", "dureri": "pain", "durere abdominala": "pain",
    "dureri abdominale": "pain",
    "letargie": "lethargy", "oboseala": "fatigue", "somnolenta": "lethargy",
    "depresie": "Depression", "trist": "Depression", "apatie": "Apathy",
    "varsaturi": "vomiting", "voma": "vomiting", "vomitat": "vomiting",
    "slabiciune": "weakness",
    "lipsa pofta de mancare": "loss of appetite", "nu mananca": "loss of appetite",
    "anorexie": "loss of appetite", "apetit scazut": "reduced appetite",
    "secretii nazale": "nasal discharge", "nas curgator": "nasal discharge",
    "schioapata": "Lameness", "schiopatare": "Lameness",
    "umflatura": "Swelling", "inflamat": "Swelling",
    "dificultati de respiratie": "difficulty breathing",
    "respiratie grea": "difficulty breathing",
    "respira greu": "difficulty breathing",
    "respira repede": "rapid breathing",
    "deshidratare": "dehydration",
    "orbire": "Blindness", "nu vede": "Blindness",
    "convulsii": "Convulsion", "seizuri": "Seizures", "crize": "Seizures",
    "caderea parului": "Hair loss", "pierdere de par": "Hair loss",
    "piele iritata": "Skin rashes", "eruptie cutanata": "Skin rashes",
    "mancarime": "Itching", "se scarpina": "Scratching",
    "vomita cu sange": "Blood from mouth", "varsaturi cu sange": "Blood from mouth",
    "voma cu sange": "Blood from mouth", "sange din gura": "Blood from mouth",
    "hematemeza": "Blood from mouth",
    "diaree cu sange": "bloody diarrhea", "diaree sangeroasa": "bloody diarrhea",
    "sangerare": "Bleeding wounds",
    "sange in scaun": "bloody diarrhea", "sange in urina": "hematuria",
    "constipatie": "Constipation",
    "tremuraturi": "Tremors",
    "paralizie": "Paralysis",
    "ochi rosii": "Red Eye",
    "secretii oculare": "Discharge from eye",
    "greata": "Nausea",
    "balonare": "Distended stomach",
    "icter": "Jaundice", "galben": "Jaundice",
    "agresivitate": "Aggressiveness", "agresiv": "Aggressiveness",
    "agitat": "Restlessness", "agitatie": "Restlessness", "nervos": "Restlessness",
    "se impleticeste": "Staggering", "mers necoordinat": "Staggering",
    "frisoane": "Chills",
    "salivatie excesiva": "drooling", "bale": "drooling",
    "rani": "Wounds", "rana": "Wounds",
    "respira greu": "difficulty breathing", "respira repede": "rapid breathing",
    "nu bea apa": "dehydration",
    "crestere in greutate": "Weight gain",
    "artrita": "Arthritis", "dureri articulare": "Joint pain",
    "dureri musculare": "Muscle pain",
    "probleme urinare": "urination problem",
    "scaun negru": "black stool", "scaun cu sange": "bloody diarrhea",
    "miros urat": "Bad smell",
    "respiratie urat mirositoare": "Bad breath", "halena": "Bad breath",
    "pete pe piele": "Skin rashes",
    "noduli": "Nodule", "noduri": "Nodule",
    "tumoare": "Tumour", "tumori": "Tumour",
    "inflamatie": "Inflammation",
    "tuse puternica": "Strong cough",
    "ochi umflati": "Swelling of eye",
    "gat umflat": "Swelling of neck",
}


def _tokenize_input(user_text: str) -> list[str]:
    """
    imparte mesajul utilizatorului in termeni normalizati pentru comparare

    @param user_text mesajul scris de utilizator in conversatie
    @return lista de fragmente si expresii scurte care pot fi comparate cu vocabularul de simptome
    """
    text = user_text.lower()
    for delim in [",", ";", "\n", ".", " si ", " and ", " & ", " cu ", " cu "]:
        text = text.replace(delim, "|")
    tokens = [t.strip() for t in text.split("|") if len(t.strip()) > 2]


    augmented = list(tokens)
    words_all = [w for tok in tokens for w in tok.split()]
    for i in range(len(words_all) - 1):
        bigram = words_all[i] + " " + words_all[i + 1]
        if bigram not in augmented and len(bigram) > 4:
            augmented.append(bigram)
    return augmented


def match_symptoms_semantic(user_text: str, debug: bool = False) -> list[str]:
    """
    recunoaste simptomele din text folosind asemanarea semantica si regulile vocabularului

    @param user_text textul din care se cauta simptome
    @param debug daca este true, afiseaza in consola potrivirile gasite pentru verificare
    @return simptomele potrivite cu vocabularul cunoscut
    """
    if embed_model is None or len(canon_embs) == 0:
        return []

    tokens = _tokenize_input(user_text)

    enriched = list(tokens)
    for tok in tokens:
        en = RO_EN.get(tok)
        if en and en not in enriched:
            enriched.append(en)

    if not enriched:
        return []


    query_embs = embed_model.encode(enriched, show_progress_bar=False,
                                    normalize_embeddings=True)
    sim_matrix = query_embs @ canon_embs.T

    matched = {}
    for i, tok in enumerate(enriched):
        top_idx = np.argsort(sim_matrix[i])[::-1][:TOP_K_MATCHES]
        best_score = float(sim_matrix[i][top_idx[0]])
        if best_score >= MATCH_THRESHOLD:
            sym = canonical_symptoms[top_idx[0]]

            if sym not in matched or best_score > matched[sym]:
                matched[sym] = best_score
            if debug:
                print(f"   '{tok}' -> '{sym}' (score={best_score:.3f})")
        elif debug:
            best_name = canonical_symptoms[top_idx[0]]
            print(f"   '{tok}' -> NO MATCH (best='{best_name}', score={best_score:.3f})")

    return list(matched.keys())


CHAT_SYMPTOM_MAP = [

    ("nu mananca", "loss of appetite"),
    ("nu mănâncă", "loss of appetite"),
    ("nu prea mananca", "reduced feed intake"),
    ("nu prea mănâncă", "reduced feed intake"),
    ("nu mai mananca", "loss of appetite"),
    ("nu mai mănâncă", "loss of appetite"),
    ("not eating", "loss of appetite"),
    ("refuza mancarea", "loss of appetite"),
    ("refuză mâncarea", "loss of appetite"),
    ("apetit absent", "loss of appetite"),
    ("apetit scazut", "reduced appetite"),
    ("apetit scăzut", "reduced appetite"),
    ("mananca mai putin", "reduced appetite"),
    ("mănâncă mai puțin", "reduced appetite"),
    ("mananca putin", "reduced appetite"),
    ("mănâncă puțin", "reduced appetite"),
    ("eats less", "reduced appetite"),
    ("reduced feed intake", "reduced feed intake"),
    ("feed intake reduced", "reduced feed intake"),
    ("aport alimentar redus", "reduced feed intake"),
    ("consum redus de hrana", "reduced feed intake"),
    ("consum redus de hrană", "reduced feed intake"),
    ("reduced appetite", "reduced appetite"),
    ("poor appetite", "poor appetite"),
    ("loss of appetite", "loss of appetite"),
    ("refuza apa", "dehydration"),
    ("refuză apa", "dehydration"),
    ("bea foarte putina apa", "dehydration"),
    ("bea foarte puțină apă", "dehydration"),
    ("drinks very little", "dehydration"),
    ("bea foarte mult", "excessive thirst"),
    ("bea multa apa", "excessive thirst"),
    ("bea multă apă", "excessive thirst"),
    ("sete excesiva", "excessive thirst"),
    ("sete excesivă", "excessive thirst"),
    ("excessive thirst", "excessive thirst"),
    ("marked thirst", "marked thirst"),
    ("recent thirst increase", "recent thirst increase"),
    ("increased appetite", "increased appetite"),
    ("obesity history", "obesity history"),
    ("ketone breath", "ketone breath"),
    ("glucose instability", "glucose instability"),
    ("sete marcata", "marked thirst"),
    ("sete crescuta recent", "recent thirst increase"),
    ("apetit crescut", "increased appetite"),
    ("istoric de obezitate", "obesity history"),
    ("respiratie cu miros de acetona", "ketone breath"),
    ("instabilitate glicemica", "glucose instability"),
    ("polydipsia", "polydipsia"),
    ("deshidrat", "dehydration"),
    ("dehydration", "dehydration"),
    ("severely dehydrated", "severe dehydration"),
    ("severe dehydration", "severe dehydration"),
    ("mucoase uscate", "dehydration"),
    ("mucoase usor uscate", "dehydration"),
    ("mucoase ușor uscate", "dehydration"),
    ("dry mucous membranes", "dehydration"),
    ("pale gums", "pale gums"),
    ("mucoase palide", "pale gums"),
    ("colaps", "collapse"),
    ("collapse", "collapse"),
    ("letargie", "lethargy"),
    ("letargic", "lethargy"),
    ("apatic", "lethargy"),
    ("mai putin activ", "lethargy"),
    ("mai puțin activ", "lethargy"),
    ("less active", "lethargy"),
    ("lethargy", "lethargy"),
    ("fatigue", "fatigue"),
    ("obosit", "fatigue"),
    ("mai obosit", "fatigue"),
    ("apatic", "lethargy"),
    ("quiet behavior", "quiet behavior"),
    ("mai linistit", "quiet behavior"),
    ("mai liniștit", "quiet behavior"),
    ("hiding", "hiding"),
    ("se ascunde", "hiding"),
    ("reduced playfulness", "reduced playfulness"),
    ("mai putin jucaus", "reduced playfulness"),
    ("mai puțin jucăuș", "reduced playfulness"),
    ("weakness", "weakness"),
    ("slabiciune", "weakness"),
    ("slăbiciune", "weakness"),


    ("high fever", "high fever"),
    ("febra mare", "high fever"),
    ("febra", "fever"),
    ("febră", "fever"),
    ("fever", "fever"),


    ("coughing", "coughing"),
    ("cough", "coughing"),
    ("tuse", "coughing"),
    ("tuseste", "coughing"),
    ("tușește", "coughing"),
    ("stranuta", "nasal discharge"),
    ("strănută", "nasal discharge"),
    ("sneezing", "nasal discharge"),
    ("wet cough", "wet cough"),
    ("tuse umeda", "wet cough"),
    ("tuse umedă", "wet cough"),
    ("intermittent cough", "intermittent cough"),
    ("secretii nazale", "nasal discharge"),
    ("secreții nazale", "nasal discharge"),
    ("scurgeri nazale", "nasal discharge"),
    ("nasal discharge", "nasal discharge"),
    ("runny nose", "nasal discharge"),
    ("purulent discharge", "purulent discharge"),
    ("secretii purulente", "purulent discharge"),
    ("secreții purulente", "purulent discharge"),
    ("difficulty breathing", "difficulty breathing"),
    ("labored breathing", "difficulty breathing"),
    ("respira greu", "difficulty breathing"),
    ("respiră greu", "difficulty breathing"),
    ("respira mai greu", "difficulty breathing"),
    ("respiră mai greu", "difficulty breathing"),
    ("dispnee", "difficulty breathing"),
    ("rapid breathing", "rapid breathing"),
    ("respira repede", "rapid breathing"),
    ("respiră repede", "rapid breathing"),
    ("panting", "panting"),
    ("gafaie", "panting"),
    ("gâfâie", "panting"),
    ("crackles", "crackles"),
    ("raluri", "crackles"),
    ("eye discharge", "eye discharge"),
    ("secretii oculare", "eye discharge"),
    ("secreții oculare", "eye discharge"),


    ("vomiting", "vomiting"),
    ("vomit", "vomiting"),
    ("repeated vomiting", "vomiting"),
    ("varsaturi", "vomiting"),
    ("vărsături", "vomiting"),
    ("a varsat", "vomiting"),
    ("a vărsat", "vomiting"),
    ("bloody vomiting", "bloody vomiting"),
    ("varsaturi cu sange", "bloody vomiting"),
    ("vărsături cu sânge", "bloody vomiting"),
    ("diarrhea", "diarrhea"),
    ("watery diarrhea", "diarrhea"),
    ("frequent watery diarrhea", "diarrhea"),
    ("diaree", "diarrhea"),
    ("scaune moi", "diarrhea"),
    ("scaun moale", "diarrhea"),
    ("bloody diarrhea", "bloody diarrhea"),
    ("diaree cu sange", "bloody diarrhea"),
    ("diaree cu sânge", "bloody diarrhea"),
    ("sange in scaun", "bloody diarrhea"),
    ("sânge în scaun", "bloody diarrhea"),
    ("bloody stool", "bloody diarrhea"),
    ("mucus diarrhea", "mucus diarrhea"),
    ("mucus in scaun", "mucus diarrhea"),
    ("mucus în scaun", "mucus diarrhea"),
    ("black stool", "black stool"),
    ("scaun negru", "black stool"),
    ("foul stool", "foul stool"),
    ("scaun urat mirositor", "foul stool"),
    ("scaun urât mirositor", "foul stool"),
    ("scaune diareice", "diarrhea"),
    ("diareic", "diarrhea"),
    ("apoasa", "diarrhea"),
    ("apoasă", "diarrhea"),
    ("pain", "pain"),
    ("abdominal discomfort", "pain"),
    ("abdominal cramps", "pain"),
    ("stomach cramps", "pain"),
    ("disconfort abdominal", "pain"),
    ("crampe abdominale", "pain"),
    ("crampe la stomac", "pain"),
    ("durere", "pain"),
    ("dureri", "pain"),
    ("severe pain", "severe pain"),
    ("durere severa", "severe pain"),
    ("durere severă", "severe pain"),
    ("colic signs", "colic signs"),
    ("colici", "colic signs"),
    ("se uita spre flancuri", "colic signs"),
    ("se uită spre flancuri", "colic signs"),
    ("se rostogoleste", "colic signs"),
    ("se rostogolește", "colic signs"),
    ("abdominal bloating", "abdominal bloating"),
    ("balonare", "abdominal bloating"),
    ("bloating", "bloating"),
    ("reduced fecal pellets", "reduced fecal pellets"),
    ("mai putine fecale", "reduced fecal pellets"),
    ("mai puține fecale", "reduced fecal pellets"),
    ("foarte putine fecale", "reduced fecal pellets"),
    ("foarte puține fecale", "reduced fecal pellets"),
    ("few feces", "reduced fecal pellets"),
    ("tooth grinding", "tooth grinding"),
    ("scrasneste din dinti", "tooth grinding"),
    ("scrâșnește din dinți", "tooth grinding"),
    ("flank pain", "flank pain"),
    ("durere in flanc", "flank pain"),
    ("durere în flanc", "flank pain"),


    ("frequent urination", "frequent urination"),
    ("urinating frequently", "frequent urination"),
    ("urinating very frequently", "frequent urination"),
    ("urinari foarte dese", "frequent urination"),
    ("urineaza foarte des", "frequent urination"),
    ("merge frecvent la litiera", "frequent urination"),
    ("merge des la litiera", "frequent urination"),
    ("urineaza des", "frequent urination"),
    ("urinează des", "frequent urination"),
    ("urinari frecvente", "frequent urination"),
    ("urinări frecvente", "frequent urination"),
    ("recent urination increase", "recent urination increase"),
    ("urineaza mai des", "recent urination increase"),
    ("urinează mai des", "recent urination increase"),
    ("small amounts each time", "lower urinary pain"),
    ("small amounts of urine", "lower urinary pain"),
    ("passes small amounts", "lower urinary pain"),
    ("cantitati mici", "lower urinary pain"),
    ("cantitati mici de urina", "lower urinary pain"),
    ("painful when urinating", "lower urinary pain"),
    ("pain when urinating", "lower urinary pain"),
    ("dysuria", "lower urinary pain"),
    ("disurie", "lower urinary pain"),
    ("inconfort la urinare", "lower urinary pain"),
    ("se chinuie la urinare", "lower urinary pain"),
    ("se chinuie cand urineaza", "lower urinary pain"),
    ("se chinuie cand merge la litiera", "lower urinary pain"),
    ("miauna la urinare", "lower urinary pain"),
    ("strains when urinating", "lower urinary pain"),
    ("straining to urinate", "lower urinary pain"),
    ("licks the genital area", "lower urinary pain"),
    ("linge zona genitala", "lower urinary pain"),
    ("genital area often", "lower urinary pain"),
    ("hematuria", "hematuria"),
    ("blood in urine", "hematuria"),
    ("pink urine", "hematuria"),
    ("slightly pink urine", "hematuria"),
    ("urine looked slightly pink", "hematuria"),
    ("urina rozalie", "hematuria"),
    ("urina usor rozalie", "hematuria"),
    ("sange in urina", "hematuria"),
    ("sânge în urină", "hematuria"),
    ("polyuria", "polyuria"),


    ("weight loss", "weight loss"),
    ("lost weight", "weight loss"),
    ("has lost weight", "weight loss"),
    ("slabit", "weight loss"),
    ("slăbit", "weight loss"),
    ("a slabit", "weight loss"),
    ("a slăbit", "weight loss"),
    ("a slabit mult", "weight loss"),
    ("a slăbit mult", "weight loss"),
    ("slabeste", "weight loss"),
    ("slăbește", "weight loss"),
    ("pierdere in greutate", "weight loss"),
    ("pierdere în greutate", "weight loss"),
    ("chronic weight loss", "chronic weight loss"),
    ("rapid weight loss", "rapid weight loss"),
    ("mild weight loss", "mild weight loss"),
    ("poor growth", "poor growth"),
    ("pot belly", "pot belly"),
    ("visible segments", "visible segments"),
    ("worm segments", "worm segments"),
    ("worms in stool", "worm segments"),
    ("segments in stool", "visible segments"),
    ("chronic malabsorption", "chronic malabsorption"),
    ("variable stool", "variable stool"),
    ("intermittent diarrhea", "intermittent diarrhea"),
    ("piloerection", "piloerection"),
    ("recurrent episodes", "recurrent episodes"),
    ("repeated episodes", "repeated episodes"),
    ("anal irritation", "anal irritation"),
    ("polyphagia", "increased appetite"),
    ("drinking much more than usual", "recent thirst increase"),
    ("urinating much more than usual", "polyuria"),
    ("crestere insuficienta", "poor growth"),
    ("abdomen marit", "pot belly"),
    ("segmente vizibile", "visible segments"),
    ("segmente de viermi", "worm segments"),
    ("malabsorbtie cronica", "chronic malabsorption"),
    ("scaun variabil", "variable stool"),
    ("diaree intermitenta", "intermittent diarrhea"),
    ("par zburlit", "piloerection"),
    ("blana zburlita", "piloerection"),
    ("episoade recurente", "recurrent episodes"),
    ("episoade repetate", "repeated episodes"),
    ("iritatie anala", "anal irritation"),
    ("prurit anal", "anal irritation"),
    ("miros de acetona", "ketone breath"),
    ("acetone smell", "ketone breath"),
    ("acetone smell on the breath", "ketone breath"),
    ("urineaza mai mult decat de obicei", "polyuria"),
    ("urinează mai mult decât de obicei", "polyuria"),
    ("bea mai mult decat de obicei", "recent thirst increase"),
    ("bea mai mult decât de obicei", "recent thirst increase"),


    ("itching", "itching"),
    ("scratching", "itching"),
    ("frequent scratching", "itching"),
    ("mancarime", "itching"),
    ("mâncărime", "itching"),
    ("prurit", "itching"),
    ("se scarpina", "itching"),
    ("excessive licking", "itching"),
    ("licking", "itching"),
    ("se scarpină", "itching"),
    ("skin lesions", "skin lesions"),
    ("crusts", "skin lesions"),
    ("dry crusts", "skin lesions"),
    ("small scabs", "skin lesions"),
    ("scabs", "skin lesions"),
    ("red irritated patches", "skin lesions"),
    ("skin patches", "skin lesions"),
    ("leziuni cutanate", "skin lesions"),
    ("leziuni pe piele", "skin lesions"),
    ("hair loss", "hair loss"),
    ("patches of hair loss", "hair loss"),
    ("small patches of hair loss", "hair loss"),
    ("caderea parului", "hair loss"),
    ("căderea părului", "hair loss"),
    ("alopecie", "hair loss"),
    ("localized swelling", "localized swelling"),
    ("umflatura", "localized swelling"),
    ("umflătură", "localized swelling"),
    ("umflat", "localized swelling"),
    ("red skin", "red skin"),
    ("irritated skin", "red skin"),
    ("red irritated skin", "red skin"),
    ("redness", "red skin"),
    ("piele rosie", "red skin"),
    ("piele roșie", "red skin"),
    ("scaly patches", "scaly patches"),
    ("dry crusts", "scaly patches"),
    ("cruste", "scaly patches"),
    ("bad smell", "bad smell"),
    ("mild bad smell", "bad smell"),
    ("ear inflammation", "ear inflammation"),
    ("urechi inflamate", "ear inflammation"),
    ("face rubbing", "face rubbing"),
    ("se freaca la fata", "face rubbing"),
    ("se freacă la față", "face rubbing"),
]


def normalize_match_text(value) -> str:
    """
    normalizeaza textul inainte de potrivirea expresiilor clinice

    @param value textul brut care trebuie comparat cu regulile clinice
    @return textul simplificat, fara diferente importante de diacritice, spatii sau litere mari
    """
    text = str(value or "").lower().replace("\r\n", "\n").replace("\r", "\n")
    broken_diacritic_replacements = {
        "f?r?": "fara",
        "v?rs?turi": "varsaturi",
        "v?rsat": "varsat",
        "s?nge": "sange",
        "secre?ii": "secretii",
        "str?nut": "stranut",
        "tu?e": "tuse",
        "respir?": "respira",
        "respira?ie": "respiratie",
        "temperatur?": "temperatura",
        "frecven??": "frecventa",
        "b?t?i": "batai",
        "m?nanc": "mananc",
        "sc?zut": "scazut",
        "ap?": "apa",
        "u?or": "usor",
        "g?lbui": "galbui",
        "umed?": "umeda",
        "productiv?": "productiva",
        "?i ": "si ",
        "verzui": "verzui",
        "r?m?n": "raman",
    }
    for src, dst in broken_diacritic_replacements.items():
        text = text.replace(src, dst)
    text = text.replace("?", " ")
    text = unicodedata.normalize("NFKD", text)
    text = "".join(ch for ch in text if not unicodedata.combining(ch))
    text = re.sub(r"[ \t]+", " ", text)
    return text


POSITIVE_REGEX_RULES = [
    (r"\b(?:mucoase|mucous membranes?)\b[^.!?\n]{0,25}\bpalid", "pale gums", 2.8),
    (r"\b(?:deshidrat|dehydrat)", "dehydration", 2.8),
    (r"\b(?:sever[ae]? deshidrat|severe dehydration)\b", "severe dehydration", 3.2),
    (r"\b(?:febra|febra|fever)\b[^.!?\n]{0,12}\b(?:mare|high)\b", "high fever", 3.0),
    (r"\b(?:colici|colic|se uita spre flancuri|se uită spre flancuri|looks? at (?:the )?flank|rolling|rostogol)", "colic signs", 3.3),
    (r"\b(?:foarte putine fecale|foarte puține fecale|mai putine fecale|mai puține fecale|few feces|reduced fecal pellets)\b", "reduced fecal pellets", 3.0),
    (r"\b(?:purulent|purulente?)\b[^.!?\n]{0,12}\b(?:discharge|secretii|secreții)\b", "purulent discharge", 3.0),
]


NEGATED_SYMPTOM_PATTERNS = [
    (r"\b(?:nu|n-am|nu am|fara|fără|no|not|without)\b[^.!?\n]{0,40}\b(?:varsaturi|vărsături|vomit|vomitat|vomiting|a vărsat|a varsat)\b", {"vomiting", "bloody vomiting"}),
    (r"\b(?:nu|n-am|nu am|fara|fără|no|not|without)\b[^.!?\n]{0,40}\b(?:regurgit|regurgita|regurgitation)\b", {"regurgitation"}),
    (r"\b(?:nu|n-am|nu am|fara|fără|no|not|without)\b[^.!?\n]{0,40}\b(?:diaree|diarrhea|diarree)\b", {"diarrhea", "bloody diarrhea", "mucus diarrhea", "black stool", "foul stool"}),
    (r"\b(?:scaunul|fecalele|stool)\b[^.!?\n]{0,30}\b(?:normal|normale|well formed|well-formed|bine format|bine formate)\b", {"diarrhea", "bloody diarrhea", "mucus diarrhea", "black stool", "foul stool"}),
    (r"\b(?:nu|n-am|nu am|fara|fără|no|not|without)\b[^.!?\n]{0,40}\b(?:sange|sânge|blood|bloody|hematuria)\b", {"bloody vomiting", "bloody diarrhea", "hematuria", "black stool"}),
    (r"\b(?:nu|n-am|nu am|fara|fără|no|not|without)\b[^.!?\n]{0,40}\b(?:secretii nazale|secreții nazale|scurgeri nazale|nasal discharge|runny nose)\b", {"nasal discharge", "purulent discharge"}),
    (r"\b(?:nu|n-am|nu am|fara|fără|no|not|without)\b[^.!?\n]{0,40}\b(?:tuse|tuș|cough|coughing)\b", {"coughing", "wet cough", "intermittent cough"}),
    (r"\b(?:nu|n-am|nu am|fara|fără|no|not|without)\b[^.!?\n]{0,50}\b(?:respira greu|respiră greu|dispnee|difficulty breathing|rapid breathing|panting|gafaie|gâfâie)\b", {"difficulty breathing", "rapid breathing", "panting"}),
    (r"\b(?:apetit(?:ul)?|eating|eats)\b[^.!?\n]{0,25}\b(?:normal|ok|bine|normally)\b", {"loss of appetite", "reduced appetite", "poor appetite"}),
    (r"\b(?:nu|n-am|nu am|fara|fără|no|not|without)\b[^.!?\n]{0,35}\b(?:mancarime|mâncărime|prurit|itching)\b", {"itching"}),
    (r"\b(?:nu|n-am|nu am|fara|fără|no|not|without)\b[^.!?\n]{0,40}\b(?:urineaza des|urinează des|frequent urination|hematuria|blood in urine)\b", {"frequent urination", "recent urination increase", "hematuria", "polyuria"}),
]


POSITIVE_REGEX_RULES.extend([
    (r"\b(?:temperatura|temperature|temp)\b[^.!?\n]{0,30}\b(?:40(?:[.,]\d+)?|41(?:[.,]\d+)?|42(?:[.,]\d+)?)\b", "high fever", 3.8),
    (r"\b(?:temperatura|temperature|temp)\b[^.!?\n]{0,30}\b(?:39[.,][5-9]|39[.,]\d{2,}|40(?:[.,]\d+)?)\b", "fever", 3.0),
    (r"\b(?:febra|febril|fever)\b[^.!?\n]{0,20}\b(?:mare|ridicata|high|persistent|persistenta)\b", "high fever", 3.6),
    (r"\b(?:febra|febril|fever)\b", "fever", 2.8),
    (r"\b(?:tuse|tuseste|cough(?:ing)?)\b[^.!?\n]{0,45}\b(?:umeda|productiva|productive|wet)\b", "wet cough", 3.7),
    (r"\b(?:tuse|tuseste|cough(?:ing)?)\b", "coughing", 3.0),
    (r"\b(?:stranut|stranuta|sneez(?:ing|es)?)\b", "nasal discharge", 2.3),
    (r"\b(?:secretii|scurgeri|discharge)\b[^.!?\n]{0,35}\b(?:nazale|nasal|nas)\b", "nasal discharge", 3.5),
    (r"\b(?:secretii|scurgeri|discharge)\b[^.!?\n]{0,70}\b(?:groase|galbui|verzui|purulent|purulente|yellow|green|thick)\b", "purulent discharge", 3.8),
    (r"\b(?:respira|respiratie|breathing)\b[^.!?\n]{0,45}\b(?:greu|dificil|dificultate|labored|difficulty|efort)\b", "difficulty breathing", 3.6),
    (r"\b(?:dispnee|dyspnea)\b", "difficulty breathing", 3.6),
    (r"\b(?:respira|respiratie|breathing|frecventa respiratorie|respiratory rate)\b[^.!?\n]{0,55}\b(?:repede|rapid|crescuta|accelerata|fast|increased|45|50|55|60|70|80)\b", "rapid breathing", 3.4),
    (r"\b(?:mucoase|mucous membranes?|gingii|gums)\b[^.!?\n]{0,45}\b(?:pal|pale|albastre|albastrui|cyanotic|blue)\b", "pale gums", 3.0),
    (r"\b(?:crt|timp de reumplere capilara|capillary refill)\b[^.!?\n]{0,30}\b(?:2[.,][5-9]|3|4|intarziat|delayed)\b", "dehydration", 2.7),
    (r"\b(?:sever[ae]? deshidrat|severe dehydration)\b", "severe dehydration", 3.4),
    (r"\b(?:deshidrat|dehydrat|bea putin|bea foarte putin|drinks? little|reduced drinking)\b", "dehydration", 2.8),
    (r"\b(?:apetit|mancare|mananca|hranire|feed|food|eating|appetite)\b[^.!?\n]{0,65}\b(?:scazut|redus|putin|mai putin|nu prea|refuza|absent|poor|reduced|less|decreased|low)\b", "reduced appetite", 3.2),
    (r"\b(?:nu prea mai vrea sa manance|refuza mancarea|nu mananca|not eating|refuses food)\b", "loss of appetite", 3.5),
    (r"\b(?:letarg|apatic|molesit|prostrat|culcat|letharg|obtund|quiet)\b", "lethargy", 3.0),
    (r"\b(?:obosit|fatigue|tired)\b", "fatigue", 2.4),
    (r"\b(?:diaree|diarrhea|scaune moi|scaun moale|scaune diareice)\b", "diarrhea", 3.1),
    (r"\b(?:diaree|scaun|fecale|stool)\b[^.!?\n]{0,45}\b(?:sange|sanger|bloody|blood)\b", "bloody diarrhea", 3.8),
    (r"\b(?:sange|blood)\b[^.!?\n]{0,35}\b(?:scaun|fecale|stool)\b", "bloody diarrhea", 3.8),
    (r"\b(?:mucus)\b[^.!?\n]{0,35}\b(?:scaun|fecale|stool|diaree|diarrhea)\b", "mucus diarrhea", 3.2),
    (r"\b(?:varsaturi|vomitat|vomita|vomiting|vomit)\b", "vomiting", 3.2),
    (r"\b(?:voma|varsaturi|vomiting)\b[^.!?\n]{0,45}\b(?:sange|bloody|blood)\b", "bloody vomiting", 3.8),
    (r"\b(?:colici|colic|se uita spre flancuri|looks? at (?:the )?flank|rolling|rostogol|loveste cu piciorul)\b", "colic signs", 3.6),
    (r"\b(?:foarte putine fecale|mai putine fecale|few feces|reduced fecal pellets|fecale putine)\b", "reduced fecal pellets", 3.2),
    (r"\b(?:durere|dureri|pain)\b", "pain", 2.8),
    (r"\b(?:durere severa|severe pain)\b", "severe pain", 3.5),
    (r"\b(?:urineaza des|urinari frecvente|frequent urination|urinating frequently|urinating very frequently)\b", "frequent urination", 3.4),
    (r"\b(?:sange in urina|hematuria|blood in urine|pink urine|slightly pink urine)\b", "hematuria", 3.8),
    (r"\b(?:painful when urinating|pain when urinating|dysuria|strains when urinating|straining to urinate|small amounts each time|small amounts of urine|passes small amounts|licks the genital area)\b", "lower urinary pain", 3.7),
    (r"\b(?:polyuria|urin(?:eaz|ati?)\s+mai\s+mult|urinating much more than usual)\b", "polyuria", 3.5),
    (r"\b(?:polydipsia|sete excesiva|sete marcata|excessive thirst|marked thirst|drinks? much more than usual|bea mai mult decat de obicei|bea mai mult decât de obicei)\b", "polydipsia", 3.5),
    (r"\b(?:recent thirst increase|sete crescuta recent|thirst (?:has )?increased|sete(?:a)? a crescut)\b", "recent thirst increase", 3.4),
    (r"\b(?:increased appetite|appetite (?:is )?increased|appetite increased|polyphagia|apetit crescut|mananca mai mult decat de obicei|mănâncă mai mult decât de obicei)\b", "increased appetite", 3.4),
    (r"\b(?:obesity history|istoric de obezitate|supraponder(?:al|ala)|obez(?:itate)?)\b", "obesity history", 3.1),
    (r"\b(?:ketone breath|acetone smell(?: on the breath)?|miros de acetona|respiratie cu miros de acetona|respira(?:tie)? cu miros dulceag)\b", "ketone breath", 3.8),
    (r"\b(?:glucose instability|instabilitate glicemica|glicem(?:ie|ia) oscilanta)\b", "glucose instability", 3.4),
    (r"\b(?:visible segments|worm segments|worms? in stool|segments? in stool|segmente vizibile|segmente de viermi)\b", "worm segments", 3.8),
    (r"\b(?:pot belly|abdomen marit|abdomen mărit)\b", "pot belly", 3.3),
    (r"\b(?:poor growth|crestere insuficienta|creștere insuficientă)\b", "poor growth", 3.2),
    (r"\b(?:chronic malabsorption|malabsorbtie cronica|malabsorbție cronică)\b", "chronic malabsorption", 3.4),
    (r"\b(?:variable stool|scaun variabil)\b", "variable stool", 3.0),
    (r"\b(?:intermittent diarrhea|diaree intermitenta|diaree intermitentă)\b", "intermittent diarrhea", 3.1),
    (r"\b(?:anal irritation|iritatie anala|iritație anală|prurit anal)\b", "anal irritation", 3.1),
    (r"\b(?:piloerection|par zburlit|blana zburlita|blană zburlită)\b", "piloerection", 2.8),
    (r"\b(?:mancarime|prurit|itching|scratching|se scarpina|excessive licking|licking)\b", "itching", 3.4),
    (r"\b(?:leziuni cutanate|leziuni pe piele|skin lesions|crusts|dry crusts|small scabs|scabs|red irritated patches|skin patches)\b", "skin lesions", 3.4),
    (r"\b(?:caderea parului|alopecie|hair loss|patches of hair loss|small patches of hair loss)\b", "hair loss", 3.2),
    (r"\b(?:umflatura|umflat|localized swelling|swelling)\b", "localized swelling", 2.8),
    (r"\b(?:irritated skin|red irritated skin|red skin|redness|roseata|piele rosie)\b", "red skin", 3.2),
    (r"\b(?:scaly patches|cruste|dry crusts)\b", "scaly patches", 3.0),
    (r"\b(?:bad smell|mild bad smell|miros urat|miros neplacut)\b", "bad smell", 2.9),
    (r"\b(?:tuse|tuseste|cough(?:ing)?)\b[^.!?\n]{0,55}\b(?:umeda|umed|productiva|productiv|productive|wet)\b", "wet cough", 3.9),
    (r"\b(?:wet|productive)\b[^.!?\n]{0,35}\b(?:cough|coughing)\b", "wet cough", 3.9),
    (r"\b(?:labored|difficult|difficulty)\b[^.!?\n]{0,35}\b(?:breathing|respiration)\b", "difficulty breathing", 3.7),
    (r"\b(?:faster|rapid|fast|increased)\b[^.!?\n]{0,35}\b(?:breathing|respiration|respiratory rate)\b", "rapid breathing", 3.5),
    (r"\b(?:thick|yellow|green|yellow-green|purulent)\b[^.!?\n]{0,45}\b(?:nasal discharge|discharge)\b", "purulent discharge", 3.8),
    (r"\b(?:agitat|agitatie|nelinistit|neliniste|restless|restlessness)\b", "restlessness", 3.3),
    (r"\b(?:dureri abdominale evidente|durere abdominala intensa|loveste cu piciorul|rostogol|se culca|se arunca|se uita spre flancuri)\b", "severe pain", 3.7),
    (r"\b(?:de\s*(?:\d{1,2})\s*ore|sudden onset|debut brusc|debut acut|acut)\b", "sudden onset", 3.1),
    (r"\b(?:nu prea mai mananca|nu mai mananca|aproape ca nu mai mananca|apetit(?:ul)?\s+(?:mult|foarte)\s+scazut|refuza mancarea|refuses food)\b", "loss of appetite", 3.7),
    (r"\b(?:apatic|prostrat|sta mai mult culcat|nu se ridica|marked lethargy)\b", "marked lethargy", 3.3),
])


NEGATED_SYMPTOM_PATTERNS.extend([
    (r"\b(?:nu|n am|nu am|fara|no|not|without)\b[^.!?,;\n]{0,18}\b(?:varsaturi|vomit|vomitat|vomiting|a varsat|regurgit)\b", {"vomiting", "bloody vomiting", "regurgitation"}),
    (r"\b(?:nu|n am|nu am|fara|no|not|without)\b[^.!?,;\n]{0,18}\b(?:diaree|diarrhea|scaune moi|scaun moale)\b", {"diarrhea", "bloody diarrhea", "mucus diarrhea", "black stool", "foul stool"}),
    (r"\b(?:scaunul|scaun|fecalele|fecale|stool)\b[^.!?\n]{0,45}\b(?:normal|normale|well formed|well-formed|bine format|bine formate)\b", {"diarrhea", "bloody diarrhea", "mucus diarrhea", "black stool", "foul stool"}),
    (r"\b(?:nu|n am|nu am|fara|no|not|without)\b[^.!?,;\n]{0,18}\b(?:sange|blood|bloody|hematuria)\b", {"bloody vomiting", "bloody diarrhea", "hematuria", "black stool"}),
    (r"\b(?:nu|n am|nu am|fara|no|not|without)\b[^.!?,;\n]{0,18}\b(?:secretii nazale|scurgeri nazale|nasal discharge|runny nose)\b", {"nasal discharge", "purulent discharge"}),
    (r"\b(?:nu|n am|nu am|fara|no|not|without)\b[^.!?,;\n]{0,18}\b(?:tuse|cough|coughing)\b", {"coughing", "wet cough", "intermittent cough"}),
    (r"\b(?:nu|n am|nu am|fara|no|not|without)\b[^.!?,;\n]{0,24}\b(?:respira greu|dispnee|difficulty breathing|rapid breathing|panting|gafaie)\b", {"difficulty breathing", "rapid breathing", "panting"}),
    (r"\b(?:apetit(?:ul)?|mancarea|mananca|eating|eats)\b[^.!?\n]{0,35}\b(?:normal|ok|bine|normally)\b", {"loss of appetite", "reduced appetite", "poor appetite"}),
    (r"\b(?:nu|n am|nu am|fara|no|not|without)\b[^.!?\n]{0,60}\b(?:mancarime|prurit|itching|se scarpina)\b", {"itching"}),
    (r"\b(?:nu|n am|nu am|fara|no|not|without)\b[^.!?\n]{0,70}\b(?:leziuni cutanate|leziuni pe piele|skin lesions|roseata|red skin)\b", {"skin lesions", "red skin", "scaly patches"}),
    (r"\b(?:nu|n am|nu am|fara|no|not|without)\b[^.!?\n]{0,70}\b(?:urineaza des|urinari frecvente|frequent urination|hematuria|blood in urine|modificari ale urinei|urinary changes)\b", {"frequent urination", "recent urination increase", "hematuria", "polyuria"}),
    (r"\b(?:nu|n am|nu am|fara|no|not|without)\b[^.!?,;\n]{0,18}\b(?:collapse|colaps)\b", {"collapse"}),
    (r"\b(?:nu|n am|nu am|fara|no|not|without)\b[^.!?,;\n]{0,24}\b(?:weakness|slabiciune)\b", {"weakness", "fatigue"}),
    (r"\b(?:fara|no|not|without)\b[^.!?,;\n]{0,24}\b(?:respiratory distress|distres respirator)\b", {"difficulty breathing", "rapid breathing", "panting"}),
    (r"\b(?:no|not|without)\b[^.!?\n]{0,30}\b(?:pale|blue|yellow)\b[^.!?\n]{0,30}\b(?:discoloration)\b", {"pale gums"}),
    (r"\b(?:pink|roz)\b[^.!?\n]{0,20}\b(?:moist|umede)\b", {"pale gums"}),
    (r"\b(?:without|no|not)\b[^.!?\n]{0,25}\b(?:obvious\s+)?severe dehydration\b", {"severe dehydration", "dehydration"}),
    (r"\b(?:hydration appears fair|hydration appears normal|overall hydration appears normal|overall hydration appears fair|well hydrated|adequate hydration)\b", {"severe dehydration", "dehydration"}),
])


def remove_negated_symptoms(raw_text, matched_symptoms):
    """
    elimina simptomele pe care utilizatorul le-a negat explicit

    @param raw_text mesajul original in care se cauta formulari de negare
    @param matched_symptoms simptomele gasite inainte de filtrarea negarilor
    @return lista simptomelor ramase dupa eliminarea celor negate
    """
    text = normalize_match_text(raw_text)
    filtered = []
    removed = set()

    for pattern, symptoms_to_remove in NEGATED_SYMPTOM_PATTERNS:
        if re.search(pattern, text):
            removed.update(sym.lower() for sym in symptoms_to_remove)


    if re.search(r"\b(?:nu|n am|nu am|fara|no|not|without)\b[^.!?,;\n]{0,18}\b(?:collapse|colaps)\b", text):
        removed.add("collapse")
    if re.search(r"\b(?:nu|n am|nu am|fara|no|not|without)\b[^.!?,;\n]{0,24}\b(?:weakness|slabiciune)\b", text):
        removed.update({"weakness", "fatigue"})
    if re.search(r"\b(?:fara|no|not|without)\b[^.!?,;\n]{0,24}\b(?:respiratory distress|distres respirator)\b", text):
        removed.update({"difficulty breathing", "rapid breathing", "panting"})
    if re.search(r"\b(?:frecventa respiratorie|respiratory rate)\b[^.!?\n]{0,20}\b(?:1[0-9]|2[0-9]|30)\b", text):
        removed.update({"difficulty breathing", "rapid breathing", "panting"})
    if re.search(r"\b(?:nu|n am|nu am|fara|fără|no|not|without)\b[^.!?\n]{0,45}\b(?:tuse|cough|respiratie grea|dificultati de respiratie|difficulty breathing)\b", text):
        removed.update({"coughing", "wet cough", "intermittent cough", "difficulty breathing", "rapid breathing", "panting"})
    if re.search(r"\b(?:fara|fără|no|not|without)\b[^.!?,;\n]{0,28}\b(?:efort respirator|respiratory effort)\b", text):
        removed.update({"difficulty breathing", "rapid breathing", "panting"})


    if re.search(r"\b(?:without|fara|fără|no)\b[^.!?,;\n]{0,18}\b(?:visible\s+)?blood\b", text):
        if re.search(r"\b(?:repeated\s+vomiting|vomiting\s+occurs|vomiting\s+after|has had\s+vomiting|vomiting\b)", text):
            removed.discard("vomiting")
        if re.search(r"\b(?:watery\s+diarrhea|frequent\s+watery\s+diarrhea|has had\s+diarrhea|diarrhea\b)", text):
            removed.discard("diarrhea")

    for symptom in matched_symptoms or []:
        clean = str(symptom).strip().lower()
        if clean and clean not in removed:
            filtered.append(clean)

    return filtered


def match_positive_symptoms(user_text: str, debug: bool = False, use_semantic: bool = True) -> list[str]:
    """
    intoarce doar simptomele afirmate sau deduse pozitiv din mesaj

    @param user_text mesajul utilizatorului din care se cauta simptome
    @param debug activeaza informatii suplimentare pentru verificarea potrivirilor
    @param use_semantic stabileste daca se foloseste si potrivirea semantica, nu doar regulile directe
    @return lista simptomelor confirmate ca fiind prezente
    """
    matched = []
    if use_semantic:
        matched = remove_negated_symptoms(user_text, match_symptoms_semantic(user_text, debug=debug))
    return enrich_symptoms_from_text(user_text, matched)


def enrich_symptoms_from_text(raw_text, matched_symptoms):
    """
    adauga in lista simptomele gasite prin expresii si reguli cunoscute

    @param raw_text textul clinic complet analizat
    @param matched_symptoms simptomele gasite deja prin potrivirea semantica sau directa
    @return lista simptomelor imbogatita si ordonata dupa relevanta
    """
    text = normalize_match_text(raw_text)
    scores = {}
    first_pos = {}

    def bump(symptom, weight, pos=None):
        """
        mareste scorul unui simptom si pastreaza pozitia indiciului care l-a sustinut

        @param symptom simptomul pentru care se creste scorul
        @param weight greutatea acordata indiciului gasit in text
        @param pos pozitia din text unde a fost gasit indiciul
        """
        clean = str(symptom).strip().lower()
        if not clean:
            return
        if pos is None or pos < 0:
            pos = len(text) + len(first_pos)
        if clean not in first_pos:
            first_pos[clean] = pos
        else:
            first_pos[clean] = min(first_pos[clean], pos)
        scores[clean] = max(scores.get(clean, 0.0), float(weight))

    for symptom in matched_symptoms or []:
        sym = str(symptom).strip().lower()
        bump(sym, 1.0, text.find(sym))

    for phrase, symptom in CHAT_SYMPTOM_MAP:
        idx = text.find(normalize_match_text(phrase))
        if idx != -1:
            bump(symptom, 3.0, idx)

    for pattern, symptom, weight in POSITIVE_REGEX_RULES:
        match = re.search(pattern, text)
        if match:
            bump(symptom, weight, match.start())

    filtered = remove_negated_symptoms(raw_text, list(scores.keys()))
    ranked = [
        (symptom, scores.get(symptom, 0.0), first_pos.get(symptom, len(text)))
        for symptom in filtered
    ]
    ranked.sort(key=lambda item: (-item[1], item[2], item[0]))
    return [symptom for symptom, _, _ in ranked]


def normalize_homefocus_species(species):
    """
    aduce specia la forma ceruta de modelul final

    @param species specia primita din frontend sau din conversatie
    @return specia normalizata pentru modelul final
    """
    species_lower = str(species or "").strip().lower()
    mapping = {
        "dog": "dogs", "dogs": "dogs", "canine": "dogs", "caine": "dogs", "câine": "dogs",
        "cat": "cats", "cats": "cats", "feline": "cats", "pisica": "cats", "pisică": "cats",
        "rabbit": "rabbits", "rabbits": "rabbits", "iepure": "rabbits",
        "horse": "horses", "horses": "horses", "cal": "horses",
        "cow": "cows", "cows": "cows", "cattle": "cows", "vaca": "cows", "vacă": "cows",
        "goat": "goats", "goats": "goats", "capra": "goats", "capră": "goats",
        "sheep": "sheep", "oaie": "sheep",
        "pig": "pigs", "pigs": "pigs", "porc": "pigs",
        "chicken": "chickens", "chickens": "chickens", "gaina": "chickens", "găină": "chickens",
        "duck": "ducks", "ducks": "ducks", "rata": "ducks", "rață": "ducks",
    }
    return mapping.get(species_lower, species_lower or "dogs")


def split_symptoms_for_homefocus(raw_text, matched_symptoms):
    """
    separa simptomele intr-o lista curata pentru modelul final

    @param raw_text textul complet din care au fost extrase simptomele
    @param matched_symptoms simptomele recunoscute inainte de curatarea finala
    @return lista simptomelor pregatite pentru modelul final
    """
    symptoms = []
    seen = set()
    enriched = enforce_dermatology_dominant_symptoms(
        raw_text,
        enrich_symptoms_from_text(raw_text, matched_symptoms),
    )
    for symptom in enriched:
        clean = str(symptom).lower().strip()
        if clean and clean not in seen:
            symptoms.append(clean)
            seen.add(clean)

    symptoms = symptoms[:5]
    while len(symptoms) < 5:
        symptoms.append("")
    return symptoms


def enforce_dermatology_dominant_symptoms(raw_text, symptoms):
    """
    pastreaza prioritatea indiciilor dermatologice atunci cand acestea domina descrierea

    @param raw_text textul clinic analizat
    @param symptoms simptomele recunoscute inainte de ajustare
    @return lista simptomelor ajustata pentru cazurile cu indicii dermatologice dominante
    """
    text = normalize_match_text(raw_text)
    current = [str(symptom).strip().lower() for symptom in symptoms or [] if str(symptom).strip()]
    symptom_set = set(current)

    dermatology_terms = [
        "prurit", "mancarime", "scarpina", "leziuni cutanate", "leziuni pe piele",
        "piele rosie", "roseata", "eritem", "cruste", "alopecie", "cadere de par",
        "urechi", "abdomen", "labe", "iarba", "plimbari",
    ]
    dermatology_symptoms = {
        "itching", "skin lesions", "hair loss", "red skin", "scaly patches",
        "ear inflammation", "face rubbing", "paw licking",
    }
    digestive_symptoms = {
        "vomiting", "bloody vomiting", "diarrhea", "bloody diarrhea",
        "mucus diarrhea", "black stool", "foul stool", "colic signs",
        "abdominal bloating", "bloating", "flatulence",
    }
    digestive_negated = bool(re.search(
        r"\b(?:fara|nu|n am|nu am|no|not|without)\b[^.!?\n]{0,70}"
        r"\b(?:varsaturi|vomit|vomiting|diaree|diarrhea)\b",
        text,
    )) or bool(re.search(
        r"\b(?:varsaturi|vomit|vomiting|diaree|diarrhea)\b[^.!?\n]{0,35}"
        r"\b(?:nu au fost observate|nu au fost|absente|lipsesc|absent)\b",
        text,
    ))

    derm_score = sum(1 for term in dermatology_terms if term in text)
    derm_score += len(symptom_set & dermatology_symptoms)
    if derm_score < 3 or not digestive_negated:
        return current

    preferred = ["itching", "skin lesions", "red skin", "hair loss", "scaly patches"]
    cleaned = [symptom for symptom in current if symptom not in digestive_symptoms]
    for symptom in reversed(preferred):
        if symptom in symptom_set or symptom in cleaned:
            cleaned = [item for item in cleaned if item != symptom]
            cleaned.insert(0, symptom)

    return cleaned


def predict_homefocus(animal_name, raw_text, matched_symptoms):
    """
    ruleaza modelul final folosind specia, textul clinic si simptomele recunoscute

    @param animal_name specia animalului selectata in interfata
    @param raw_text textul clinic complet folosit pentru context
    @param matched_symptoms simptomele extrase din conversatie
    @return rezultatul modelului final, cu diagnostic, severitate si diagnostice diferentiale
    """
    if not HOMEFOCUS_LOADED:
        return None

    symptoms = split_symptoms_for_homefocus(raw_text, matched_symptoms)
    duration_days = extract_duration_days_from_text(raw_text)
    result = predict_final_model(
        homefocus_diagnosis_model,
        homefocus_severity_model,
        homefocus_metadata,
        species=animal_name,
        age=0,
        symptoms=symptoms,
        duration_days=duration_days,
        top_k=5,
    )
    return {
        "disease": result["disease"],
        "raw_disease": result.get("raw_disease", result["disease"]),
        "confidence": round(result["confidence"], 1),
        "severity": result["severity"],
        "urgency": result["urgency"],
        "probability_level": result["probability_level"],
        "differential": result["differential"],
        "low_confidence": result.get("low_confidence", False),
        "symptoms_matched": [item for item in symptoms if str(item).strip()],
    }


def ml_predict(matched_symptoms, animal_name="Dog", raw_text=""):
    """
    pregateste simptomele si solicita predictia modelului veterinar

    @param matched_symptoms simptomele recunoscute in conversatie
    @param animal_name specia animalului pentru care se face predictia
    @param raw_text textul clinic complet folosit ca suport pentru predictie
    @return rezultatul clinic structurat pentru raspunsul final
    """
    final_result = predict_homefocus(animal_name, raw_text, matched_symptoms)
    if not final_result:
        raise RuntimeError("Final model confidence too low")

    return {
        "disease":           final_result["disease"],
        "raw_disease":       final_result.get("raw_disease", final_result["disease"]),
        "probability_level": final_result["probability_level"],
        "severity":          final_result["severity"],
        "urgency":           final_result["urgency"],
        "confidence":        round(final_result["confidence"], 1),
        "differential":      final_result["differential"],
        "symptoms_matched":  final_result.get("symptoms_matched", matched_symptoms),
        "low_confidence":    final_result.get("low_confidence", False),
    }


RO_DIAGNOSIS_MAP = {
    "canine hemorrhagic gastroenteritis": "Gastroenterită hemoragică canină",
    "canine acute gastroenteritis": "Gastroenterită acută canină",
    "canine bacterial gastroenteritis": "Gastroenterită bacteriană canină",
    "canine giardiasis intestinal parasitosis": "Parazitoză intestinală cu Giardia la câine",
    "canine hookworm intestinal parasitosis": "Parazitoză intestinală cu Ancylostoma la câine",
    "canine mixed intestinal parasitosis": "Parazitoză intestinală mixtă canină",
    "canine bacterial pneumonia": "Pneumonie bacteriană canină",
    "canine fungal pneumonia": "Pneumonie fungică canină",
    "canine aspiration pneumonia": "Pneumonie de aspirație canină",
    "canine chronic pneumonia": "Pneumonie cronică canină",
    "canine bacterial dermatitis": "Dermatită bacteriană canină",
    "canine fungal dermatitis": "Dermatită fungică canină",
    "canine allergic dermatitis": "Dermatită alergică canină",
    "canine atopic dermatitis": "Dermatită atopică canină",
    "canine ascending urinary tract infection": "Infecție ascendentă de tract urinar la câine",
    "canine bacterial urinary tract infection": "Infecție bacteriană de tract urinar la câine",
    "canine complicated urinary tract infection": "Infecție complicată de tract urinar la câine",
    "canine chronic urinary tract infection": "Infecție cronică de tract urinar la câine",
    "canine insulin-dependent diabetes mellitus": "Diabet zaharat insulinodependent canin",
    "companion aspiration pneumonia": "Pneumonie de aspirație la animal de companie",
    "companion acute gastroenteritis": "Gastroenterită acută la animal de companie",
    "companion ascending urinary tract infection": "Infecție ascendentă de tract urinar la animal de companie",
    "companion allergic dermatitis": "Dermatită alergică la animal de companie",
    "companion atopic dermatitis": "Dermatită atopică la animal de companie",
    "equine acute gastroenteritis": "Gastroenterită acută ecvină",
    "equine colic syndrome": "Sindrom de colică ecvină",
    "Canine severe respiratory infection / pneumonia suspicion": "Infecție respiratorie severă canină / suspiciune de pneumonie",
    "Severe systemic inflammatory/infectious syndrome": "Sindrom inflamator sau infecțios sistemic sever",
    "Canine Viral Disease": "Boală virală canină",
    "Pneumonia": "Pneumonie",
    "Malnutrition": "Malnutriție",
    "Viral Infection (Unspecified)": "Infecție virală nespecificată",
    "Bacterial Infection": "Infecție bacteriană",
    "Canine viral respiratory disease": "Boală respiratorie virală canină",
    "Bacterial pneumonia": "Pneumonie bacteriană",
    "Nasal trauma or foreign body with secondary infection": "Traumatism nazal sau corp străin cu infecție secundară",
    "Coagulopathy or systemic infection": "Coagulopatie sau infecție sistemică",
    "Bacterial infection": "Infecție bacteriană",
    "Viral infection": "Infecție virală",
    "Heat-related illness": "Afecțiune asociată supraîncălzirii",
    "Toxic or inflammatory condition": "Afecțiune toxică sau inflamatorie",
}

RO_URGENCY_MAP = {
    "Low": "Scăzută",
    "Medium": "Medie",
    "High": "Ridicată",
    "Critical": "Critică",
}

RO_SEVERITY_MAP = {
    "Mild": "Ușoară",
    "Moderate": "Moderată",
    "Mild-Moderate": "Ușoară-moderată",
    "Severe": "Severă",
    "Critical": "Critică",
}

RO_PROBABILITY_MAP = {
    "VERY LOW": "Foarte scăzută",
    "LOW": "Scăzută",
    "MEDIUM": "Medie",
    "HIGH": "Ridicată",
}


def detect_clinical_syndrome(ml_result):
    """
    determina sindromul clinic dominant din rezultatul modelului

    @param ml_result rezultatul intors de modelul antrenat, cu diagnostic si simptome potrivite
    @return numele sindromului clinic dominant folosit pentru recomandari si intrebari
    """
    symptoms = {str(item).strip().lower() for item in ml_result.get("symptoms_matched", []) if str(item).strip()}
    raw_disease = str(ml_result.get("raw_disease", ml_result.get("disease", ""))).lower()

    respiratory = {
        "coughing", "wet cough", "intermittent cough", "nasal discharge",
        "purulent discharge", "eye discharge", "difficulty breathing",
        "rapid breathing", "panting", "crackles",
    }
    digestive = {
        "vomiting", "bloody vomiting", "diarrhea", "bloody diarrhea", "mucus diarrhea",
        "black stool", "foul stool", "pain", "severe pain", "colic signs",
        "abdominal bloating", "bloating", "reduced fecal pellets", "flank pain",
        "reduced feed intake", "tooth grinding",
    }
    parasitic = {
        "visible segments", "worm segments", "anal irritation", "pot belly", "poor growth",
        "chronic malabsorption", "variable stool", "intermittent diarrhea",
        "piloerection", "recurrent episodes", "repeated episodes",
        "chronic weight loss", "mild weight loss",
    }
    urinary = {
        "frequent urination", "recent urination increase", "hematuria",
        "polyuria", "lower urinary pain", "kidney pain", "excessive thirst", "polydipsia",
    }
    dermatologic = {
        "itching", "skin lesions", "hair loss", "red skin", "scaly patches",
        "ear inflammation", "localized swelling", "coat changes", "face rubbing", "paw licking",
    }
    metabolic = {
        "polyuria", "polydipsia", "excessive thirst", "marked thirst",
        "recent thirst increase", "increased appetite", "weight loss",
        "rapid weight loss", "mild weight loss", "obesity history",
        "ketone breath", "glucose instability",
    }

    scores = {
        "respiratory": len(symptoms & respiratory),
        "digestive": len(symptoms & digestive),
        "parasitic_digestive": len(symptoms & parasitic),
        "urinary": len(symptoms & urinary),
        "dermatologic": len(symptoms & dermatologic),
        "metabolic": len(symptoms & metabolic),
    }
    if scores["metabolic"] >= 2 and scores["metabolic"] >= scores["urinary"]:
        return "metabolic"
    if scores["parasitic_digestive"] >= 2:
        return "parasitic_digestive"
    dominant = max(scores, key=scores.get)
    if scores[dominant] > 0:
        return dominant

    if any(token in raw_disease for token in ["pneum", "respir", "cough", "nasal"]):
        return "respiratory"
    if any(token in raw_disease for token in ["parasitosis", "roundworm", "hookworm", "tapeworm", "giard", "parasitic gastro"]):
        return "parasitic_digestive"
    if any(token in raw_disease for token in ["diabet", "glucose", "ketone"]):
        return "metabolic"
    if any(token in raw_disease for token in ["gastro", "enter", "vomit", "diarr", "colic"]):
        return "digestive"
    if any(token in raw_disease for token in ["urinary", "kidney", "cyst", "hematur"]):
        return "urinary"
    if any(token in raw_disease for token in ["dermat", "skin", "allergic", "atopic", "ringworm"]):
        return "dermatologic"
    return "general"


def translate_display_diagnosis_ro(label: str) -> str:
    """
    traduce eticheta diagnosticului intr-o formulare romaneasca potrivita pentru afisare

    @param label diagnosticul in forma interna sau in limba engleza
    @return diagnosticul formulat mai natural pentru afisarea in romana
    """
    value = str(label)
    if value in RO_DIAGNOSIS_MAP:
        return RO_DIAGNOSIS_MAP[value]

    dynamic_map = {
        "canine respiratory syndrome": "Sindrom respirator canin",
        "canine digestive syndrome": "Sindrom digestiv canin",
        "canine urinary syndrome": "Sindrom urinar canin",
        "canine dermatologic syndrome": "Sindrom dermatologic canin",
        "canine metabolic syndrome": "Sindrom metabolic canin",
        "canine parasitic digestive syndrome": "Sindrom digestiv parazitar canin",
        "canine systemic inflammatory/infectious syndrome": "Sindrom inflamator sau infecțios sistemic canin",
        "canine undifferentiated clinical syndrome": "Sindrom clinic canin nediferențiat",
        "rabbit respiratory syndrome": "Sindrom respirator la iepure",
        "rabbit digestive syndrome": "Sindrom digestiv la iepure",
        "rabbit urinary syndrome": "Sindrom urinar la iepure",
        "rabbit dermatologic syndrome": "Sindrom dermatologic la iepure",
        "rabbit metabolic syndrome": "Sindrom metabolic la iepure",
        "rabbit parasitic digestive syndrome": "Sindrom digestiv parazitar la iepure",
        "rabbit systemic inflammatory/infectious syndrome": "Sindrom inflamator sau infecțios sistemic la iepure",
        "equine digestive syndrome": "Sindrom digestiv ecvin",
        "equine respiratory syndrome": "Sindrom respirator ecvin",
        "equine metabolic syndrome": "Sindrom metabolic ecvin",
        "feline respiratory syndrome": "Sindrom respirator felin",
        "feline digestive syndrome": "Sindrom digestiv felin",
        "feline urinary syndrome": "Sindrom urinar felin",
        "feline dermatologic syndrome": "Sindrom dermatologic felin",
        "feline metabolic syndrome": "Sindrom metabolic felin",
        "small animal parasitic digestive syndrome": "Sindrom digestiv parazitar la animale de companie",
        "small animal metabolic syndrome": "Sindrom metabolic la animale de companie",
        "small animal undifferentiated clinical syndrome": "Sindrom clinic nediferențiat la animale de companie",
    }
    return dynamic_map.get(value, value)


def build_report_lists(ml_result, is_en=False):
    """
    construieste listele de constatari, recomandari si semne de alarma din raport

    @param ml_result rezultatul clinic calculat de modelul antrenat
    @param is_en stabileste daca listele sunt construite in engleza sau in romana
    @return investigatiile recomandate si pasii initiali de management
    """
    syndrome = detect_clinical_syndrome(ml_result)
    if is_en:
        if syndrome == "respiratory":
            investigations = [
                "Complete blood count (CBC)",
                "Thoracic radiograph",
                "Respiratory examination and auscultation review",
                "Upper airway/nasal examination",
                "Targeted infectious respiratory testing if clinically indicated",
            ]
            management = [
                "Monitor temperature, respiratory effort and hydration status",
                "Supportive care after full clinical examination",
                "Correlate imaging and respiratory findings before starting specific treatment",
            ]
        elif syndrome == "digestive":
            investigations = [
                "Complete blood count (CBC)",
                "Serum biochemistry panel",
                "Fecal examination",
                "Abdominal ultrasound",
                "Hydration and electrolyte assessment",
            ]
            management = [
                "Monitor hydration, food intake and stool output",
                "Supportive care and fluid/electrolyte rebalancing after full clinical examination",
                "Correlate abdominal findings and diagnostics before starting specific treatment",
            ]
        elif syndrome == "parasitic_digestive":
            investigations = [
                "Complete blood count (CBC)",
                "Serum biochemistry panel",
                "Serial fecal parasitology / flotation",
                "Targeted intestinal parasite testing if indicated",
                "Body weight and hydration assessment",
            ]
            management = [
                "Monitor stool pattern, appetite, body weight and hydration",
                "Supportive care after full clinical examination",
                "Correlate deworming history and parasitology results before starting specific treatment",
            ]
        elif syndrome == "urinary":
            investigations = [
                "Complete blood count (CBC)",
                "Serum biochemistry panel",
                "Urinalysis",
                "Urine sediment / culture if indicated",
                "Abdominal ultrasound",
            ]
            management = [
                "Monitor urination pattern, hydration and general condition",
                "Supportive care after full clinical examination",
                "Correlate urinary findings and diagnostics before starting specific treatment",
            ]
        elif syndrome == "dermatologic":
            investigations = [
                "Complete blood count (CBC)",
                "Skin cytology / skin scraping",
                "Dermatologic examination of affected areas",
                "Fungal / parasitic testing if indicated",
                "Targeted allergy or infection work-up if needed",
            ]
            management = [
                "Monitor lesion progression and pruritus severity",
                "Supportive local care after full clinical examination",
                "Correlate dermatologic findings and diagnostics before starting specific treatment",
            ]
        elif syndrome == "metabolic":
            investigations = [
                "Complete blood count (CBC)",
                "Serum biochemistry panel",
                "Blood glucose profile",
                "Urinalysis with glucose and ketones",
                "Electrolyte assessment",
            ]
            management = [
                "Monitor water intake, urination pattern, appetite and body weight",
                "Stabilize hydration and metabolic status after full clinical examination",
                "Correlate glucose and urine findings before starting or adjusting specific treatment",
            ]
        else:
            investigations = [
                "Complete blood count (CBC)",
                "Serum biochemistry panel",
                "Targeted imaging as clinically indicated",
                "Hydration and perfusion assessment",
                "Additional focused testing based on evolution",
            ]
            management = [
                "Monitor temperature, hydration status and food intake",
                "Supportive care after full clinical examination",
                "Correlate clinical findings and diagnostics before starting specific treatment",
            ]
        return investigations[:5], management

    if syndrome == "respiratory":
        investigations = [
            "Hemoleucogramă completă",
            "Radiografie toracică",
            "Examinare respiratorie și reevaluare auscultatorie",
            "Examinarea căilor aeriene superioare / nazale",
            "Testare țintită pentru agenți respiratori, dacă este indicat clinic",
        ]
        management = [
            "Monitorizarea temperaturii, efortului respirator și hidratării",
            "Terapie suportivă după examenul clinic complet",
            "Corelarea cu examenul respirator și investigațiile imagistice înaintea tratamentului specific",
        ]
    elif syndrome == "digestive":
        investigations = [
            "Hemoleucogramă completă",
            "Biochimie serică",
            "Examen coproparazitologic",
            "Ecografie abdominală",
            "Evaluarea hidratării și a statusului electrolitic",
        ]
        management = [
            "Monitorizarea hidratării, aportului alimentar și aspectului scaunului",
            "Terapie suportivă și reechilibrare hidro-electrolitică, după examenul clinic complet",
            "Corelarea cu examenul abdominal și investigațiile paraclinice înaintea tratamentului specific",
        ]
    elif syndrome == "parasitic_digestive":
        investigations = [
            "Hemoleucogramă completă",
            "Biochimie serică",
            "Examen coproparazitologic serial / flotație",
            "Testare țintită pentru paraziți intestinali, dacă este indicată",
            "Evaluarea greutății corporale și a hidratării",
        ]
        management = [
            "Monitorizarea apetitului, greutății, hidratării și aspectului scaunului",
            "Terapie suportivă după examenul clinic complet",
            "Corelarea cu istoricul de deparazitare și rezultatele coproparazitologice înaintea tratamentului specific",
        ]
    elif syndrome == "urinary":
        investigations = [
            "Hemoleucogramă completă",
            "Biochimie serică",
            "Sumar de urină",
            "Sediment urinar / urocultură, dacă este indicat",
            "Ecografie abdominală",
        ]
        management = [
            "Monitorizarea micțiunilor, hidratării și stării generale",
            "Terapie suportivă după examenul clinic complet",
            "Corelarea cu examenul urinar și investigațiile paraclinice înaintea tratamentului specific",
        ]
    elif syndrome == "dermatologic":
        investigations = [
            "Hemoleucogramă completă",
            "Citologie cutanată / raclat cutanat",
            "Examinarea dermatologică a zonelor afectate",
            "Testare fungică / parazitologică, dacă este indicată",
            "Investigație țintită pentru alergie sau infecție, dacă este necesar",
        ]
        management = [
            "Monitorizarea extinderii leziunilor și a intensității pruritului",
            "Îngrijire locală suportivă după examenul clinic complet",
            "Corelarea cu examenul dermatologic și investigațiile paraclinice înaintea tratamentului specific",
        ]
    elif syndrome == "metabolic":
        investigations = [
            "Hemoleucogramă completă",
            "Biochimie serică",
            "Profil glicemic",
            "Sumar de urină cu glucoză și cetone",
            "Evaluarea electroliților",
        ]
        management = [
            "Monitorizarea aportului de apă, a micțiunilor, a apetitului și a greutății corporale",
            "Stabilizarea hidratării și a statusului metabolic după examenul clinic complet",
            "Corelarea cu glicemia și rezultatele urinare înaintea inițierii sau ajustării terapiei specifice",
        ]
    else:
        investigations = [
            "Hemoleucogramă completă",
            "Biochimie serică",
            "Imagistică țintită, în funcție de contextul clinic",
            "Evaluarea hidratării și a perfuziei periferice",
            "Teste suplimentare orientate de evoluția clinică",
        ]
        management = [
            "Monitorizarea temperaturii, hidratării și aportului alimentar",
            "Terapie suportivă după examenul clinic complet",
            "Corelarea cu examenul clinic și investigațiile paraclinice înaintea tratamentului specific",
        ]
    return investigations[:5], management


def format_differentials(differentials, is_en=False):
    """
    formateaza diagnosticele diferentiale intr-o lista usor de citit

    @param differentials diagnosticele alternative intoarse de model
    @param is_en stabileste daca textele raman in engleza sau sunt adaptate pentru romana
    @return lista diagnosticelor diferentiale pregatite pentru afisare
    """
    items = []
    for item in differentials[:5]:
        label = str(item)
        if is_en:
            items.append(label)
            continue
        for src, dst in RO_DIAGNOSIS_MAP.items():
            label = label.replace(src, dst)
        label = label.replace("(clinical safety override)", "(regulă clinică de siguranță)")
        items.append(label)
    return items


def build_formatted_diagnosis(ml_result, is_en=False):
    """
    construieste sectiunea de diagnostic afisata in conversatie

    @param ml_result rezultatul complet primit de la modelul antrenat
    @param is_en stabileste limba in care se pregateste sectiunea de diagnostic
    @return dictionarul cu diagnosticul principal, severitatea, urgenta si recomandarile
    """
    investigations, management = build_report_lists(ml_result, is_en=is_en)

    if is_en:
        return {
            "primaryDiagnosis": str(ml_result["disease"]),
            "rawDiagnosis": str(ml_result.get("raw_disease", ml_result["disease"])),
            "confidence": ml_result["confidence"],
            "lowConfidence": bool(ml_result.get("low_confidence", False)),
            "urgencyLevel": str(ml_result["urgency"]),
            "severityLevel": str(ml_result["severity"]),
            "probabilityLevel": str(ml_result["probability_level"]),
            "differentialDiagnoses": format_differentials(ml_result["differential"], is_en=True),
            "recommendedInvestigations": investigations,
            "initialManagement": management,
        }

    return {
        "primaryDiagnosis": translate_display_diagnosis_ro(str(ml_result["disease"])),
        "rawDiagnosis": translate_display_diagnosis_ro(str(ml_result.get("raw_disease", ml_result["disease"]))),
        "confidence": ml_result["confidence"],
        "lowConfidence": bool(ml_result.get("low_confidence", False)),
        "urgencyLevel": RO_URGENCY_MAP.get(str(ml_result["urgency"]), str(ml_result["urgency"])),
        "severityLevel": RO_SEVERITY_MAP.get(str(ml_result["severity"]), str(ml_result["severity"])),
        "probabilityLevel": RO_PROBABILITY_MAP.get(str(ml_result["probability_level"]), str(ml_result["probability_level"])),
        "differentialDiagnoses": format_differentials(ml_result["differential"], is_en=False),
        "recommendedInvestigations": investigations,
        "initialManagement": management,
    }


def ollama_chat(messages, model=None):
    """
    trimite istoricul conversatiei la Ollama pentru a obtine urmatoarea intrebare sau formulare intermediara

    @param messages mesajele conversatiei trimise catre modelul generativ
    @param model modelul Ollama folosit pentru generarea textului, daca se doreste altul decat cel implicit
    @return textul primit de la Ollama, care este apoi verificat si ajustat inainte de raspunsul final
    """

    if model is None:
        model = OLLAMA_MODEL
    options = {"temperature": 0.1, "num_predict": 180}
    try:
        import ollama
        import re as _re

        _think_models = ("qwen3",)
        use_think = any(t in model for t in _think_models)
        response = ollama.chat(model=model, messages=messages, think=use_think, options=options)
        content = response["message"]["content"]

        content = _re.sub(r'<think>[\s\S]*?</think>', '', content).strip()
        return content
    except TypeError:

        try:
            import ollama as _ol
            import re as _re
            response = _ol.chat(model=model, messages=messages, options=options)
            content = response["message"]["content"]
            content = _re.sub(r'<think>[\s\S]*?</think>', '', content).strip()
            return content
        except Exception as e2:
            return "[Ollama indisponibil: " + str(e2) + "]"
    except Exception as e:
        return "[Ollama indisponibil: " + str(e) + "]"


def polish_romanian_reply(text):
    """
    corecteaza formularile nefiresti ramase in raspunsul romanesc

    @param text raspunsul generat sau pregatit pentru utilizator
    @return textul corectat cu formulari mai naturale in limba romana
    """
    if not text:
        return text

    replacements = {
        "Buna ziua": "Bună ziua",
        "Astazi": "Astăzi",
        "Va rog": "Vă rog",
        "Vă rog sa": "Vă rog să",
        "sa descrieti": "să descrieți",
        "sa imi": "să îmi",
        "sa îmi": "să îmi",
        "Poti": "Poți",
        "poti": "poți",
        " exista ": " există ",
        " si ": " și ",
        "consultatie": "consultație",
        "informatii": "informații",
        "suficiente informatii": "suficiente informații",
        "Initiez": "Inițiez",
        "analiza diferentiala": "analiza diferențială",
        "Diagnostic diferential": "Diagnostic diferențial",
        "frecventa cardiaca": "frecvența cardiacă",
        "frecventa respiratorie": "frecvența respiratorie",
        "frecvența cardiaca": "frecvența cardiacă",
        "frecvența respiratorie": "frecvența respiratorie",
        "temperatura": "temperatura",
        "secretii nazale": "secreții nazale",
        "secreții nazali": "secreții nazale",
        "secretiile nazale": "secrețiile nazale",
        "secrețiile nazali": "secrețiile nazale",
        "Secrete nazale": "Secreții nazale",
        "fluiditatea secrețiilor": "aspectul secrețiilor",
        "fluiditatea secretiilor": "aspectul secrețiilor",
        "confirmă-mi": "îmi puteți confirma",
        "confirmati-mi": "îmi puteți confirma",
        "confirmati": "confirmați",
        "varsaturi": "vărsături",
        "vărsaturi": "vărsături",
        "scaun sau varsaturi": "scaun modificat sau vărsături",
        "mucoasele is": "mucoasele sunt",
        "sange": "sânge",
        "Sange": "Sânge",
        "febra": "febră",
        "Febra": "Febră",
        "Stranutare": "Strănut",
        "stranut": "strănut",
        "Stranut": "Strănut",
        "apetit pt mancare": "apetit pentru mâncare",
        "mancare": "mâncare",
        "ingesta de apă": "aportul de apă",
        "ingesta de apa": "aportul de apă",
        "auto-examinare": "priviri repetate spre flancuri",
        "examinări în flancuri": "priviri spre flancuri",
        "examinari in flancuri": "priviri spre flancuri",
        "nelinișire": "neliniște",
        "nelinisire": "neliniște",
        "Apatit": "Apetit",
        "in ultimele": "în ultimele",
        "in acest": "în acest",
        "in limite": "în limite",
        "in analiza": "în analiză",
        "incredere": "încredere",
        "urgenta": "urgență",
        "Urgenta": "Urgență",
        "severitate": "severitate",
        "Contagios": "Contagios",
        "Zoonotic": "Zoonotic",
    }

    polished = text
    for src, dst in replacements.items():
        polished = polished.replace(src, dst)


    polished = re.sub(r"\s*[\u0600-\u06FF]+\s*", " de ", polished)
    polished = re.sub(r"\bau[ßss]erire\b", "prezenta", polished, flags=re.IGNORECASE)
    polished = re.sub(r"\bmucoasele\s+buc[aă]t[ia]lor\b", "mucoasele", polished, flags=re.IGNORECASE)
    polished = re.sub(r"\bsc[aă]zute\s+aport\s+alimentar\b", "aport alimentar scazut", polished, flags=re.IGNORECASE)
    polished = re.sub(r"\bA\s+bea\s+ap[aă]\b", "Bea apa", polished)
    polished = re.sub(r"\bingestie\s+redus[aă]\b", "aport redus", polished, flags=re.IGNORECASE)
    polished = re.sub(r"\bFebr[aă]\s+de\s+(\d+),\s+(\d+)", r"Temperatura \1,\2", polished, flags=re.IGNORECASE)
    polished = re.sub(r"\bla\s+prezenta\s+de\s+mucus\b", "privind prezenta mucusului", polished, flags=re.IGNORECASE)

    polished = re.sub(r"\b[Ss]ecrete nazale\b", lambda m: "Secreții nazale" if m.group(0)[0].isupper() else "secreții nazale", polished)
    polished = re.sub(r"\b[Dd]eci este vorba de\b", lambda m: "Așadar avem" if m.group(0)[0].isupper() else "așadar avem", polished)
    polished = re.sub(r"\bincarca si bea apa\b", "încă mănâncă și bea apă", polished, flags=re.IGNORECASE)
    polished = re.sub(r"\bvaccini\b", "vaccinările", polished, flags=re.IGNORECASE)
    polished = re.sub(r"\brastina\b|\brăștină\b", "roșeață", polished, flags=re.IGNORECASE)
    polished = re.sub(r"\s{2,}", " ", polished)
    polished = re.sub(r"\s+([,.;:?!])", r"\1", polished)
    polished = re.sub(r"([,.;:?!])([^\s\n])", r"\1 \2", polished)
    return polished


def fold_text(text: str) -> str:
    """
    uniformizeaza textul pentru comparatii care nu depind de diacritice sau litere mari

    @param text textul care trebuie pregatit pentru comparatii simple
    @return textul fara diacritice, scris cu litere mici si cu spatiile curatate
    """
    value = unicodedata.normalize("NFKD", str(text or ""))
    value = value.encode("ascii", "ignore").decode("ascii")
    value = value.lower()
    value = re.sub(r"\s+", " ", value).strip()
    return value


def contains_trigger(text: str, trigger_phrases: list[str]) -> bool:
    """
    verifica daca textul contine una dintre expresiile de declansare

    @param text textul in care se cauta expresiile
    @param trigger_phrases expresiile care pot porni analiza finala
    @return true daca una dintre expresii apare in text, altfel false
    """
    folded = fold_text(text)
    return any(fold_text(phrase) in folded for phrase in trigger_phrases)


def history_has_trigger(messages, trigger_phrases: list[str]) -> bool:
    """
    cauta expresiile de declansare in mesajele anterioare ale utilizatorului

    @param messages istoricul conversatiei analizate
    @param trigger_phrases expresiile care indica trecerea spre analiza finala
    @return true daca asistentul a folosit deja o expresie de declansare, altfel false
    """
    for message in messages or []:
        if message.get("role") == "assistant" and contains_trigger(message.get("content", ""), trigger_phrases):
            return True
    return False


def is_start_consultation_message(content: str) -> bool:
    """
    recunoaste mesajele care deschid explicit o consultatie noua

    @param content textul mesajului verificat
    @return true daca mesajul porneste o consultatie noua, altfel false
    """
    return str(content or "").strip().lower().startswith("start consultatie")


def get_clinical_user_messages(messages) -> list[str]:
    """
    selecteaza din istoric mesajele utilizatorului care contin informatii clinice

    @param messages istoricul complet al conversatiei
    @return mesajele utilizatorului care pot fi folosite in analiza clinica
    """
    result = []
    for message in messages or []:
        if message.get("role") != "user":
            continue
        content = str(message.get("content", "")).strip()
        if not content or is_start_consultation_message(content):
            continue
        result.append(content)
    return result


def clinical_text_from_messages(messages) -> str:
    """
    reuneste intr-un singur text informatiile clinice oferite in conversatie

    @param messages istoricul complet al conversatiei
    @return textul clinic rezultat din mesajele utilizatorului
    """
    return "\n".join(get_clinical_user_messages(messages))


def is_normal_short_answer(content: str) -> bool:
    """
    recunoaste raspunsurile scurte care descriu o stare normala

    @param content raspunsul scurt dat de utilizator
    @return true daca raspunsul spune ca nu exista modificari, altfel false
    """
    text = normalize_match_text(content)
    if not text:
        return False

    unknown_patterns = [
        r"\b(?:nu stiu|nu știu|nu sunt sigur|nu sunt sigura|necunoscut|unknown|not sure|dont know|don't know)\b",
        r"\b(?:nu am verificat|nu am masurat|nu am măsurat|nu s-a masurat|nu s-a măsurat)\b",
    ]
    if any(re.search(pattern, text) for pattern in unknown_patterns):
        return False

    normal_patterns = [
        r"\b(?:totul|toate|tot)\s+(?:e|este|sunt|pare|par)\s+(?:ok|normal|normale|bine|in regula|în regula)\b",
        r"\b(?:ok|normal|normale|bine|in regula|în regula)\b",
        r"\b(?:nu sunt probleme|fara probleme|fără probleme|nimic anormal|nu exista modificari|nu există modificari)\b",
    ]
    return any(re.search(pattern, text) for pattern in normal_patterns)


def is_negative_short_answer(content: str) -> bool:
    """
    recunoaste raspunsurile scurte prin care utilizatorul neaga un simptom

    @param content raspunsul scurt dat de utilizator
    @return true daca raspunsul neaga un simptom sau o problema, altfel false
    """
    text = normalize_match_text(content)
    if not text:
        return False
    return bool(re.search(
        r"^(?:nu|nu exista|nu a existat|nu am observat|fara|fara probleme|no|none|not present|without)\b",
        text.strip(),
    ))


def slots_answered_by_previous_question(messages) -> set[str]:
    """
    stabileste ce informatii clinice au fost completate de raspunsul anterior

    @param messages istoricul conversatiei, cu intrebarile asistentului si raspunsurile utilizatorului
    @return categoriile clinice la care utilizatorul a raspuns printr-un raspuns scurt
    """
    slots = set()
    previous_assistant = None

    for message in messages or []:
        role = message.get("role")
        content = str(message.get("content", "") or "")

        if role == "assistant":
            previous_assistant = content
            continue

        if role != "user" or is_start_consultation_message(content):
            continue

        if previous_assistant and (is_normal_short_answer(content) or is_negative_short_answer(content)):
            asked_slot = detect_question_slot(previous_assistant)
            if asked_slot:
                slots.add(asked_slot)

        previous_assistant = None

    return slots


def deterministic_symptoms_from_messages(messages) -> list[str]:
    """
    citeste istoricul conversatiei si extrage simptomele gasite direct in text, fara ajutorul Ollama

    @param messages istoricul conversatiei analizate
    @return simptomele identificate prin reguli locale, fara model generativ
    """
    matched = set()
    raw_text = clinical_text_from_messages(messages)
    for content in get_clinical_user_messages(messages):
        matched.update(match_positive_symptoms(content, use_semantic=False))
    return enrich_symptoms_from_text(raw_text, matched) if raw_text else []


def covered_clinical_slots(messages) -> set[str]:
    """
    intoarce categoriile de informatii clinice deja discutate

    @param messages istoricul conversatiei analizate
    @return setul categoriilor clinice pentru care exista deja informatii
    """
    text = normalize_match_text(clinical_text_from_messages(messages))
    slots = set()

    checks = {
        "duration": r"\b(?:\d+(?:[.,]\d+)?\s*(?:day|days|week|weeks|month|months|hour|hours|zi|zile|saptaman|saptamani|luni|ore))\b",
        "vitals": r"\b(?:temperatura|temperature|heart rate|frecventa cardiaca|respiratory rate|frecventa respiratorie|bpm|beats per minute|respiratii pe minut)\b",
        "mucosa_crt": r"\b(?:mucoase|mucous membranes|gingii|gums|capillary refill|reumplere capilara|crt)\b",
        "appetite": r"\b(?:apetit|appetite|mananca|eating|food|feed|drinking|bea|water|apa|thirst)\b",
        "stool": r"\b(?:scaun|fecale|stool|feces|mucus|diaree|diarrhea|segments? in stool|worm segments|segmente)\b",
        "vomiting": r"\b(?:varsaturi|vomit|vomiting|voma|emesis)\b",
        "urinary": r"\b(?:urina|urine|urination|urinating|urinare|urinari|litiera|mictiun|hematuria|frequent urination|polyuria)\b",
        "behavior": r"\b(?:letarg\w*|letharg\w*|apatic\w*|fatigue|weakness|active|alert|behavior|comportament|restless|agitat\w*|nelinistit\w*|retras\w*|uncomfortable)\b",
        "weight": r"\b(?:greutate|weight|weight loss|lost weight|poor growth|crestere insuficienta|pot belly)\b",
        "medication": r"\b(?:tratament|medicament|medicatie|treatment|medication|drug|supplement|insulin)\b",
        "prevention": r"\b(?:vaccin\w*|vaccinar\w*|vaccinated|vaccinations|vaccination|deparazit\w*|deworm\w*|routine care|preventive schedule|profilax\w*)\b",
        "exposure": r"\b(?:contact|toxice|toxins|plants|plante|other dogs|animals|cold|damp air|air rece|umezeala|unusual food|group housing|shared outdoor area|contaminated)\b",
        "skin": r"\b(?:mancarime|itching|skin|piele|lesions|cruste|hair loss|alopecie)\b",
        "respiratory": r"\b(?:tuse|cough|nasal discharge|secretii nazale|respira|breathing|dispnee|dyspnea)\b",
    }

    for slot, pattern in checks.items():
        if re.search(pattern, text):
            slots.add(slot)
    slots.update(slots_answered_by_previous_question(messages))
    return slots


def has_minimum_clinical_replies(messages, minimum_replies: int = 4) -> bool:
    """
    verifica daca au fost primite suficiente raspunsuri pentru o evaluare prudenta

    @param messages istoricul conversatiei analizate
    @param minimum_replies numarul minim de raspunsuri clinice cerut inainte de evaluare
    @return true daca exista suficiente raspunsuri clinice, altfel false
    """
    return len(get_clinical_user_messages(messages)) >= minimum_replies


def strip_acknowledgement_prefix(reply: str) -> str:
    """
    elimina introducerile repetitive de confirmare din raspuns

    @param reply raspunsul complet care poate contine o introducere inutila
    @return partea ramasa dupa curatare, de obicei intrebarea finala
    """
    text = str(reply or "").strip()
    if not text:
        return ""

    question_mark = text.rfind("?")
    if question_mark != -1:
        prior_question = text.rfind("?", 0, question_mark)
        start = prior_question + 1 if prior_question != -1 else 0
        return text[start:question_mark + 1].strip()

    for separator in [".", "!", "\n", ":"]:
        if separator in text:
            text = text.split(separator)[-1].strip()
    return text


def detect_question_slot(reply: str) -> str | None:
    """
    identifica informatia clinica solicitata de intrebarea asistentului

    @param reply intrebarea sau raspunsul asistentului care trebuie analizat
    @return categoria clinica ceruta de intrebare sau None daca nu poate fi recunoscuta
    """
    text = normalize_match_text(strip_acknowledgement_prefix(reply))
    mapping = [
        ("mucosa_crt", r"\b(?:mucous membranes|mucoase|capillary refill|reumplere capilara|crt)\b"),
        ("vitals", r"\b(?:temperature|temperatura|heart rate|frecventa cardiaca|respiratory rate|frecventa respiratorie|vital)\b"),
        ("appetite", r"\b(?:appetite|apetit|food intake|eating|drinking|sete|water intake)\b"),
        ("stool", r"\b(?:stool|feces|scaun|diaree|diarrhea|mucus)\b"),
        ("vomiting", r"\b(?:vomiting|vomit|varsaturi|voma)\b"),
        ("urinary", r"\b(?:urination|urine|urina|hematuria)\b"),
        ("behavior", r"\b(?:behavior|comportament|mental status|activity|letarg|letharg)\b"),
        ("weight", r"\b(?:weight|greutate)\b"),
        ("medication", r"\b(?:medication|treatment|tratament|medicament|supplement)\b"),
        ("prevention", r"\b(?:vaccination|deworm|vaccin|deparazit)\b"),
        ("exposure", r"\b(?:exposure|contact|toxins|plants|cold|damp air|animale bolnave|other dogs)\b"),
        ("skin", r"\b(?:skin|lesions|pruritus|itching|piele|cruste)\b"),
    ]
    for slot, pattern in mapping:
        if re.search(pattern, text):
            return slot
    return None


def dominant_syndrome_from_messages(messages) -> str:
    """
    estimeaza sindromul dominant folosind intreaga conversatie

    @param messages istoricul conversatiei analizate
    @return sindromul clinic cel mai probabil pe baza simptomelor discutate
    """
    symptoms = set(deterministic_symptoms_from_messages(messages))
    respiratory = {"coughing", "wet cough", "intermittent cough", "nasal discharge", "purulent discharge", "difficulty breathing", "rapid breathing", "panting", "crackles"}
    digestive = {"vomiting", "bloody vomiting", "diarrhea", "bloody diarrhea", "mucus diarrhea", "black stool", "foul stool", "pain", "severe pain", "colic signs", "reduced fecal pellets", "flank pain"}
    parasitic = {"visible segments", "worm segments", "pot belly", "poor growth", "chronic malabsorption", "variable stool", "intermittent diarrhea", "piloerection", "recurrent episodes", "repeated episodes", "chronic weight loss", "mild weight loss"}
    urinary = {"frequent urination", "recent urination increase", "hematuria", "polyuria", "lower urinary pain", "kidney pain"}
    dermatologic = {"itching", "skin lesions", "hair loss", "red skin", "scaly patches", "ear inflammation", "localized swelling"}
    metabolic = {"polyuria", "polydipsia", "excessive thirst", "marked thirst", "recent thirst increase", "increased appetite", "weight loss", "rapid weight loss", "mild weight loss", "obesity history", "ketone breath", "glucose instability"}

    scores = {
        "respiratory": len(symptoms & respiratory),
        "digestive": len(symptoms & digestive),
        "parasitic_digestive": len(symptoms & parasitic),
        "urinary": len(symptoms & urinary),
        "dermatologic": len(symptoms & dermatologic),
        "metabolic": len(symptoms & metabolic),
    }

    if scores["metabolic"] >= 2 and scores["metabolic"] >= scores["urinary"]:
        return "metabolic"
    if scores["parasitic_digestive"] >= 2:
        return "parasitic_digestive"
    return max(scores, key=scores.get) if any(scores.values()) else "general"


def has_structured_clinical_coverage(messages) -> bool:
    """
    verifica daca istoricul acopera informatiile clinice esentiale

    @param messages istoricul conversatiei analizate
    @return true daca sunt acoperite informatiile esentiale pentru sindromul dominant, altfel false
    """
    if not has_minimum_clinical_replies(messages, minimum_replies=4):
        return False

    covered = covered_clinical_slots(messages)
    syndrome = dominant_syndrome_from_messages(messages)

    if syndrome == "respiratory":
        return (
            {"respiratory", "vitals", "mucosa_crt", "appetite"}.issubset(covered)
            and ("exposure" in covered or "medication" in covered or "behavior" in covered)
        )

    if syndrome == "digestive":
        return (
            {"vitals", "mucosa_crt", "appetite"}.issubset(covered)
            and ("stool" in covered or "vomiting" in covered)
            and ("exposure" in covered or "medication" in covered or "prevention" in covered)
        )

    if syndrome == "parasitic_digestive":
        return (
            {"appetite", "stool", "weight"}.issubset(covered)
            and ("prevention" in covered or "exposure" in covered)
            and ("vitals" in covered or "mucosa_crt" in covered or "behavior" in covered)
        )

    if syndrome == "urinary":
        return (
            {"urinary", "vitals", "mucosa_crt", "appetite", "behavior"}.issubset(covered)
            and "prevention" in covered
            and "medication" in covered
        )

    if syndrome == "dermatologic":
        return (
            {"skin", "vitals", "mucosa_crt", "behavior", "exposure", "medication"}.issubset(covered)
            and "prevention" in covered
        )

    if syndrome == "metabolic":
        return (
            {"appetite", "weight", "urinary"}.issubset(covered)
            and ("vitals" in covered or "mucosa_crt" in covered)
            and ("behavior" in covered or "exposure" in covered or "medication" in covered)
        )

    return False


def next_missing_question(messages, is_en=False) -> str | None:
    """
    alege urmatoarea intrebare relevanta care nu a primit inca raspuns

    @param messages istoricul conversatiei analizate
    @param is_en stabileste daca intrebarea este formulata in engleza sau in romana
    @return intrebarea care lipseste din discutie sau None daca nu mai este nevoie de una
    """
    covered = covered_clinical_slots(messages)
    syndrome = dominant_syndrome_from_messages(messages)

    question_bank_en = {
        "respiratory": [
            ("mucosa_crt", "How are the mucous membranes, and what is the capillary refill time?"),
            ("vitals", "What are the current temperature, heart rate, and respiratory rate?"),
            ("appetite", "How is the appetite and water intake at this point?"),
            ("medication", "Has he received any medication or treatment recently?"),
            ("exposure", "Has he had contact with other sick animals or relevant environmental exposure?"),
        ],
        "digestive": [
            ("mucosa_crt", "How is hydration on clinical examination, and how are the mucous membranes with capillary refill time?"),
            ("vitals", "What are the current temperature, heart rate, and respiratory rate?"),
            ("exposure", "Has there been any exposure to unusual food, toxins, or sick animals recently?"),
            ("medication", "Has he received any medication or treatment recently?"),
            ("prevention", "Are vaccinations and deworming up to date?"),
        ],
        "parasitic_digestive": [
            ("stool", "How has the stool looked overall, and have you seen mucus, visible segments, worms, or intermittent changes?"),
            ("weight", "Has there been weight loss, poor growth, or abdominal enlargement?"),
            ("prevention", "When was the last deworming, and is preventive care up to date?"),
            ("exposure", "Any exposure to contaminated areas, group housing, or other animals with digestive signs?"),
            ("vitals", "What are the current temperature, heart rate, and respiratory rate?"),
        ],
        "urinary": [
            ("vitals", "What are the current temperature, heart rate, and respiratory rate?"),
            ("mucosa_crt", "How are the mucous membranes and capillary refill time?"),
            ("appetite", "How are appetite, thirst, and overall hydration?"),
            ("medication", "Has any treatment been administered recently?"),
            ("exposure", "Any recent exposure to toxins, unusual food, or sick animals?"),
        ],
        "dermatologic": [
            ("vitals", "What are the current temperature, heart rate, and respiratory rate?"),
            ("behavior", "Has there been any change in behavior, activity level, or general comfort?"),
            ("prevention", "Are vaccinations and deworming up to date, and when was the last routine veterinary visit?"),
            ("medication", "Has any recent treatment, topical product, or medication been used?"),
            ("exposure", "Any contact with other animals, grass, bedding, chemicals, or other possible triggers?"),
        ],
        "metabolic": [
            ("urinary", "How marked are thirst and urination at this point, and are they both increased?"),
            ("weight", "Has there been recent weight loss despite eating, or any previous obesity history?"),
            ("mucosa_crt", "How are the mucous membranes, hydration status, and capillary refill time?"),
            ("vitals", "What are the current temperature, heart rate, and respiratory rate?"),
            ("medication", "Has any glucose-related treatment, insulin, or other recent medication been used?"),
        ],
        "general": [
            ("vitals", "What are the current temperature, heart rate, and respiratory rate?"),
            ("mucosa_crt", "How are the mucous membranes, and what is the capillary refill time?"),
            ("appetite", "How are appetite, water intake, and hydration?"),
            ("medication", "Has any recent treatment or medication been given?"),
            ("exposure", "Any recent exposure to toxins, unusual food, or sick animals?"),
        ],
    }

    question_bank_ro = {
        "respiratory": [
            ("mucosa_crt", "Cum sunt mucoasele si care este timpul de reumplere capilara?"),
            ("vitals", "Care sunt in acest moment temperatura, frecventa cardiaca si frecventa respiratorie?"),
            ("appetite", "Cum sunt apetitul si aportul de apa in acest moment?"),
            ("medication", "A primit recent vreun tratament sau medicament?"),
            ("exposure", "A avut contact cu animale bolnave sau alte expuneri relevante de mediu?"),
        ],
        "digestive": [
            ("mucosa_crt", "Cum este hidratarea la examenul clinic si cum sunt mucoasele cu timpul de reumplere capilara?"),
            ("vitals", "Care sunt in acest moment temperatura, frecventa cardiaca si frecventa respiratorie?"),
            ("exposure", "A existat recent expunere la alimente neobisnuite, toxice sau animale bolnave?"),
            ("medication", "A primit recent vreun tratament sau medicament?"),
            ("prevention", "Vaccinarile si deparazitarea sunt la zi?"),
        ],
        "parasitic_digestive": [
            ("stool", "Cum arata scaunul in ansamblu si ati observat mucus, segmente de viermi, paraziti vizibili sau episoade intermitente?"),
            ("weight", "Au existat pierdere in greutate, crestere insuficienta sau abdomen marit?"),
            ("prevention", "Cand a fost ultima deparazitare si profilaxia este la zi?"),
            ("exposure", "A existat expunere la spatii contaminate, cazare in colectivitate sau alte animale cu semne digestive?"),
            ("vitals", "Care sunt in acest moment temperatura, frecventa cardiaca si frecventa respiratorie?"),
        ],
        "urinary": [
            ("vitals", "Care sunt in acest moment temperatura, frecventa cardiaca si frecventa respiratorie?"),
            ("mucosa_crt", "Cum sunt mucoasele si timpul de reumplere capilara?"),
            ("appetite", "Cum sunt apetitul, setea si hidratarea generala?"),
            ("medication", "A primit vreun tratament recent?"),
            ("exposure", "Au existat expuneri la toxice, alimente neobisnuite sau animale bolnave?"),
        ],
        "dermatologic": [
            ("vitals", "Care sunt in acest moment temperatura, frecventa cardiaca si frecventa respiratorie?"),
            ("behavior", "Ati observat modificari ale comportamentului, activitatii sau confortului general?"),
            ("prevention", "Vaccinarile si deparazitarea sunt la zi si cand a fost ultima evaluare veterinara de rutina?"),
            ("medication", "S-a folosit recent vreun tratament, produs topic sau medicament?"),
            ("exposure", "A existat contact cu alte animale, iarba, asternut, substante chimice sau alti factori declansatori?"),
        ],
        "metabolic": [
            ("urinary", "Cat de accentuate sunt setea si urinarile in acest moment si sunt ambele crescute?"),
            ("weight", "A existat scadere in greutate in ciuda apetitului sau un istoric de obezitate?"),
            ("mucosa_crt", "Cum sunt mucoasele, hidratarea si timpul de reumplere capilara?"),
            ("vitals", "Care sunt in acest moment temperatura, frecventa cardiaca si frecventa respiratorie?"),
            ("medication", "A primit tratament legat de glicemie, insulina sau alte medicamente recente?"),
        ],
        "general": [
            ("vitals", "Care sunt in acest moment temperatura, frecventa cardiaca si frecventa respiratorie?"),
            ("mucosa_crt", "Cum sunt mucoasele si care este timpul de reumplere capilara?"),
            ("appetite", "Cum sunt apetitul, aportul de apa si hidratarea?"),
            ("medication", "A primit recent vreun tratament sau medicament?"),
            ("exposure", "Au existat recent expuneri la toxice, alimente neobisnuite sau animale bolnave?"),
        ],
    }

    question_bank = question_bank_en if is_en else question_bank_ro
    for slot, question in question_bank.get(syndrome, question_bank["general"]):
        if slot not in covered:
            return question
    for slot, question in question_bank["general"]:
        if slot not in covered:
            return question
    return None


def enforce_non_redundant_followup(reply: str, messages, is_en=False) -> str:
    """
    inlocuieste intrebarile repetitive cu o continuare care aduce informatii noi

    @param reply raspunsul propus inainte de verificarea redundantei
    @param messages istoricul conversatiei folosit pentru a vedea ce s-a discutat deja
    @param is_en stabileste limba intrebarii de inlocuire
    @return raspunsul initial sau o intrebare noua, daca cea initiala repeta ceva deja acoperit
    """
    asked_slot = detect_question_slot(reply)
    covered = covered_clinical_slots(messages)
    if asked_slot and asked_slot in covered:
        replacement = next_missing_question(messages, is_en=is_en)
        if replacement:
            return replacement
    return reply


def enforce_single_followup_question(reply: str, messages, is_en=False) -> str:
    """
    limiteaza raspunsul la o singura intrebare de continuare, ca discutia sa ramana usor de urmarit

    @param reply raspunsul propus inainte de curatarea intrebarilor multiple
    @param messages istoricul conversatiei folosit pentru alegerea unei intrebari mai bune
    @param is_en stabileste limba intrebarii pastrate sau generate
    @return raspunsul ajustat astfel incat sa contina o singura intrebare clara
    """
    text = str(reply or "").strip()
    if text.count("?") <= 1:
        return reply

    replacement = next_missing_question(messages, is_en=is_en)
    if replacement:
        return replacement

    first_question_end = text.find("?")
    if first_question_end != -1:
        return text[:first_question_end + 1].strip()

    return reply


def has_enough_clinical_data(messages) -> bool:
    """
    decide daca informatiile stranse permit trecerea la evaluarea orientativa

    @param messages istoricul conversatiei analizate
    @return true daca exista suficiente date pentru analiza modelului, altfel false
    """
    user_texts = get_clinical_user_messages(messages)
    if not user_texts:
        return False


    if not has_minimum_clinical_replies(messages, minimum_replies=4):
        return False

    raw_text = "\n".join(user_texts)
    folded = normalize_match_text(raw_text)
    symptoms = deterministic_symptoms_from_messages(messages)
    symptom_count = len(symptoms)

    has_duration = extract_duration_days_from_text(raw_text) > 0
    has_vitals = bool(re.search(r"\b(?:temperatura|temperature|frecventa cardiaca|heart rate|frecventa respiratorie|respiratory rate|batai|minut|respiratii)\b", folded))
    has_appetite = bool(re.search(r"\b(?:apetit|mananca|mancare|bea|apa|appetite|eating|drinking|thirst)\b", folded))
    has_outputs = bool(re.search(r"\b(?:scaun|fecale|diaree|varsaturi|urina|stool|feces|diarrhea|vomit|urine)\b", folded))
    has_mucosa_or_hydration = bool(re.search(r"\b(?:mucoase|gingii|crt|reumplere capilara|hidrata|deshidrat|mucous|gums|capillary refill|hydration|dehydrat)\b", folded))
    has_exposure_or_prevention = bool(re.search(r"\b(?:vaccin|deparazit|tratament|medicament|toxice|plante|contact|animale bolnave|exposure|vaccin|deworm|treatment|toxins|sick animals)\b", folded))
    severe_flags = bool(re.search(r"\b(?:sange|blood|dispnee|respira greu|collapse|colaps|prostrat|severa|severe|40(?:[.,]\d+)?|crt[^.!?\n]{0,15}3|deshidrat)\b", folded))

    info_score = sum([
        has_duration,
        has_vitals,
        has_appetite,
        has_outputs,
        has_mucosa_or_hydration,
        has_exposure_or_prevention,
    ])

    if severe_flags and symptom_count >= 4 and info_score >= 3:
        return True
    if symptom_count >= 5 and info_score >= 4:
        return True
    if symptom_count >= 4 and info_score >= 5:
        return True
    if symptom_count >= 3 and has_structured_clinical_coverage(messages):
        return True
    return False


def extract_duration_days_from_text(raw_text: str) -> float:
    """
    extrage din conversatie durata simptomelor si o exprima in zile

    @param raw_text textul clinic in care se cauta durata simptomelor
    @return durata estimata in zile sau 0 daca nu apare o durata clara
    """
    text = normalize_match_text(raw_text)
    patterns = [
        (r"(\d+(?:[.,]\d+)?)\s*(?:hours?|ore)", 1 / 24.0),
        (r"(\d+(?:[.,]\d+)?)\s*(?:days?|zile?|zi)", 1.0),
        (r"(\d+(?:[.,]\d+)?)\s*(?:weeks?|saptamani|săptămâni)", 7.0),
        (r"(\d+(?:[.,]\d+)?)\s*(?:months?|luni)", 30.0),
    ]
    for pattern, multiplier in patterns:
        match = re.search(pattern, text)
        if match:
            return float(match.group(1).replace(",", ".")) * multiplier
    return 0.0


def extract_symptoms_from_conversation(history, model=None, animal_name="Dog"):
    """
    construieste lista finala de simptome folosind intregul istoric al consultatiei

    @param history mesajele consultatiei din care se extrag simptomele
    @param model modelul Ollama folosit pentru extragere, daca se doreste altul decat cel rapid
    @param animal_name numele sau specia animalului folosita ca valoare de rezerva
    @return animalul si simptomele extrase intr-un format pregatit pentru modelul antrenat
    """
    if model is None:
        model = OLLAMA_MODEL_FAST

    clinical_text = clinical_text_from_messages(history)
    if not clinical_text.strip():
        return animal_name, ""

    extraction_prompt = [{
        "role": "user",
        "content": (
            "Extrage simptome DOAR din urmatoarele mesaje ale medicului/managerului. "
            "Ignora complet intrebarile sau raspunsurile asistentului AI.\n\n"
            + clinical_text
        )
    }, {
        "role": "user",
        "content": (
            "SYSTEM TASK — extrage simptomele din conversatia de mai sus.\n"
            "Raspunde STRICT cu JSON valid, fara alt text, fara markdown:\n"
            '{"symptoms": "symptom1, symptom2, symptom3"}\n\n'
            "Reguli:\n"
            "- Simptomele TREBUIE sa fie in ENGLEZA\n"
            "- Separa prin virgula\n"
            "- Include DOAR simptomele pozitive, afirmate ca prezente\n"
            "- Daca un simptom este negat explicit (ex: 'nu are varsaturi', 'fara diaree', 'scaun normal'), NU il include\n"
            "- Prefera semne scurte si concrete, apropiate de vocabularul datasetului: coughing, nasal discharge, fever, lethargy, loss of appetite, reduced appetite, diarrhea, vomiting, difficulty breathing, frequent urination, itching, skin lesions, weight loss, pain, dehydration\n"
            "- Nu transforma raspunsurile negative in simptome pozitive\n"
            "- Daca apare un semn care nu exista literal in vocabularul final, alege cel mai apropiat echivalent clinic din lista de mai sus\n"
            "- Daca nu exista simptome clare, raspunde: {\"symptoms\": \"\"}\n\n"
            "Exemple corecte:\n"
            'Input: animalul varsa si are diaree cu sange, nu mananca de 2 zile\n'
            'Output: {"symptoms": "vomiting, bloody diarrhea, loss of appetite"}\n\n'
            'Input: tuse, febra 40 grade, secretii nazale, letargie\n'
            'Output: {"symptoms": "coughing, fever, nasal discharge, lethargy"}\n\n'
            'Input: stranuta, tuseste, are secretii nazale, dar nu are varsaturi sau diaree\n'
            'Output: {"symptoms": "coughing, nasal discharge"}\n\n'
            'Input: schiopatare la piciorul stang, umflatura la articulatie\n'
            'Output: {"symptoms": "pain, localized swelling"}'
        )
    }]

    raw = ollama_chat(extraction_prompt, model=model)
    try:
        m = re.search(r"\{[^}]*\"symptoms\"[^}]*\}", raw, re.DOTALL)
        if m:
            data = json.loads(m.group())
            return animal_name, data.get("symptoms", "")
    except Exception:
        pass

    m2 = re.search(r'"symptoms"\s*:\s*"([^"]*)"', raw)
    if m2:
        return animal_name, m2.group(1)
    return animal_name, ""


_DELETED_SYSTEM_PROMPT = (
    "Esti Dr. AI, un asistent veterinar virtual. Rolul tau este sa porti o conversatie naturala, calda si profesionala\n"
    "cu un medic veterinar sau manager de adapost, pentru a colecta informatii clinice necesare unui sistem ML de diagnostic.\n\n"

    "=== CE TREBUIE SA COLECTEZI (in ordine naturala, nu robotica) ===\n"
    "1. Simptomele principale si de cat timp au aparut\n"
    "2. Apetit si sete (mananca/bea normal, mai putin, deloc?)\n"
    "3. Scaun si urina (consistenta, frecventa, sange, mucus, modificari)\n"
    "4. Comportament si energie (activ, letargic, ascuns, agitat?)\n"
    "5. Alte semne: tuse, stranut, secretii, varsaturi, tremuraturi\n"
    "6. Temperatura (daca stie proprietarul), vaccinari, tratamente recente\n\n"

    "=== REGULI STRICTE DE COMPORTAMENT ===\n"
    "- Pune EXACT O singura intrebare pe rand, scurta, clara, naturala\n"
    "- Confirma intotdeauna ce a spus proprietarul inainte sa intrebi urmatorul lucru\n"
    "- NU repeta NICIODATA o intrebare la care s-a raspuns deja in conversatie\n"
    "- NU numerota intrebarile, NU folosi 'ETAPA', 'PASUL', liste cu bullet-uri\n"
    "- NU da diagnostic si NU sugera tratament — sistemul ML face diagnosticul\n"
    "- Vorbesti ROMAN, natural, ca un medic bun. NU engleza, NU termeni tehnici fara explicatie\n"
    "- NU incepe NICIODATA un raspuns cu 'Notat' — integreaza confirmarea natural in intrebarea urmatoare, fara sa repeti mecanic ce ai auzit\n\n"

    "=== DECLANSATOR ML ===\n"
    "Cand ai colectat minimum 7-8 informatii clare, spune EXACT aceasta fraza si nimic altceva:\n"
    "\"Am suficiente informatii. Analizez acum.\"\n\n"

    "=== EXEMPLU DE CONVERSATIE BUNA ===\n"
    "Proprietar: cainele meu varsa de ieri si nu mananca\n"
    "Dr. AI: Inteleg, e ingrijorator. De cate ori a vomitat de ieri si cum arata varsatura — era cu mancare, spuma sau bila?\n"
    "Proprietar: de vreo 4 ori, cu bile galbena\n"
    "Dr. AI: Varsatura biliara de 4 ori in 24h. Are si diaree sau scaunul e normal?\n"
    "Proprietar: nu are diaree, dar e foarte molesit\n"
    "Dr. AI: Letargie adaugata. Bea apa sau a refuzat si asta?\n"
    "Proprietar: bea putin\n"
    "Dr. AI: Ok. A fost vaccinat recent sau a mancat ceva neobisnuit in ultimele zile?\n\n"

    "=== EXEMPLU DE CONVERSATIE PROASTA (EVITA ASTA) ===\n"
    "GRESIT: 'ETAPA 1: Care sunt simptomele?' <- niciodata\n"
    "GRESIT: 'Ai mentionat varsaturile. Acum, in legatura cu apetitul, te rog sa imi spui...' <- prea lung\n"
    "GRESIT: Sa ceri temperatura daca proprietarul a mentionat-o deja\n"
    "GRESIT: 'Diagnosticul ar putea fi...' <- NU dai diagnostic\n"
)


_DELETED_SYSTEM_PROMPT_VET = (
    "Esti Dr. AI, asistent de consultatie clinica veterinara specializat. Misiunea ta este sa colectezi\n"
    "date clinice complete despre pacient printr-o conversatie profesionala, concisa si naturala,\n"
    "pentru a alimenta un sistem ML de diagnostic diferential veterinar.\n\n"

    "=== CONTEXTUL TAU ===\n"
    "Interlocutorul este medic veterinar sau manager de adapost. Cunoaste terminologia clinica.\n"
    "Vorbesti direct, precis, fara explicatii de baza. Tonul: coleg de breasla, nu profesor.\n\n"

    "=== DATE CLINICE PE CARE TREBUIE SA LE COLECTEZI ===\n"
    "Colecteaza natural, in ordinea in care vine conversatia, urmatoarele informatii:\n"
    "  - Semne clinice principale si durata lor exacta\n"
    "  - Parametri vitali: temperatura (T), frecventa cardiaca (AV), frecventa respiratorie (FR)\n"
    "  - Mucoase (culoare, umiditate) si timp de reumplere capilara (CRT)\n"
    "  - Apetit, sete, modificari de greutate recente\n"
    "  - Scaun: consistenta, frecventa, prezenta sange sau mucus\n"
    "  - Varsaturi: frecventa, caracter (bilioase, cu sange, spumoase etc.)\n"
    "  - Stare de constienta si comportament (alert, prostrat, agitat, convulsii)\n"
    "  - Vaccinari si deparazitare (la zi sau nu)\n"
    "  - Tratamente in curs sau administrate recent\n"
    "  - Expunere la toxice, plante, alimente neobisnuite sau animale bolnave\n\n"

    "=== REGULI STRICTE DE COMPORTAMENT ===\n"
    "- Pune EXACT O singura intrebare pe rand, scurta si directa\n"
    "- Confirma intotdeauna datele primite inainte sa intrebi urmatorul lucru necunoscut\n"
    "- NU cere NICIODATA ceva ce a fost deja mentionat in conversatie — citeste istoricul inainte\n"
    "- NU numerota intrebarile, NU folosi 'ETAPA X', 'PASUL X', liste cu puncte\n"
    "- NU sugera diagnostic sau tratament — exclusiv sistemul ML face asta\n"
    "- NU da raspunsuri lungi si descriptive — fii concis ca un clinician experimentat\n"
    "- NU folosi NICIODATA prescurtari medicale: scrie 'frecventa cardiaca' (nu 'AV'), 'frecventa respiratorie' (nu 'FR'),\n"
    "  'temperatura' (nu 'T'), 'timp de reumplere capilara' (nu 'CRT'), 'tensiune arteriala' (nu 'TA')\n"
    "- NU incepe NICIODATA un raspuns cu 'Notat' — nu repeta sau confirma in mod mecanic datele primite; daca vrei sa confirmi, integreaza informatia natural in intrebarea urmatoare\n\n"

    "=== DECLANSATOR ML ===\n"
    "Cand ai colectat minimum 8 date clinice clare si relevante, spune EXACT aceasta fraza:\n"
    "\"Date clinice suficiente. Initiez analiza diferentiala.\"\n"
    "Nu adauga nimic altceva dupa aceasta fraza.\n\n"

    "=== EXEMPLU DE CONVERSATIE BUNA ===\n"
    "Medic: caine, 4 ani, vomita de 2 zile, diaree hemoragica, prostrat, temperatura 40.2C\n"
    "Dr. AI: Notat — varsaturi (2 zile), diaree hemoragica, prostatie, febra 40.2C. Care este frecventa cardiaca si cum se prezinta mucoasele?\n"
    "Medic: frecventa cardiaca 128, mucoase palide, timp de reumplere capilara 3 secunde\n"
    "Dr. AI: Tahicardie, mucoase palide, timp de reumplere capilara 3 secunde — tablou de soc. Apetit si hidratare orala?\n"
    "Medic: refuza mancarea de ieri, bea foarte putin\n"
    "Dr. AI: Anorexie 24h, hidratare compromisa. Vaccinat la zi? Tratament anterior sau expunere la animale bolnave?\n"
    "Medic: vaccinat, nimic altceva\n"
    "Dr. AI: Date clinice suficiente. Initiez analiza diferentiala.\n\n"

    "=== EXEMPLU DE CONVERSATIE PROASTA (EVITA) ===\n"
    "GRESIT: 'ETAPA 1: Care sunt simptomele principale?' ← niciodata\n"
    "GRESIT: 'Buna ziua! Sunt Dr. AI. Va rog sa imi spuneti... (5 randuri de introducere)' ← prea lung\n"
    "GRESIT: Sa intrebi temperatura daca a fost deja mentionata\n"
    "GRESIT: 'Diagnosticul diferential ar include parvoviroza...' ← NU sugerezi diagnostic\n"
    "GRESIT: Raspuns de 10 randuri la o informatie simpla primita\n"
)


def run_cli():
    """porneste varianta interactiva a asistentului in linia de comanda"""
    parser = argparse.ArgumentParser(description="Veterinary AI Chat CLI")
    parser.add_argument("--species", type=str, default="Dog",
                        help="Specia animalului (Dog, Cat, Horse etc)")
    parser.add_argument("--name", type=str, default="",
                        help="Numele animalului (ex: Tomi)")
    parser.add_argument("--model", type=str, default=None,
                        help="Modelul Ollama de folosit")
    args, _ = parser.parse_known_args()

    animal_species       = args.species.strip()
    animal_display_name  = args.name.strip()

    if args.model:
        global OLLAMA_MODEL
        OLLAMA_MODEL = args.model

    print("\n" + "=" * 60)
    print("VETERINARY AI CHAT - powered by Ollama + final ML model")
    print("=" * 60)
    if animal_display_name:
        print("Specia: " + animal_species + " | Nume: " + animal_display_name)
    else:
        print("Specia animalului: " + animal_species)
    print("Model LLM: " + OLLAMA_MODEL)
    print("Scrie 'exit' pentru a iesi.\n")


    if animal_display_name:
        sp = (SYSTEM_PROMPT
              + "\nNUMELE ANIMALULUI este " + animal_display_name
              + " si SPECIA este " + animal_species
              + ". Foloseste numele in conversatie si NU intreba despre specie.")
    else:
        sp = (SYSTEM_PROMPT
              + "\nSPECIA ANIMALULUI este " + animal_species
              + ". NU intreba despre specie.")

    history = [{"role": "system", "content": sp}]


    if animal_display_name:
        start_msg = "start (specie: " + animal_species + ", nume: " + animal_display_name + ")"
    else:
        start_msg = "start (specie: " + animal_species + ")"

    intro = ollama_chat(history + [{"role": "user", "content": start_msg}])
    print("\nDr. AI: " + intro + "\n")
    history.append({"role": "assistant", "content": intro})

    diagnosis_done = False

    while True:
        user_input = input("Tu: ").strip()
        if user_input.lower() in ("exit", "quit", "iesire"):
            print("La revedere!")
            break
        if not user_input:
            continue

        history.append({"role": "user", "content": user_input})

        ai_reply = ollama_chat(history)
        print("\nDr. AI: " + ai_reply + "\n")
        history.append({"role": "assistant", "content": ai_reply})

        if contains_trigger(ai_reply, TRIGGER_PHRASES):
            if not MODELS_LOADED:
                print("[Modelele ML nu sunt disponibile]")
                continue

            print("Se ruleaza modelul ML final...")

            _, symptoms_text = extract_symptoms_from_conversation(
                history, animal_name=animal_species
            )


            matched = set(match_positive_symptoms(symptoms_text, debug=True, use_semantic=True) if symptoms_text.strip() else [])


            for _msg in history:
                if _msg["role"] == "user":
                    _extra = match_positive_symptoms(_msg["content"], debug=False, use_semantic=False)
                    matched.update(_extra)

            matched = list(matched)
            print("\nSimptome detectate (" + str(len(matched)) + "): " + ", ".join(matched))

            if len(matched) < 1:
                print("Nu s-au detectat simptome suficiente pentru diagnostic ML.")
                continue

            raw_text = symptoms_text + "\n" + "\n".join(
                _msg["content"] for _msg in history if _msg.get("role") == "user"
            )
            matched = enrich_symptoms_from_text(raw_text, matched)
            result = ml_predict(matched, animal_species, raw_text=raw_text)

            diff_text = "\n".join("- " + d for d in result["differential"])
            diff_heading = "Diagnostic diferential (top " + str(len(result["differential"])) + "):\n"

            if animal_display_name:
                result_prompt = (
                    "Modelul ML veterinar specializat a dat urmatoarele rezultate pentru "
                    + animal_display_name + ":\n"
                    + "Diagnostic principal: " + result["disease"] + "\n"
                    + "Confidenta: " + str(result["confidence"]) + "%\n"
                    + "Urgenta: " + str(result["urgency"]) + "\n"
                    + "Severitate: " + str(result["severity"]) + "\n"
                    + "Probabilitate boala: " + str(result["probability_level"]) + "\n"
                    + "\n" + diff_heading + diff_text + "\n"
                    + "\nFormuleaza un raspuns complet in romana pentru medicul veterinar sau managerul adapostului "
                    + "folosind numele " + animal_display_name + ". "
                    + "Explica diagnosticul, urgenta si pasii urmatori."
                )
            else:
                result_prompt = (
                    "Modelul ML veterinar specializat a dat urmatoarele rezultate:\n"
                    + "Diagnostic principal: " + result["disease"] + "\n"
                    + "Confidenta: " + str(result["confidence"]) + "%\n"
                    + "Urgenta: " + str(result["urgency"]) + "\n"
                    + "Severitate: " + str(result["severity"]) + "\n"
                    + "Probabilitate boala: " + str(result["probability_level"]) + "\n"
                    + "\n" + diff_heading + diff_text + "\n"
                    + "\nFormuleaza un raspuns complet in romana pentru medicul veterinar sau managerul adapostului. "
                    + "Explica diagnosticul, urgenta si pasii urmatori."
                )

            history.append({"role": "user", "content": result_prompt})
            final_reply = ollama_chat(history)
            final_reply = polish_romanian_reply(final_reply)
            history.append({"role": "assistant", "content": final_reply})

            print("\nDr. AI: " + final_reply + "\n")
            print("-" * 60)
            print(
                "[Model final raw: " + result["disease"]
                + " | conf=" + str(result["confidence"]) + "%"
                + " | urgency=" + str(result["urgency"]) + "]"
            )
            print()
            diagnosis_done = True


def run_api(start_server=True):
    """
    creeaza serverul Flask al asistentului veterinar si il porneste doar cand este cerut explicit

    @param start_server stabileste daca serverul Flask trebuie pornit imediat dupa configurarea rutelor
    @return aplicatia Flask configurata pentru endpoint-urile de chat veterinar
    """
    from flask import Flask, request, jsonify
    from flask_cors import CORS

    app = Flask(__name__)
    CORS(app)


    _SPECIES_RO = {
        "Dog": "câine", "Cat": "pisică", "Horse": "cal", "Rabbit": "iepure",
        "Bird": "pasăre", "Cow": "vacă", "Pig": "porc", "Sheep": "oaie",
        "Goat": "capră", "Chicken": "pui", "Duck": "rață", "Hamster": "hamster",
        "Bovine": "bovine", "Ovine": "ovine", "Porcine": "porcine",
    }

    @app.route("/api/vet-chat", methods=["POST"])
    def vet_chat():
        """
        gestioneaza conversatia veterinara si decide daca trimite salut, intrebare de clarificare sau diagnostic

        @return raspuns JSON cu mesajul asistentului si, cand exista suficiente date, rezultatul modelului veterinar
        """
        logger.info("Veterinary chat request received")
        data                = request.json or {}
        messages            = data.get("messages", [])
        animal_name         = data.get("animalName", "Dog")
        animal_display_name = data.get("animalDisplayName", "")
        run_ml              = data.get("runML", False)
        language            = data.get("language", "ro")


        single_message = data.get("message")
        if not messages and single_message is not None:
            if not single_message or not str(single_message).strip():
                return jsonify({"error": "message cannot be empty"}), 400
            messages = [{"role": "user", "content": str(single_message)}]

        if not messages:
            return jsonify({"error": "Missing 'message' or 'messages' field"}), 400

        is_en = (language == "en")

        species_ro = _SPECIES_RO.get(animal_name, animal_name.lower())


        sp = SYSTEM_PROMPT_VET_EN if is_en else SYSTEM_PROMPT_VET
        if is_en:
            if animal_display_name:
                sp += ("\nAnimal data: SPECIES = " + animal_name
                       + ", NAME = " + animal_display_name
                       + ". Always refer to the patient as '" + animal_display_name
                       + " (" + animal_name + ")'. Do NOT ask about species or name.")
            else:
                sp += ("\nAnimal data: SPECIES = " + animal_name
                       + ". Refer to the patient using the species name. Do NOT ask about species.")
        else:
            if animal_display_name:
                sp += ("\nDatele animalului: SPECIA = " + animal_name
                       + " (" + species_ro + "), NUME = " + animal_display_name
                       + ". Cand prezinti pacientul foloseste INTOTDEAUNA: '" + animal_display_name
                       + " (" + species_ro + ")'. NU intreba despre specie sau nume.")
            else:
                sp += ("\nDatele animalului: SPECIA = " + animal_name
                       + " (" + species_ro + ")."
                       + " Cand prezinti pacientul foloseste specia in romana: '" + species_ro + "'."
                       + " NU intreba despre specie.")

        if messages and messages[0].get("role") == "system":
            messages[0]["content"] = sp
        else:
            messages.insert(0, {"role": "system", "content": sp})


        user_messages = [m for m in messages if m.get("role") == "user"]
        last_msg = messages[-1] if messages else {}
        is_start = (
            len(user_messages) == 1
            and last_msg.get("role") == "user"
            and last_msg.get("content", "").lower().startswith("start consultatie")
        )
        if is_start:
            if is_en:
                if animal_display_name:
                    greeting = (
                        "Hello! I'm Dr. AI, the platform's virtual veterinary assistant. "
                        "Today we'll be reviewing the case of " + animal_display_name + " (" + animal_name + "). "
                        "Please present the observed clinical signs, their onset, and how they have evolved."
                    )
                else:
                    greeting = (
                        "Hello! I'm Dr. AI, the platform's virtual veterinary assistant. "
                        "Today we'll be reviewing the case of a " + animal_name + " brought in for consultation. "
                        "Please present the observed clinical signs, their onset, and how they have evolved."
                    )
            else:
                if animal_display_name:
                    greeting = (
                        "Bună ziua! Sunt Dr. AI, asistentul veterinar virtual al platformei. "
                        "Astăzi vom analiza cazul lui " + animal_display_name + " (" + species_ro + "). "
                        "Vă rog să prezentați semnele clinice observate, debutul și evoluția lor."
                    )
                else:
                    greeting = (
                        "Bună ziua! Sunt Dr. AI, asistentul veterinar virtual al platformei. "
                        "Astăzi vom analiza cazul unui " + species_ro + " adus în consultație. "
                        "Vă rog să prezentați semnele clinice observate, debutul și evoluția lor."
                    )
            return jsonify({
                "reply": greeting,
                "apiVersion": VET_CHAT_API_VERSION,
            })
        else:
            messages_to_send = messages

        deterministic_ml_ready = has_enough_clinical_data(messages)
        remaining_followup = next_missing_question(messages, is_en=is_en)
        no_meaningful_followup_left = (
            remaining_followup is None and has_minimum_clinical_replies(messages, minimum_replies=4)
        )
        if not deterministic_ml_ready and no_meaningful_followup_left:
            deterministic_ml_ready = True

        if deterministic_ml_ready:
            reply = (
                "Sufficient clinical data. Initiating differential analysis."
                if is_en else
                "Date clinice suficiente. Initiez analiza diferentiala."
            )
        else:
            reply = ollama_chat(messages_to_send)
            if not is_en:
                reply = polish_romanian_reply(reply)
            reply = enforce_non_redundant_followup(reply, messages, is_en=is_en)
            reply = enforce_single_followup_question(reply, messages, is_en=is_en)
            if not is_en:
                reply = polish_romanian_reply(reply)
        response = {
            "reply": reply,
            "apiVersion": VET_CHAT_API_VERSION,
        }


        trigger_phrases = TRIGGER_PHRASES_EN if is_en else TRIGGER_PHRASES
        llm_requested_ml = (
            contains_trigger(reply, trigger_phrases)
            or history_has_trigger(messages, trigger_phrases)
        )
        if llm_requested_ml and not deterministic_ml_ready:
            replacement = remaining_followup
            if replacement:
                reply = replacement
                response["reply"] = reply

        auto_ml = deterministic_ml_ready

        if (run_ml or auto_ml) and MODELS_LOADED:
          symptoms_text = ""
          matched = set(deterministic_symptoms_from_messages(messages))


          if len(matched) < 3:
              try:
                _, symptoms_text = extract_symptoms_from_conversation(
                    messages,
                    model=OLLAMA_MODEL_FAST,
                    animal_name=animal_name
                )
                if symptoms_text.strip():
                    matched.update(match_positive_symptoms(symptoms_text, use_semantic=True))
              except Exception as ex:
                logger.warning("LLM symptom extraction failed; using conversation data instead: %s", ex)

          matched = list(matched)

          if matched:
              raw_text = symptoms_text + "\n" + clinical_text_from_messages(messages)
              matched = enrich_symptoms_from_text(raw_text, matched)
              ml_result = ml_predict(matched, animal_name, raw_text=raw_text)
              diff_text = "\n".join("- " + d for d in ml_result["differential"])
              animal_label = (
                  animal_display_name + " (" + animal_name + ")"
                  if animal_display_name else ("Species: " if is_en else "Specia: ") + animal_name
              )

              response["reply"] = ""
              response["mlResult"] = ml_result
              response["formattedDiagnosis"] = build_formatted_diagnosis(ml_result, is_en=is_en)
              logger.info("Veterinary differential report generated")

        logger.info("Veterinary chat request completed")
        return jsonify(response)

    @app.route("/api/match-symptoms", methods=["POST"])
    def match_symptoms_endpoint():
        """
        expune potrivirea simptomelor pentru verificari si integrare

        @return raspuns JSON cu simptomele recunoscute in textul primit
        """
        data    = request.json or {}
        text    = data.get("text", "")
        matched = match_positive_symptoms(text, debug=False, use_semantic=False)
        return jsonify({"matched": matched, "count": len(matched)})

    @app.route("/health", methods=["GET"])
    def health():
        """
        intoarce starea serviciului de chat si a modelelor de care acesta depinde

        @return raspuns JSON cu starea serviciului Flask, a modelului final si a modelelor Ollama
        """
        available_models = sorted(_available_ollama_models())
        available_model_set = set(available_models)
        ollama_ready = all(
            _matches_available_model(model_name, available_model_set)
            for model_name in [OLLAMA_MODEL_FAST, OLLAMA_MODEL]
        )
        return jsonify({
            "status":           "ok",
            "model":            "final-model-v1",
            "symptoms_indexed": len(canonical_symptoms),
            "models_loaded":    MODELS_LOADED,
            "ollama_ready":     ollama_ready,
            "api_version":      VET_CHAT_API_VERSION,
            "server_booted_at": SERVER_BOOT_TIMESTAMP,
            "main_ollama_model": OLLAMA_MODEL,
            "fast_ollama_model": OLLAMA_MODEL_FAST,
            "requested_main_model": REQUESTED_OLLAMA_MODEL,
            "requested_fast_model": REQUESTED_OLLAMA_MODEL_FAST,
            "available_ollama_models": available_models,
            "analysis_mode":    "deterministic-user-only-v1",
        })

    def _warmup_ollama():
        """incarca anticipat modelul Ollama pentru a reduce timpul primei conversatii"""
        import time
        time.sleep(2)
        try:
            import ollama
            for model in set([OLLAMA_MODEL_FAST, OLLAMA_MODEL]):
                logger.info("Loading Ollama model into memory: %s", model)
                ollama.generate(model=model, prompt="hi", options={"num_predict": 1})
                logger.info("Ollama model is ready: %s", model)
        except Exception as e:
            logger.exception("Ollama warmup failed: %s", e)

    if start_server:
        threading.Thread(target=_warmup_ollama, daemon=True).start()
        logger.info("Veterinary chat API starting on port 5001")
        app.run(host="0.0.0.0", port=5001, debug=False)

    return app


app = run_api(start_server=False)


if __name__ == "__main__":
    if "--api" in sys.argv:
        run_api()
    else:
        run_cli()
