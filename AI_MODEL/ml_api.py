"""expune prin Flask predictiile modelului veterinar intr-un format compatibil cu backend-ul Java"""

from flask import Flask, request, jsonify
from flask_cors import CORS
import joblib
import pandas as pd
import numpy as np
import os
import re
import json
import sys
import logging
from datetime import datetime
from itertools import combinations
from pathlib import Path
import warnings
from final_model_runtime import load_models as load_final_models
from final_model_runtime import predict as predict_final_model
warnings.filterwarnings('ignore')

logging.basicConfig(
    level=os.getenv('LOG_LEVEL', 'INFO').upper(),
    format='%(asctime)s %(levelname)s %(name)s - %(message)s'
)
logger = logging.getLogger('ml_api')

if hasattr(sys.stdout, 'reconfigure'):
    sys.stdout.reconfigure(encoding='utf-8', errors='replace')
if hasattr(sys.stderr, 'reconfigure'):
    sys.stderr.reconfigure(encoding='utf-8', errors='replace')

app = Flask(__name__)
CORS(app)


BASE_DIR = Path(__file__).resolve().parent
HOMEFOCUS_DIR = BASE_DIR / 'models_final_model'
logger.info("Loading final veterinary models")

HOMEFOCUS_LOADED = False
MODELS_LOADED = False
homefocus_diagnosis_model = None
homefocus_severity_model = None
homefocus_metadata = {}
metadata = {}

try:
    homefocus_diagnosis_model, homefocus_severity_model, homefocus_metadata = load_final_models(HOMEFOCUS_DIR)
    metadata = dict(homefocus_metadata)
    metadata.setdefault('training_date', datetime.now().isoformat())
    HOMEFOCUS_LOADED = True
    MODELS_LOADED = True
    logger.info("Veterinary models loaded successfully")
    logger.info("Model version: %s", homefocus_metadata.get('version', 'unknown'))
except Exception as e:
    logger.exception("Veterinary models could not be loaded: %s", e)


