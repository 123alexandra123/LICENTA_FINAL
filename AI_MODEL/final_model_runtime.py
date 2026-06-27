"""contine regulile de normalizare, incarcare si predictie pentru modelul veterinar final"""

import json
import re
from pathlib import Path

import joblib
import numpy as np
import pandas as pd


def _patch_numpy_bitgenerator_pickle_compat() -> None:
    """
    ajuta joblib sa incarce modelele salvate chiar daca versiunea de NumPy difera

    @return nu intoarce o valoare utila, doar aplica ajustarea daca este nevoie
    """
    try:
        import numpy.random._pickle as numpy_random_pickle
    except Exception:
        return

    original_ctor = getattr(numpy_random_pickle, "__bit_generator_ctor", None)
    if not callable(original_ctor):
        return
    if getattr(original_ctor, "_animalcare_compat", False):
        return

    def _compat_bit_generator_ctor(bit_generator_name="MT19937"):
        """
        adapteaza numele generatorului aleator la forma acceptata de versiunea NumPy instalata

        @param bit_generator_name numele sau clasa generatorului aleator salvat in model
        @return generatorul creat prin constructorul original din NumPy
        """
        if isinstance(bit_generator_name, type):
            bit_generator_name = bit_generator_name.__name__
        return original_ctor(bit_generator_name)

    _compat_bit_generator_ctor._animalcare_compat = True
    numpy_random_pickle.__bit_generator_ctor = _compat_bit_generator_ctor


FINAL_MODEL_SPECIES_ALLOWED_PREFIXES = {
    "dogs": {"canine", "small animal", "companion", "multi-species"},
    "cats": {"feline", "small animal", "companion", "multi-species"},
    "rabbits": {"lagomorph", "small animal", "companion", "multi-species"},
    "horses": {"equine", "farm animal", "multi-species"},
    "cows": {"bovine", "ruminant", "farm animal", "multi-species"},
    "goats": {"caprine", "ruminant", "backyard", "farm animal", "multi-species"},
    "sheep": {"ovine", "ruminant", "backyard", "farm animal", "multi-species"},
    "pigs": {"swine", "backyard", "farm animal", "multi-species"},
    "chickens": {"poultry", "avian", "backyard", "farm animal", "multi-species"},
    "ducks": {"poultry", "avian", "backyard", "farm animal", "multi-species"},
    "geese": {"poultry", "avian", "backyard", "farm animal", "multi-species"},
    "turkeys": {"poultry", "avian", "backyard", "farm animal", "multi-species"},
    "parrots": {"avian", "companion", "multi-species"},
    "pigeons": {"avian", "companion", "multi-species"},
    "guinea_pigs": {"small animal", "companion", "multi-species"},
    "hamsters": {"small animal", "companion", "multi-species"},
    "ferrets": {"small animal", "companion", "multi-species"},
}

FINAL_MODEL_DIAGNOSIS_PREFIXES = [
    "small animal",
    "farm animal",
    "multi-species",
    "companion",
    "backyard",
    "canine",
    "feline",
    "lagomorph",
    "equine",
    "bovine",
    "caprine",
    "ovine",
    "swine",
    "poultry",
    "avian",
    "ruminant",
]


def normalize_species(species: str | None) -> str:
    """
    aduce denumirea speciei la valoarea canonica folosita de model

    @param species denumirea speciei primita din aplicatie sau din conversatie
    @return specia in forma folosita la antrenarea modelului
    """
    species_lower = str(species or "").strip().lower()
    mapping = {
        "dog": "dogs",
        "dogs": "dogs",
        "caine": "dogs",
        "cainel": "dogs",
        "cat": "cats",
        "cats": "cats",
        "pisica": "cats",
        "rabbit": "rabbits",
        "rabbits": "rabbits",
        "iepure": "rabbits",
        "horse": "horses",
        "horses": "horses",
        "cal": "horses",
        "cow": "cows",
        "cows": "cows",
        "vaca": "cows",
        "goat": "goats",
        "goats": "goats",
        "capra": "goats",
        "sheep": "sheep",
        "oaie": "sheep",
        "pig": "pigs",
        "pigs": "pigs",
        "porc": "pigs",
        "chicken": "chickens",
        "chickens": "chickens",
        "gaina": "chickens",
        "duck": "ducks",
        "ducks": "ducks",
        "rata": "ducks",
        "goose": "geese",
        "geese": "geese",
        "parrot": "parrots",
        "parrots": "parrots",
        "pigeon": "pigeons",
        "pigeons": "pigeons",
        "guinea pig": "guinea_pigs",
        "guinea pigs": "guinea_pigs",
        "hamster": "hamsters",
        "hamsters": "hamsters",
        "ferret": "ferrets",
        "ferrets": "ferrets",
    }
    return mapping.get(species_lower, species_lower or "dogs")