RO_EN_SYMPTOMS = {

    'febra': 'Fever', 'febră': 'Fever', 'temperatura ridicata': 'Fever',
    'temperatură ridicată': 'Fever', 'temperatura mare': 'Fever',
    'pierdere in greutate': 'Weight loss', 'pierdere în greutate': 'Weight loss',
    'scadere in greutate': 'Weight loss', 'scădere în greutate': 'Weight loss',
    'slabire': 'Weight loss', 'slăbire': 'Weight loss',
    'diaree': 'Diarrhea', 'scaun lichid': 'Diarrhea',
    'tuse': 'Coughing', 'tuseste': 'Coughing', 'tușește': 'Coughing',
    'durere': 'Pain', 'dureri': 'Pains', 'durere abdominala': 'Abdominal pain',
    'durere abdominală': 'Abdominal pain', 'dureri abdominale': 'Abdominal pain',
    'letargie': 'Lethargy', 'oboseala': 'Lethargy', 'oboseală': 'Lethargy',
    'somnolenta': 'Lethargy', 'somnolență': 'Lethargy',
    'moarte': 'Death',
    'depresie': 'Depression', 'trist': 'Depression', 'apatie': 'Apathy',
    'varsaturi': 'Vomiting', 'vărsături': 'Vomiting', 'voma': 'Vomiting',
    'vomitat': 'Vomiting', 'vomită': 'Vomiting',
    'slabiciune': 'Weakness', 'slăbiciune': 'Weakness',
    'lipsa pofta de mancare': 'Loss of appetite', 'lipsa poftei de mancare': 'Loss of appetite',
    'lipsa poftei de mâncare': 'Loss of appetite', 'nu mananca': 'Loss of appetite',
    'nu mănâncă': 'Loss of appetite', 'refuza mancarea': 'Loss of appetite',
    'refuză mâncarea': 'Loss of appetite', 'anorexie': 'Anorexia',
    'apetit scazut': 'Decreased appetite', 'apetit scăzut': 'Decreased appetite',
    'pofta de mancare scazuta': 'Decreased appetite',
    'secretii nazale': 'Nasal Discharge', 'secreții nazale': 'Nasal Discharge',
    'nas curgator': 'Nasal Discharge', 'nas curgător': 'Nasal Discharge',
    'stranut': 'Sneezing', 'strănut': 'Sneezing', 'stranuturi': 'Sneezing',
    'schioapata': 'Lameness', 'șchiopătare': 'Lameness', 'schiopatare': 'Lameness',
    'schioapata': 'Lameness',
    'umflatura': 'Swelling', 'umflătură': 'Swelling', 'inflamat': 'Swelling',
    'dificultati de respiratie': 'Difficulty in breathing',
    'dificultăți de respirație': 'Difficulty in breathing',
    'respiratie grea': 'Difficulty in breathing',
    'respirație grea': 'Difficulty in breathing',
    'gafaie': 'Difficulty in breathing', 'gâfâie': 'Difficulty in breathing',
    'deshidratare': 'Dehydration',
    'orbire': 'Blindness', 'nu vede': 'Blindness',
    'convulsii': 'Convulsion', 'seizuri': 'Seizures', 'crize': 'Seizures',
    'caderea parului': 'Hair loss', 'căderea părului': 'Hair loss',
    'piele iritata': 'Skin rashes', 'piele iritată': 'Skin rashes',
    'eruptie cutanata': 'Skin rashes', 'erupție cutanată': 'Skin rashes',
    'mancarime': 'Itching', 'mâncărime': 'Itching', 'se scarpina': 'Scratching',
    'se scarpină': 'Scratching',
    'sangerare': 'Bleeding wounds', 'sângerare': 'Bleeding wounds',
    'sange in scaun': 'Blood in stool', 'sânge în scaun': 'Blood in stool',
    'sange in urina': 'Blood in urine', 'sânge în urină': 'Blood in urine',
    'constipatie': 'Constipation', 'constipație': 'Constipation',
    'tremuraturi': 'Tremors', 'tremurături': 'Tremors',
    'paralizie': 'Paralysis',
    'ochi rosii': 'Red Eye', 'ochi roșii': 'Red Eye',
    'secretii oculare': 'Discharge from eye', 'secreții oculare': 'Discharge from eye',
    'secretii din ochi': 'Discharge from eye', 'secreții din ochi': 'Discharge from eye',
    'secretii': 'Discharge', 'secreții': 'Discharge',
    'greata': 'Nausea', 'greață': 'Nausea',
    'balonare': 'Distended stomach', 'balonări': 'Distended stomach',
    'icter': 'Jaundice', 'galben': 'Jaundice',
    'agresivitate': 'Aggressiveness', 'agresiv': 'Aggressiveness',
    'agitat': 'Restlessness', 'agitatie': 'Restlessness', 'agitație': 'Restlessness',
    'nervos': 'Restlessness',
    'se impleticeste': 'Staggering', 'se împleticește': 'Staggering',
    'mers necoordinat': 'Staggering', 'ameteli': 'Dizziness', 'amețeli': 'Dizziness',
    'frisoane': 'Chills',
    'salivatie excesiva': 'drooling', 'salivație excesivă': 'drooling',
    'bale': 'drooling',
    'pierdere de par': 'Hair loss', 'pierdere de păr': 'Hair loss',
    'rani': 'Wounds', 'răni': 'Wounds', 'rana': 'Wounds', 'rană': 'Wounds',
    'respira greu': 'Heavy Breathing', 'respiră greu': 'Heavy Breathing',
    'respira repede': 'Rapid Breathing', 'respiră repede': 'Rapid Breathing',
    'nu bea apa': 'Dehydration', 'nu bea apă': 'Dehydration',
    'crestere in greutate': 'Weight gain', 'creștere în greutate': 'Weight gain',
    'artrita': 'Arthritis', 'artrită': 'Arthritis',
    'dureri articulare': 'Joint pain',
    'dureri musculare': 'Muscle pain',
    'probleme urinare': 'urination problem',
    'scaun negru': 'Black stool', 'scaun cu sange': 'Blood in stool',
    'miros urat': 'Bad smell', 'miros urât': 'Bad smell',
    'respiratie urat mirositoare': 'Bad breath', 'respirație urât mirositoare': 'Bad breath',
    'halena': 'Bad breath',
    'pete pe piele': 'Skin rashes',
    'noduli': 'Nodule', 'noduri': 'Nodule',
    'tumoare': 'Tumour', 'tumori': 'Tumour',
    'inflamatie': 'Inflammation', 'inflamație': 'Inflammation',
    'tuse puternica': 'Strong cough', 'tuse puternică': 'Strong cough',
    'ochi umflati': 'Swelling of eye', 'ochi umflați': 'Swelling of eye',
    'gat umflat': 'Swelling of neck', 'gât umflat': 'Swelling of neck',
}