def diagnosis_prefix(label: str) -> str:
    """
    extrage categoria de specie aflata la inceputul etichetei de diagnostic

    @param label eticheta diagnosticului intors de model
    @return prefixul de specie sau multi-species daca nu se gaseste unul clar
    """
    label_lower = str(label).strip().lower()
    for prefix in FINAL_MODEL_DIAGNOSIS_PREFIXES:
        if label_lower == prefix or label_lower.startswith(prefix + " "):
            return prefix
    return "multi-species"


def probability_level_from_confidence(confidence: float) -> str:
    """
    transforma scorul numeric de incredere intr-un nivel usor de afisat

    @param confidence procentul de incredere calculat pentru predictie
    @return nivelul textual al probabilitatii, precum high, medium sau low
    """
    if confidence >= 85.0:
        return "HIGH"
    if confidence >= 60.0:
        return "MEDIUM"
    if confidence >= 35.0:
        return "LOW"
    return "VERY LOW"


def parse_duration_to_days(duration) -> float:
    """
    transforma durata descrisa in date intr-un numar comparabil de zile

    @param duration durata simptomelor, primita ca text sau numar
    @return durata exprimata in zile
    """
    if duration is None:
        return 0.0
    if isinstance(duration, (int, float)) and not pd.isna(duration):
        return float(duration)

    text = str(duration).strip().lower()
    if not text:
        return 0.0

    match = None
    patterns = [
        r"(\d+(?:[.,]\d+)?)\s*(?:hours?|ore)",
        r"(\d+(?:[.,]\d+)?)\s*(?:days?|zile?|zi)",
        r"(\d+(?:[.,]\d+)?)\s*(?:weeks?|saptamani|săptămâni)",
        r"(\d+(?:[.,]\d+)?)\s*(?:months?|luni)",
    ]
    for pattern in patterns:
        match = re.search(pattern, text)
        if match:
            break
    if not match:
        return 0.0

    value = float(match.group(1).replace(",", "."))
    token = match.group(0)
    if "hour" in token or "ore" in token:
        return value / 24.0
    if "week" in token or "sapt" in token or "săpt" in token:
        return value * 7.0
    if "month" in token or "luni" in token:
        return value * 30.0
    return value


def urgency_from_severity(severity: str) -> str:
    """
    stabileste nivelul de urgenta pornind de la severitatea estimata

    @param severity severitatea estimata pentru caz
    @return nivelul de urgenta folosit in raspunsul aplicatiei
    """
    severity_key = str(severity or "").strip().lower()
    mapping = {
        "mild": "Low",
        "moderate": "Medium",
        "severe": "High",
        "critical": "Critical",
    }
    return mapping.get(severity_key, "Medium")


SEVERITY_RANK = {
    "mild": 0,
    "moderate": 1,
    "severe": 2,
    "critical": 3,
}


def max_severity(current: str, candidate: str) -> str:
    """
    compara severitatea data de model cu severitatea propusa de regulile de urgenta si o pastreaza pe cea mai grava

    @param current severitatea estimata initial
    @param candidate severitatea propusa de o regula clinica suplimentara
    @return severitatea mai grava dintre cele doua valori
    """
    current_key = str(current or "").strip().lower()
    candidate_key = str(candidate or "").strip().lower()
    if SEVERITY_RANK.get(candidate_key, 0) > SEVERITY_RANK.get(current_key, 0):
        return candidate.title()
    return str(current or "Moderate").title()