EN_SYNONYMS = {
    'tired': 'Lethargy', 'tiredness': 'Lethargy', 'fatigue': 'Lethargy',
    'throwing up': 'Vomiting', 'puking': 'Vomiting',
    'runny nose': 'Nasal Discharge', 'nasal discharge': 'Nasal Discharge',
    'limp': 'Lameness', 'limping': 'Lameness',
    'itch': 'Itching', 'itchy': 'Itching', 'scratching': 'Scratching',
    'no appetite': 'Loss of appetite', 'not eating': 'Loss of appetite',
    'won\'t eat': 'Loss of appetite', 'refuses food': 'Loss of appetite',
    'high temperature': 'Fever', 'high temp': 'Fever',
    'breathing difficulty': 'Difficulty in breathing',
    'hard to breathe': 'Difficulty in breathing',
    'trouble breathing': 'Difficulty in breathing',
    'shortness of breath': 'Shortness of breath',
    'stomach pain': 'Abdominal pain', 'belly pain': 'Abdominal pain',
    'eye discharge': 'Discharge from eye',
    'weight gain': 'Weight gain', 'losing weight': 'Weight loss',
    'bloody stool': 'Blood in stool', 'bloody urine': 'Blood in urine',
    'shaking': 'Tremors', 'shivering': 'Chills',
    'drool': 'drooling', 'drooling': 'drooling', 'excessive saliva': 'drooling',
    'seizure': 'Seizures', 'fits': 'Seizures', 'convulsions': 'Convulsion',
    'swollen': 'Swelling', 'bloated': 'Distended stomach',
    'rash': 'Skin rashes', 'skin rash': 'Skin rashes',
    'hair falling out': 'Hair loss', 'fur loss': 'Hair loss',
    'can\'t walk': 'Difficulty in walking', 'difficulty walking': 'Difficulty walking',
    'aggressive': 'Aggressiveness', 'restless': 'Restlessness',
    'lethargic': 'Lethargy', 'weak': 'Weakness',
    'cough': 'Coughing', 'fever': 'Fever', 'diarrhea': 'Diarrhea',
    'constipated': 'Constipation',
    'blind': 'Blindness', 'paralyzed': 'Paralysis', 'paralysed': 'Paralysis',
    'jaundice': 'Jaundice', 'yellow skin': 'Jaundice',
    'dehydrated': 'Dehydration', 'thirsty': 'Dehydration',
    'stiff': 'Body stiffness', 'stiffness': 'Body stiffness',
    'wound': 'Wounds', 'wounds': 'Wounds',
}


def _pair_slug(symptom_name):
    """
    transforma denumirea unui simptom intr-o cheie stabila pentru combinatii

    @param symptom_name denumirea simptomului care trebuie pregatita pentru numele unei coloane
    @return textul curatat, scris cu litere mici si separat prin underscore
    """
    s = re.sub(r'[^a-z0-9]+', '_', symptom_name.lower().strip())
    return s.strip('_') or 'x'


def parse_symptoms_to_features(symptoms_text):
    """
    transforma textul simptomelor in caracteristicile binare asteptate de model

    @param symptoms_text textul cu simptome primit din formular sau din conversatia veterinara
    @return tabelul cu valorile 0 si 1 pentru caracteristicile folosite de model
    """
    expected_features = metadata.get('feature_names', metadata.get('feature_columns', []))


    lower_to_originals: dict[str, list[str]] = {}
    for f in expected_features:
        key = f.lower().strip()
        lower_to_originals.setdefault(key, []).append(f)


    symptom_to_features: dict[str, list[str]] = {}
    for f in expected_features:
        if f.startswith('has_'):
            symptom_part = f[4:].strip().lower()
            symptom_to_features.setdefault(symptom_part, []).append(f)

    features = {f: 0 for f in expected_features}

    def activate(feature_key):
        """
        seteaza pe 1 caracteristica gasita, ca modelul sa stie ca simptomul apare in text

        @param feature_key numele caracteristicii din lista folosita la antrenarea modelului
        """
        if feature_key in features:
            features[feature_key] = 1

    def activate_by_symptom_name(name: str) -> bool:
        """
        cauta simptomul in caracteristicile modelului si il marcheaza ca prezent daca exista o potrivire

        @param name denumirea simptomului extrasa din text sau din lista de sinonime
        @return true daca simptomul a fost recunoscut si activat, altfel false
        """
        name_lower = name.strip().lower()
        matched = False


        key = f'has_{name_lower}'
        if key in lower_to_originals:
            for orig in lower_to_originals[key]:
                activate(orig)
            matched = True


        if name_lower in symptom_to_features:
            for orig in symptom_to_features[name_lower]:
                activate(orig)
            matched = True


        if not matched:
            for symptom_part, feat_keys in symptom_to_features.items():
                shorter = min(len(name_lower), len(symptom_part))
                longer = max(len(name_lower), len(symptom_part))

                if shorter >= 3 and (shorter / longer) >= 0.55:
                    if (name_lower in symptom_part) or (symptom_part in name_lower):
                        for fk in feat_keys:
                            activate(fk)
                        matched = True

        return matched


    text = symptoms_text.strip()


    for delim in [',', ';', '\n', ' and ', ' si ', ' și ', ' and ', ' & ']:
        text = text.replace(delim, '|')
    tokens = [t.strip() for t in text.split('|') if t.strip()]

    matched_count = 0

    for token in tokens:
        token_lower = token.lower().strip()


        if any(skip in token_lower for skip in [
            'primary symptoms:', 'temperature:', 'duration:', 'appetite:',
            'behavior:', 'additional symptoms:', 'chronic symptoms',
            'nu am masurat', 'nu am măsurat', 'normal (37', 'normal'
        ]) and len(token_lower) < 30 and token_lower in [
            'normal', 'nu', 'nu am masurat', 'nu am măsurat',
            'normal (37-39°c)', 'chronic symptoms'
        ]:
            continue


        ro_match = RO_EN_SYMPTOMS.get(token_lower)
        if ro_match:
            if activate_by_symptom_name(ro_match):
                matched_count += 1
                continue


        en_match = EN_SYNONYMS.get(token_lower)
        if en_match:
            if activate_by_symptom_name(en_match):
                matched_count += 1
                continue


        if activate_by_symptom_name(token):
            matched_count += 1
            continue


        words = token_lower.split()
        if len(words) > 1:
            for word in words:
                if len(word) < 4:
                    continue
                ro_w = RO_EN_SYMPTOMS.get(word)
                if ro_w:
                    activate_by_symptom_name(ro_w)
                    matched_count += 1
                    continue
                en_w = EN_SYNONYMS.get(word)
                if en_w:
                    activate_by_symptom_name(en_w)
                    matched_count += 1

    active_count = sum(1 for v in features.values() if v == 1)
    logger.debug(
        "Symptom processing completed: %s tokens, %s matches, %s active features",
        len(tokens),
        matched_count,
        active_count
    )

    return pd.DataFrame([features])