def conservative_severity_guard(model_severity: str, symptoms: list[str]) -> str:
    """
    ridica prudent severitatea atunci cand simptomele indica un risc mai mare decat modelul

    @param model_severity severitatea estimata initial de model
    @param symptoms simptomele recunoscute pentru animal
    @return severitatea ajustata dupa regulile de siguranta clinica
    """
    symptom_set = {str(item).strip().lower() for item in symptoms if str(item).strip()}
    severity = str(model_severity or "Moderate").title()

    if {
        "collapse",
        "severe dehydration",
        "severe pain",
        "bloody vomiting",
    } & symptom_set:
        severity = max_severity(severity, "Severe")

    if "bloody diarrhea" in symptom_set and (
        {"dehydration", "pale gums", "marked lethargy", "weight loss", "vomiting"} & symptom_set
    ):
        severity = max_severity(severity, "Severe")

    if "difficulty breathing" in symptom_set and (
        {"rapid breathing", "high fever", "pale gums", "wet cough", "panting", "marked lethargy"} & symptom_set
    ):
        severity = max_severity(severity, "Severe")

    if "colic signs" in symptom_set and (
        {"severe pain", "reduced fecal pellets", "dehydration", "loss of appetite"} & symptom_set
    ):
        severity = max_severity(severity, "Severe")

    if severity.lower() == "mild" and (
        {"fever", "vomiting", "diarrhea", "dehydration", "rapid breathing", "reduced appetite"} & symptom_set
    ):
        severity = max_severity(severity, "Moderate")

    return severity


def load_models(model_dir: str | Path):
    """
    incarca modelele si metadatele necesare predictiilor din directorul indicat

    @param model_dir directorul in care se afla fisierele modelului si metadatele
    @return modelul de diagnostic, modelul de severitate si metadatele asociate
    """
    model_dir = Path(model_dir)
    _patch_numpy_bitgenerator_pickle_compat()
    diagnosis_model = joblib.load(model_dir / "diagnosis_model.pkl")
    severity_model = joblib.load(model_dir / "severity_model.pkl")
    metadata = json.loads((model_dir / "metrics.json").read_text(encoding="utf-8"))
    return diagnosis_model, severity_model, metadata


def build_input_frame(
    species: str,
    age: float | int | str | None,
    symptoms: list[str],
    duration_days: float | int | str | None = None,
) -> pd.DataFrame:
    """
    construieste randul de date in forma asteptata de pipeline-ul de predictie

    @param species specia animalului analizat
    @param age varsta animalului
    @param symptoms lista simptomelor folosite pentru predictie
    @param duration_days durata simptomelor, daca este cunoscuta
    @return tabelul cu un singur rand, pregatit pentru pipeline-ul modelului
    """
    row = {
        "animal_species": normalize_species(species),
        "animal_breed": "mixed breed",
        "gender": "unknown",
        "age": pd.to_numeric(pd.Series([age]), errors="coerce").fillna(0).iloc[0],
        "duration_days": parse_duration_to_days(duration_days),
        "symptoms_text": " ".join(str(symptom).strip().lower() for symptom in symptoms if str(symptom).strip()),
    }
    return pd.DataFrame([row])


def apply_species_constraints(species: str, classes, probabilities: np.ndarray) -> np.ndarray:
    """
    elimina diagnosticele incompatibile cu specia animalului

    @param species specia animalului analizat
    @param classes clasele de diagnostic cunoscute de model
    @param probabilities probabilitatile calculate pentru fiecare clasa
    @return probabilitatile ajustate dupa regulile de compatibilitate cu specia
    """
    allowed = FINAL_MODEL_SPECIES_ALLOWED_PREFIXES.get(normalize_species(species))
    if not allowed:
        return probabilities
    constrained = np.array(probabilities, copy=True)
    mask = np.array([diagnosis_prefix(c) in allowed for c in classes])
    if np.any(mask):
        constrained[~mask] = 0.0
        total = float(constrained.sum())
        if total > 0.0:
            constrained = constrained / total
    return constrained