def split_symptoms_for_homefocus(symptoms_text, active_has):
    """
    separa simptomele intr-o lista curata pentru modelul final

    @param symptoms_text textul initial cu simptomele animalului
    @param active_has caracteristicile de tip has_ care au fost deja activate pentru model
    @return lista simptomelor curatate si completate pana la numarul de intrari asteptat de model
    """
    symptoms = []
    for col in active_has:
        clean = col[4:].strip() if col.startswith('has_') else col.strip()
        if clean and clean.lower() not in {s.lower() for s in symptoms}:
            symptoms.append(clean.lower())

    text = str(symptoms_text or '').lower()
    for delim in [';', '\n', ' and ', ' si ', ' și ', ' & ']:
        text = text.replace(delim, ',')
    for token in [t.strip() for t in text.split(',') if t.strip()]:
        if ':' in token:
            token = token.split(':', 1)[1].strip()
        token = RO_EN_SYMPTOMS.get(token, EN_SYNONYMS.get(token, token))
        token = str(token).lower().replace('_', ' ').strip()
        if token and token not in {s.lower() for s in symptoms}:
            symptoms.append(token)

    symptoms = symptoms[:5]
    while len(symptoms) < 5:
        symptoms.append('')
    return symptoms


def predict_homefocus(species, age, symptoms_text, active_has):
    """
    ruleaza modelul final folosind specia, varsta si simptomele primite

    @param species specia animalului pentru care se face predictia
    @param age varsta animalului folosita ca informatie suplimentara pentru model
    @param symptoms_text textul simptomelor descrise pentru animal
    @param active_has caracteristicile binare deja activate din simptomele recunoscute
    @return rezultatul brut al modelului final, cu diagnostic, severitate si informatii de interpretare
    """
    if not HOMEFOCUS_LOADED:
        return None

    symptom_values = split_symptoms_for_homefocus(symptoms_text, active_has)
    result = predict_final_model(
        homefocus_diagnosis_model,
        homefocus_severity_model,
        homefocus_metadata,
        species=species,
        age=age,
        symptoms=symptom_values,
        top_k=7,
    )
    if result["confidence"] < 25.0:
        logger.info("Prediction confidence is below the preferred threshold")
    return {
        'disease': result['disease'],
        'confidence': result['confidence'],
        'possible_conditions': result['possible_conditions'],
        'severity': result['severity'],
        'probability_level': result['probability_level'],
        'urgency': result['urgency'],
        'version': result['version'],
    }


def map_to_java_response(
    disease,
    probability,
    severity,
    urgency,
    confidence,
    possible_conditions_override=None,
    ai_model_version=None,
):
    """
    transforma rezultatul modelului in raspunsul JSON pe care backend-ul il poate folosi direct

    @param disease diagnosticul principal estimat de model
    @param probability nivelul de probabilitate asociat diagnosticului principal
    @param severity nivelul de severitate estimat pentru cazul analizat
    @param urgency nivelul de urgenta calculat pentru recomandarile afisate utilizatorului
    @param confidence procentul de incredere intors de model pentru diagnosticul principal
    @param possible_conditions_override lista de diagnostice alternative, daca modelul a intors deja una
    @param ai_model_version versiunea modelului folosita pentru predictia curenta
    @return dictionarul trimis catre backend, cu diagnosticul si explicatiile necesare in aplicatie
    """
    java_urgency = urgency


    possible_conditions = []
    diff_disease_names = []
    if possible_conditions_override:
        possible_conditions = possible_conditions_override
        diff_disease_names = [
            re.sub(r'\s*\([0-9.]+%\)\s*$', '', item).strip()
            for item in possible_conditions_override
        ]
    if not possible_conditions:
        possible_conditions = [disease]
        diff_disease_names = [disease]


    GENERIC_DIAGNOSES = {'Internal Parasites', 'Viral Infection (Unspecified)', 'Malnutrition'}

    primary = disease
    display_confidence = confidence


    if disease in GENERIC_DIAGNOSES and confidence < 60 and len(diff_disease_names) >= 2:

        specific_alt = None
        for name in diff_disease_names[1:]:
            if name not in GENERIC_DIAGNOSES:
                specific_alt = name
                break

        if specific_alt:

            primary = f"{disease} / {specific_alt}"


    treatments = get_recommended_treatments_from_differentials(diff_disease_names, severity, urgency)


    notes = build_diagnostic_notes(disease, probability, severity, urgency)

    return {
        "primaryDiagnosis": primary,
        "confidence": display_confidence,
        "possibleConditions": possible_conditions,
        "recommendedTreatments": treatments,
        "urgencyLevel": java_urgency,
        "notes": notes,
        "probabilityLevel": probability,
        "severityLevel": severity,
        "differentialDiagnoses": possible_conditions,
        "aiModelVersion": ai_model_version or metadata.get('training_date', 'Unknown')
    }


DISEASE_TREATMENTS = {
    'Parasites': ["Deworming medication (Fenbendazole or Ivermectin)", "Repeat treatment in 2-3 weeks", "Fecal examination follow-up"],
    'Viral': ["Supportive care with IV fluids", "Isolation from other animals", "Symptomatic treatment"],
    'Pneumonia': ["Antibiotic therapy (Amoxicillin or Doxycycline)", "Oxygen therapy if severe", "Nebulization therapy"],
    'Respiratory': ["Antibiotic therapy (Amoxicillin or Doxycycline)", "Oxygen therapy if severe", "Nebulization therapy"],
    'Bronchitis': ["Bronchodilator therapy", "Anti-inflammatory medication", "Cough suppressants if needed"],
    'Malnutrition': ["Gradual refeeding with high-quality diet", "Vitamin and mineral supplementation", "Monitor body weight weekly"],
    'Parvovirus': ["Aggressive IV fluid therapy", "Anti-nausea medication (Maropitant)", "Isolation — highly contagious"],
    'Distemper': ["Supportive care and IV fluids", "Anticonvulsant therapy if seizures", "Isolation from other animals"],
    'Tuberculosis': ["Quarantine the animal", "Report to veterinary authorities", "Long-term antibiotic therapy"],
    'Leptospirosis': ["Antibiotic therapy (Doxycycline)", "IV fluid support", "Zoonotic precautions — wear gloves"],
    'Influenza': ["Rest and supportive care", "NSAIDs for fever control", "Monitor for secondary infections"],
    'Salmonellosis': ["Fluid therapy for dehydration", "Probiotics to restore gut flora", "Zoonotic precautions"],
    'Anthrax': ["Emergency antibiotic therapy (Penicillin)", "Quarantine immediately", "Report to veterinary authorities"],
    'Mastitis': ["Antibiotic therapy (intramammary)", "Anti-inflammatory medication", "Frequent milking of affected quarter"],
    'Brucellosis': ["Long-term antibiotic therapy", "Quarantine — zoonotic risk", "Regular serological testing"],
    'Coccidiosis': ["Sulfonamide-based antiparasitic (Sulfadimethoxine)", "Fluid therapy", "Improve sanitation and hygiene"],
    'Tetanus': ["Tetanus antitoxin administration", "Muscle relaxants (Diazepam)", "Wound debridement and antibiotics"],
    'Foot and Mouth': ["Quarantine immediately", "Supportive care — soft food", "Report to veterinary authorities"],
    'Lyme': ["Antibiotic therapy (Doxycycline, 4 weeks)", "Pain management (NSAIDs)", "Tick prevention protocol"],
    'Wasting': ["Nutritional support program", "Quarantine from herd", "No known cure — monitor and report"],
    'Enterotoxemia': ["Antitoxin administration", "IV fluid therapy", "Vaccination of remaining herd"],
    'Giardiasis': ["Metronidazole or Fenbendazole", "Disinfect environment", "Retest fecal after treatment"],
    'Gastroenteritis': ["IV fluid therapy", "Anti-emetics for vomiting", "Bland diet for recovery"],
    'West Nile': ["Supportive care — no specific treatment", "Anti-inflammatory medication", "Mosquito control measures"],
    'Arthritis': ["Pain management (NSAIDs)", "Joint supplements (Glucosamine)", "Controlled exercise program"],
    'Pancreatitis': ["IV fluids and NPO (nothing by mouth)", "Pain management", "Low-fat diet after recovery"],
    'Listeriosis': ["High-dose Penicillin or Ampicillin", "Supportive care", "Isolation and biosecurity"],
    'Blackleg': ["High-dose Penicillin", "Vaccinate remaining herd", "Remove from contaminated pasture"],
    'Rabies': ["🚨 REPORT IMMEDIATELY to authorities", "Quarantine — extreme zoonotic risk", "No treatment — prevention only (vaccination)"],
    'Mange': ["Ivermectin or Selamectin", "Medicated baths", "Treat all in-contact animals"],
    'Dermatitis': ["Topical antimicrobial therapy", "Identify and remove allergen", "Antihistamines or corticosteroids"],
    'Itching': ["Antihistamines or corticosteroids", "Medicated shampoo", "Flea/tick prevention check"],
    'Skin': ["Dermatological examination", "Skin scraping/biopsy", "Topical or systemic treatment based on cause"],
    'Seizure': ["Anticonvulsant therapy (Phenobarbital)", "Monitor for cluster seizures", "Blood work to identify cause"],
    'Blindness': ["Ophthalmologic examination", "Treat underlying cause", "Environmental adaptation for safety"],
}