def apply_clinical_consistency_adjustments(
    classes,
    probabilities: np.ndarray,
    symptoms: list[str],
    duration_days: float | int | str | None = None,
) -> np.ndarray:
    """
    ajusteaza probabilitatile pentru a pastra coerenta dintre simptome, specie si diagnostic

    @param classes clasele de diagnostic cunoscute de model
    @param probabilities probabilitatile initiale calculate de model
    @param symptoms simptomele recunoscute in cazul analizat
    @param duration_days durata simptomelor, daca este disponibila
    @return probabilitatile ajustate dupa regulile clinice suplimentare
    """
    adjusted = np.array(probabilities, copy=True)
    symptom_set = {str(item).strip().lower() for item in symptoms if str(item).strip()}
    duration_value = parse_duration_to_days(duration_days)

    dermatologic_markers = {
        "itching", "skin lesions", "hair loss", "red skin", "scaly patches",
        "ear inflammation", "localized swelling", "coat changes", "face rubbing",
        "paw licking", "lichenification", "chronic pruritus", "seasonal itching",
    }
    respiratory_markers = {
        "coughing", "wet cough", "intermittent cough", "nasal discharge",
        "purulent discharge", "difficulty breathing", "rapid breathing",
        "panting", "crackles",
    }
    strong_dermatologic_context = (
        len(symptom_set & dermatologic_markers) >= 2
        and not (symptom_set & respiratory_markers)
    )

    if strong_dermatologic_context:
        for idx, label in enumerate(classes):
            label_lower = str(label).strip().lower()
            if any(token in label_lower for token in ["pneum", "respir", "cough", "nasal"]):
                adjusted[idx] *= 0.02
            elif any(token in label_lower for token in ["gastro", "enter", "vomit", "diarr", "colic", "parasitosis"]):
                adjusted[idx] *= 0.04
            elif any(token in label_lower for token in ["dermat", "skin", "allergic", "atopic", "ringworm"]):
                adjusted[idx] *= 8.0
        total = float(adjusted.sum())
        if total > 0.0:
            adjusted = adjusted / total

    has_digestive_core = (
        {"vomiting", "diarrhea"} <= symptom_set
        or (
            "vomiting" in symptom_set
            and {"pain", "reduced appetite", "loss of appetite", "lethargy"} & symptom_set
        )
        or (
            "diarrhea" in symptom_set
            and {"pain", "reduced appetite", "loss of appetite", "lethargy"} & symptom_set
        )
    )
    acute_digestive_context = has_digestive_core and (
        "sudden onset" in symptom_set or (duration_value > 0 and duration_value <= 4.0)
    )
    no_blood_markers = not ({"bloody diarrhea", "bloody vomiting", "black stool"} & symptom_set)
    no_urinary_markers = not (
        {
            "frequent urination",
            "recent urination increase",
            "hematuria",
            "polyuria",
            "lower urinary pain",
            "kidney pain",
            "polydipsia",
            "excessive thirst",
            "marked thirst",
        }
        & symptom_set
    )
    no_parasitic_markers = not (
        {
            "weight loss",
            "chronic weight loss",
            "poor growth",
            "pot belly",
            "worm segments",
            "anal irritation",
            "mucus diarrhea",
            "foul stool",
            "black stool",
            "pale gums",
        }
        & symptom_set
    )
    stable_digestive_profile = not (
        {"severe dehydration", "collapse", "pale gums", "marked lethargy"} & symptom_set
    )

    if not has_digestive_core:
        return adjusted

    for idx, label in enumerate(classes):
        label_lower = str(label).strip().lower()
        factor = 1.0

        if no_urinary_markers and any(
            token in label_lower
            for token in ["urinary tract infection", "urinary", "cyst", "kidney", "hematur"]
        ):
            factor *= 0.18

        if no_blood_markers and stable_digestive_profile and "hemorrhagic gastroenteritis" in label_lower:
            factor *= 0.30

        if no_parasitic_markers and duration_value <= 7.0 and any(
            token in label_lower
            for token in ["parasitosis", "hookworm", "roundworm", "tapeworm", "giardiasis"]
        ):
            factor *= 0.40

        if acute_digestive_context:
            if "acute gastroenteritis" in label_lower:
                factor *= 1.35
            elif "bacterial gastroenteritis" in label_lower:
                factor *= 1.18

        adjusted[idx] *= factor

    total = float(adjusted.sum())
    if total > 0.0:
        adjusted = adjusted / total
    return adjusted


def infer_syndrome_from_label(label: str) -> str:
    """
    identifica sindromul clinic sugerat de eticheta diagnosticului

    @param label eticheta diagnosticului intors de model
    @return sindromul clinic dominant sugerat de diagnostic
    """
    value = str(label or "").strip().lower()
    if any(token in value for token in ["pneum", "respir", "cough", "nasal"]):
        return "respiratory"
    if any(token in value for token in ["gastro", "enter", "colic", "vomit", "diarr", "parasitosis"]):
        return "digestive"
    if any(token in value for token in ["urinary", "kidney", "cyst", "hematur"]):
        return "urinary"
    if any(token in value for token in ["dermat", "skin", "allergic", "atopic", "ringworm"]):
        return "dermatologic"
    if any(token in value for token in ["diabetes", "metabolic", "endocrine"]):
        return "metabolic"
    if any(token in value for token in ["infect", "bacterial", "viral", "fungal", "systemic"]):
        return "systemic"
    return "other"


def infer_syndrome_from_symptoms(symptoms: list[str]) -> str:
    """
    identifica sindromul dominant pe baza simptomelor recunoscute

    @param symptoms lista simptomelor folosite la predictie
    @return sindromul clinic cu cele mai multe indicii in simptome
    """
    symptom_set = {str(item).strip().lower() for item in symptoms if str(item).strip()}
    families = {
        "respiratory": {
            "coughing", "wet cough", "intermittent cough", "nasal discharge",
            "purulent discharge", "eye discharge", "difficulty breathing",
            "rapid breathing", "panting", "crackles",
        },
        "digestive": {
            "vomiting", "bloody vomiting", "diarrhea", "bloody diarrhea",
            "mucus diarrhea", "black stool", "foul stool", "pain",
            "severe pain", "colic signs", "abdominal bloating", "bloating",
            "reduced fecal pellets", "flank pain", "tooth grinding",
            "flatulence", "rumen stasis", "crop stasis", "reduced feed intake",
        },
        "urinary": {
            "frequent urination", "recent urination increase", "hematuria",
            "polyuria", "lower urinary pain", "kidney pain", "polydipsia",
            "excessive thirst", "marked thirst",
        },
        "dermatologic": {
            "itching", "skin lesions", "hair loss", "red skin", "scaly patches",
            "ear inflammation", "localized swelling", "coat changes", "face rubbing",
            "paw licking", "lichenification", "chronic pruritus", "seasonal itching",
        },
        "systemic": {
            "fever", "high fever", "mild fever", "persistent fever", "lethargy",
            "fatigue", "weakness", "dehydration", "severe dehydration",
            "pale gums", "collapse", "marked lethargy", "persistent lethargy",
        },
    }
    scores = {family: len(symptom_set & items) for family, items in families.items()}
    best_family = max(scores, key=scores.get)
    return best_family if scores[best_family] > 0 else "other"


def species_label_for_syndrome(species: str) -> str:
    """
    alege eticheta de specie potrivita pentru prezentarea unui sindrom

    @param species specia animalului in forma normalizata
    @return eticheta de specie folosita in denumirea diagnosticului general
    """
    mapping = {
        "dogs": "canine",
        "cats": "feline",
        "rabbits": "rabbit",
        "horses": "equine",
        "cows": "bovine",
        "goats": "caprine",
        "sheep": "ovine",
        "pigs": "swine",
        "chickens": "avian",
        "ducks": "avian",
        "geese": "avian",
        "turkeys": "avian",
        "parrots": "avian",
        "pigeons": "avian",
        "guinea_pigs": "small animal",
        "hamsters": "small animal",
        "ferrets": "small animal",
    }
    return mapping.get(normalize_species(species), "animal")