def get_recommended_treatments_from_differentials(disease_names, severity, urgency):
    """
    reuneste recomandarile potrivite diagnosticelor diferentiale si nivelului de urgenta

    @param disease_names diagnosticele pentru care se cauta recomandari
    @param severity severitatea estimata de model pentru cazul analizat
    @param urgency urgenta calculata pe baza diagnosticului si severitatii
    @return lista recomandarilor afisate utilizatorului, fara dubluri
    """
    GENERIC_DISEASES = {'Internal Parasites', 'Viral Infection (Unspecified)', 'Malnutrition'}

    treatments = []
    seen = set()

    def add_treatments_for(disease):
        """
        adauga recomandarile cunoscute pentru diagnosticul indicat, fara duplicate

        @param disease diagnosticul pentru care se cauta recomandari locale
        @return true daca au fost gasite recomandari pentru diagnostic, altfel false
        """
        for keyword, tx_list in DISEASE_TREATMENTS.items():
            if keyword.lower() in disease.lower():
                for tx in tx_list:
                    if tx not in seen:
                        treatments.append(tx)
                        seen.add(tx)
                return True
        return False


    for disease in disease_names[:5]:
        if disease not in GENERIC_DISEASES:
            add_treatments_for(disease)


    if len(treatments) < 3:
        for disease in disease_names[:3]:
            if disease in GENERIC_DISEASES:
                add_treatments_for(disease)


    if severity in ["Critical", "Severe"]:
        urgent_tx = "⚠️ IMMEDIATE veterinary attention required"
        if urgent_tx not in seen:
            treatments.insert(0, urgent_tx)
            seen.add(urgent_tx)
        hosp_tx = "Hospitalization recommended"
        if hosp_tx not in seen:
            treatments.append(hosp_tx)

    if urgency in {"High", "Critical"}:
        emerg_tx = "Emergency veterinary evaluation recommended"
        if emerg_tx not in seen:
            treatments.insert(0, emerg_tx)


    if not treatments:
        treatments = [
            "Veterinary examination recommended",
            "Symptomatic treatment",
            "Monitor condition closely"
        ]

    return treatments[:6]


def build_diagnostic_notes(disease, probability, severity, urgency):
    """
    compune explicatiile si avertismentele afisate langa diagnostic

    @param disease diagnosticul principal pentru care se construiesc notele
    @param probability nivelul de probabilitate estimat pentru diagnostic
    @param severity nivelul de severitate intors de model
    @param urgency nivelul de urgenta calculat pentru caz
    @return textul explicativ afisat impreuna cu rezultatul predictiei
    """
    notes = []


    if probability == "HIGH":
        notes.append("High confidence diagnosis based on symptom analysis.")
    elif probability == "MEDIUM":
        notes.append("Moderate confidence - additional diagnostics may be needed.")
    else:
        notes.append("Low confidence - differential diagnosis recommended.")


    if severity in ["Critical", "Severe"]:
        notes.append(f"⚠️ {severity} condition requiring immediate attention.")


    if urgency == "Critical":
        notes.append("Critical case - immediate veterinary intervention required.")
    elif urgency == "High":
        notes.append("High priority case - prompt veterinary consultation is recommended.")

    return " ".join(notes) if notes else "Veterinary examination recommended for accurate diagnosis."