def low_confidence_presentation(species: str, symptoms: list[str], raw_label: str) -> str:
    """
    construieste o formulare prudenta atunci cand predictia nu are suficienta incredere

    @param species specia animalului analizat
    @param symptoms simptomele folosite pentru predictie
    @param raw_label diagnosticul brut intors de model
    @return o eticheta mai generala, potrivita pentru cazurile cu incredere redusa
    """
    syndrome = infer_syndrome_from_symptoms(symptoms)
    if syndrome == "other":
        syndrome = infer_syndrome_from_label(raw_label)
    prefix = species_label_for_syndrome(species)
    labels = {
        "respiratory": f"{prefix} respiratory syndrome",
        "digestive": f"{prefix} digestive syndrome",
        "urinary": f"{prefix} urinary syndrome",
        "dermatologic": f"{prefix} dermatologic syndrome",
        "metabolic": f"{prefix} metabolic syndrome",
        "systemic": f"{prefix} systemic inflammatory/infectious syndrome",
        "other": f"{prefix} undifferentiated clinical syndrome",
    }
    return labels.get(syndrome, labels["other"])


def predict(
    diagnosis_model,
    severity_model,
    metadata: dict,
    species: str,
    age,
    symptoms: list[str],
    duration_days: float | int | str | None = None,
    top_k: int = 7,
) -> dict:
    """
    ruleaza predictia si intoarce rezultatul clinic intr-o forma structurata

    @param diagnosis_model modelul antrenat pentru predictia diagnosticului
    @param severity_model modelul antrenat pentru predictia severitatii
    @param metadata metadatele modelului folosite in raspuns
    @param species specia animalului analizat
    @param age varsta animalului
    @param symptoms simptomele recunoscute pentru cazul curent
    @param duration_days durata simptomelor, daca este cunoscuta
    @param top_k numarul de diagnostice alternative pastrate in rezultat
    @return dictionarul cu diagnosticul principal, severitatea, urgenta si diagnosticele diferentiale
    """
    duration_value = parse_duration_to_days(duration_days)
    frame = build_input_frame(species, age, symptoms, duration_days=duration_value)

    diagnosis_proba = diagnosis_model.predict_proba(frame)[0]
    diagnosis_classes = diagnosis_model.named_steps["clf"].classes_
    diagnosis_proba = apply_species_constraints(species, diagnosis_classes, diagnosis_proba)
    diagnosis_proba = apply_clinical_consistency_adjustments(
        diagnosis_classes,
        diagnosis_proba,
        symptoms,
        duration_days=duration_value,
    )

    top_indices = np.argsort(diagnosis_proba)[::-1][:top_k]
    best_idx = int(top_indices[0])
    confidence = float(diagnosis_proba[best_idx] * 100.0)

    severity_proba = severity_model.predict_proba(frame)[0]
    severity_classes = severity_model.named_steps["clf"].classes_
    severity_raw = str(severity_classes[int(np.argmax(severity_proba))]).strip().lower()
    severity_value = conservative_severity_guard(severity_raw.title(), symptoms)

    differential = [
        f"{diagnosis_classes[idx]} ({diagnosis_proba[idx] * 100:.1f}%)"
        for idx in top_indices
        if diagnosis_proba[idx] > 0.0005
    ]
    if not differential:
        differential = [f"{diagnosis_classes[best_idx]} ({diagnosis_proba[best_idx] * 100:.1f}%)"]

    raw_label = str(diagnosis_classes[best_idx])
    display_label = raw_label
    low_confidence = confidence < 35.0
    if low_confidence:
        display_label = low_confidence_presentation(species, symptoms, raw_label)

    return {
        "disease": display_label,
        "raw_disease": raw_label,
        "confidence": round(confidence, 2),
        "probability_level": probability_level_from_confidence(confidence),
        "severity": severity_value,
        "urgency": urgency_from_severity(severity_value),
        "differential": differential,
        "possible_conditions": differential,
        "low_confidence": low_confidence,
        "version": metadata.get("version", "final-model"),
    }