@app.route('/api/health', methods=['GET'])
def health_check():
    """
    verifica daca serviciul Flask din ml_api.py functioneaza si daca modelele sunt pregatite

    @return raspuns JSON cu starea serviciului si disponibilitatea modelelor incarcate
    """
    return jsonify({
        "status": "healthy",
        "models_loaded": MODELS_LOADED,
        "timestamp": datetime.now().isoformat()
    })


@app.route('/api/models/info', methods=['GET'])
def model_info():
    """
    arata informatiile publice despre modelul incarcat si tipurile de rezultate pe care le poate trimite

    @return raspuns JSON cu metadatele modelului, clasele de diagnostic si nivelurile folosite in predictii
    """
    if not MODELS_LOADED:
        return jsonify({"error": "Models not loaded"}), 500

    return jsonify({
        "status": "ready",
        "metadata": homefocus_metadata,
        "diagnosis_classes": int(len(homefocus_diagnosis_model.named_steps["clf"].classes_)),
        "severity_levels": homefocus_severity_model.named_steps["clf"].classes_.tolist(),
        "probability_levels": ["HIGH", "MEDIUM", "LOW", "VERY LOW"],
        "urgency_levels": ["Low", "Medium", "High", "Critical"]
    })


@app.route('/api/predict', methods=['POST'])
def predict():
    """
    ruleaza predictia pentru datele trimise catre endpoint-ul Flask

    @return raspuns JSON cu diagnosticul estimat, severitatea, urgenta si recomandarile pentru utilizator
    """
    if not MODELS_LOADED:
        return jsonify({"error": "ML models not loaded"}), 500

    try:

        data = request.get_json()

        if not data or 'symptoms' not in data:
            return jsonify({"error": "Missing 'symptoms' field in request"}), 400

        symptoms_text = data.get('symptoms', '')
        species = data.get('species', 'Unknown')
        age = data.get('age')
        temperature = data.get('temperature')
        additional_info = data.get('additionalInfo', '')


        if isinstance(symptoms_text, list):
            symptoms_text = ', '.join(str(s) for s in symptoms_text if s)
        if not symptoms_text or not str(symptoms_text).strip():
            return jsonify({"error": "symptoms cannot be empty"}), 400


        full_symptoms = symptoms_text
        if temperature and temperature > 39.5:
            full_symptoms += ", Fever"
        if additional_info:
            full_symptoms += ", " + additional_info

        logger.info("Prediction request received")

        homefocus_result = predict_homefocus(species, age, full_symptoms, [])
        if not homefocus_result:
            return jsonify({"error": "Prediction confidence too low"}), 422

        disease = homefocus_result['disease']
        confidence_score = homefocus_result['confidence']
        severity = homefocus_result['severity']
        probability = homefocus_result['probability_level']
        urgency = homefocus_result['urgency']
        possible_conditions_override = homefocus_result['possible_conditions']
        ai_model_version = homefocus_result['version']

        logger.info("Prediction completed successfully")


        response = map_to_java_response(
            disease=disease,
            probability=probability,
            severity=severity,
            urgency=urgency,
            confidence=round(confidence_score, 2),
            possible_conditions_override=possible_conditions_override,
            ai_model_version=ai_model_version,
        )

        return jsonify(response)

    except Exception as e:
        logger.exception("Prediction failed: %s", e)
        return jsonify({"error": f"Prediction failed: {str(e)}"}), 500


if __name__ == '__main__':
    logger.info("Veterinary diagnosis API starting on port 5000")


    app.run(
        host='0.0.0.0',
        port=5000,
        debug=False,
        threaded=True
    )
