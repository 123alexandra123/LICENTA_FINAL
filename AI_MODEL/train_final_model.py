"""antreneaza si evalueaza modelele folosite pentru diagnostic, severitate si categorie clinica"""

import argparse
import json
import os
from datetime import datetime
from pathlib import Path
import warnings

import joblib
import numpy as np
import pandas as pd
from sklearn.compose import ColumnTransformer
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.linear_model import LogisticRegression, RidgeClassifier
from sklearn.svm import LinearSVC
from sklearn.ensemble import RandomForestClassifier, GradientBoostingClassifier, VotingClassifier, StackingClassifier
from sklearn.calibration import CalibratedClassifierCV
from sklearn.metrics import accuracy_score, balanced_accuracy_score, classification_report, f1_score, top_k_accuracy_score
from sklearn.model_selection import cross_val_score, StratifiedKFold, train_test_split
from sklearn.pipeline import Pipeline
from sklearn.preprocessing import OneHotEncoder, StandardScaler
import xgboost as xgb

warnings.filterwarnings('ignore')


BASE_DIR = Path(__file__).resolve().parent
DEFAULT_DATASET_PATH = BASE_DIR / "dataset" / "final_dataset.csv"
DEFAULT_OUTPUT_DIR = BASE_DIR / "models_final_training"


REQUIRED_COLUMNS = [
    "animal_species", "animal_breed", "age", "gender",
    "symptom1", "symptom2", "symptom3", "symptom4", "symptom5",
    "duration_of_symptoms", "severity_level", "final_diagnosis",
]

DIAGNOSIS_PREFIXES = [
    "small animal", "farm animal", "multi-species", "companion",
    "backyard", "canine", "feline", "lagomorph", "equine",
    "bovine", "caprine", "ovine", "swine", "poultry", "avian", "ruminant",
]

SPECIES_ALLOWED_PREFIXES = {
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


def diagnosis_prefix(label):
    """
    extrage categoria de specie aflata la inceputul etichetei de diagnostic

    @param label eticheta completa a diagnosticului
    @return prefixul de specie gasit in eticheta
    """
    txt = str(label).strip().lower()
    for p in DIAGNOSIS_PREFIXES:
        if txt.startswith(p + " ") or txt == p:
            return p
    return "multi-species"


class SpeciesConstrainedDiagnosisModel:
    """impacheteaza modelul de diagnostic si exclude clasele incompatibile cu specia"""

    def __init__(self, base_model, class_prefixes, species_allowed_prefixes):
        """
        salveaza modelul de baza si regulile care impiedica alegerea unui diagnostic nepotrivit pentru specia animalului

        @param base_model modelul antrenat care produce scorurile initiale
        @param class_prefixes prefixele asociate claselor de diagnostic
        @param species_allowed_prefixes prefixele de diagnostic permise pentru fiecare specie
        """
        self.base_model = base_model
        self.class_prefixes = class_prefixes
        self.species_allowed_prefixes = species_allowed_prefixes
        self.classes_ = base_model.named_steps["clf"].classes_

    def _raw_scores(self, X):
        """
        obtine scorurile brute produse de modelul de baza

        @param X datele pentru care se calculeaza predictiile
        @return scorurile sau probabilitatile inainte de aplicarea regulilor de specie
        """
        if hasattr(self.base_model, "predict_proba"):
            return self.base_model.predict_proba(X)
        if hasattr(self.base_model, "decision_function"):
            return self.base_model.decision_function(X)
        raise ValueError("Base model has neither predict_proba nor decision_function")

    def _apply_species_constraints(self, X, scores):
        """
        aplica regulile de specie peste scorurile calculate de model

        @param X datele de intrare, din care se citeste specia animalului
        @param scores scorurile brute calculate pentru clasele de diagnostic
        @return scorurile ajustate, cu diagnosticele incompatibile penalizate
        """
        scores = np.array(scores, copy=True)
        for i in range(len(X)):
            sp = str(X.iloc[i]["animal_species"]).strip().lower()
            allowed = self.species_allowed_prefixes.get(sp, {"multi-species"})
            mask = np.array([self.class_prefixes.get(str(c), diagnosis_prefix(c)) in allowed for c in self.classes_])
            if not np.any(mask):
                continue
            scores[i, ~mask] = -1e12
        return scores

    def predict(self, X):
        """
        ruleaza predictia dupa aplicarea restrictiilor de specie

        @param X datele pentru care se estimeaza diagnosticul
        @return diagnosticul ales pentru fiecare rand de date
        """
        constrained = self._apply_species_constraints(X, self._raw_scores(X))
        idx = np.argmax(constrained, axis=1)
        return self.classes_[idx]

    def predict_proba(self, X):
        """
        intoarce probabilitatile dupa aplicarea restrictiilor de specie

        @param X datele pentru care se calculeaza probabilitatile
        @return probabilitatile finale pentru clasele de diagnostic
        """
        constrained = self._apply_species_constraints(X, self._raw_scores(X))
        shifted = constrained - constrained.max(axis=1, keepdims=True)
        exp_scores = np.exp(shifted)
        denom = exp_scores.sum(axis=1, keepdims=True)
        denom[denom == 0.0] = 1.0
        return exp_scores / denom


def parse_duration_to_days(value):
    """
    transforma durata descrisa in date intr-un numar comparabil de zile

    @param value durata in format text sau numeric
    @return durata exprimata in zile
    """
    if pd.isna(value):
        return 0.0
    txt = str(value).strip().lower()
    parts = txt.split()
    if not parts:
        return 0.0
    try:
        amount = float(parts[0])
    except ValueError:
        return 0.0
    unit = parts[1] if len(parts) > 1 else "days"
    if "day" in unit:
        return amount
    if "week" in unit:
        return amount * 7.0
    if "month" in unit:
        return amount * 30.0
    return amount


def infer_disease_category(diagnosis):
    """
    deduce categoria clinica generala din denumirea diagnosticului

    @param diagnosis denumirea diagnosticului
    @return categoria clinica estimata pentru diagnostic
    """
    d = str(diagnosis).lower()
    if any(k in d for k in ["pneumonia", "respir", "cough", "bronch"]):
        return "respiratory"
    if any(k in d for k in ["gastro", "enter", "diarr", "vomit", "parasitosis", "hookworm", "tapeworm", "roundworm", "giard"]):
        return "gastrointestinal"
    if any(k in d for k in ["dermat", "ringworm", "skin", "atopic", "allergic"]):
        return "dermatological"
    if any(k in d for k in ["urinary", "cyst", "kidney"]):
        return "urinary"
    if any(k in d for k in ["diabetes", "endocrine", "metabolic"]):
        return "metabolic"
    if any(k in d for k in ["viral", "bacterial", "infect", "fungal", "parasitic"]):
        return "infectious"
    return "other"


def prepare_dataframe(df):
    """
    curata datele si le reorganizeaza intr-o forma mai usor de folosit de model la antrenare

    @param df tabelul initial citit din setul de date
    @return tabelul pregatit pentru antrenare, cu valori curatate si coloane utile modelului
    """
    df = df.copy()
    for col in ["animal_species", "animal_breed", "gender", "symptom1", "symptom2", "symptom3", "symptom4", "symptom5"]:
        df[col] = df[col].fillna("").astype(str).str.strip().str.lower()
    df["age"] = pd.to_numeric(df["age"], errors="coerce").fillna(df["age"].median())
    df["duration_days"] = df["duration_of_symptoms"].apply(parse_duration_to_days)
    df["symptoms_text"] = (
        df[["symptom1", "symptom2", "symptom3", "symptom4", "symptom5"]]
        .astype(str)
        .agg(" ".join, axis=1)
        .str.replace("\\s+", " ", regex=True)
        .str.strip()
    )
    df["disease_category"] = df["final_diagnosis"].apply(infer_disease_category)
    return df


def build_preprocessor(max_features=5000, ngram_max=2):
    """
    pregateste datele text si numerice intr-un format pe care modelul il poate folosi

    @param max_features numarul maxim de caracteristici text pastrate
    @param ngram_max dimensiunea maxima a grupurilor de cuvinte folosite de vectorizare
    @return transformatorul care pregateste coloanele text si numerice pentru clasificatori
    """
    return ColumnTransformer(
        transformers=[
            (
                "categorical",
                OneHotEncoder(handle_unknown="ignore", sparse_output=False),
                ["animal_species", "animal_breed", "gender"],
            ),
            (
                "numeric",
                StandardScaler(with_mean=False),
                ["age", "duration_days"],
            ),
            (
                "symptoms",
                TfidfVectorizer(max_features=max_features, ngram_range=(1, ngram_max)),
                "symptoms_text",
            ),
        ],
        verbose=0,
    )


def build_diagnosis_ensemble(preprocessor):
    """
    construieste ansamblul de clasificatori pentru diagnostic (LogisticRegression, LinearSVC, RidgeClassifier si XGBClassifier)

    @param preprocessor transformatorul care pregateste datele inainte de clasificare
    @return pipeline-ul folosit pentru predictia diagnosticului
    """
    base_estimators = [
        ("lr", LogisticRegression(solver='saga', max_iter=5000, class_weight='balanced', C=1.0, n_jobs=-1)),
        ("lsvc", CalibratedClassifierCV(LinearSVC(dual='auto', C=2.0, class_weight='balanced', max_iter=5000), cv=3)),
        ("ridge", RidgeClassifier(alpha=1.0, class_weight='balanced')),
        ("xgb", xgb.XGBClassifier(n_estimators=200, max_depth=8, learning_rate=0.1, n_jobs=-1, verbosity=0)),
    ]

    meta_classifier = LogisticRegression(solver='lbfgs', max_iter=2000, class_weight='balanced', n_jobs=-1)

    stacking = StackingClassifier(
        estimators=base_estimators,
        final_estimator=meta_classifier,
        cv=3,
        n_jobs=-1,
        verbose=0
    )

    return Pipeline([("preprocessor", preprocessor), ("clf", stacking)])


def build_severity_ensemble(preprocessor):
    """
    construieste ansamblul de clasificatori pentru severitate (LogisticRegression, LinearSVC, GradientBoostingClassifier si XGBClassifier)

    @param preprocessor transformatorul care pregateste datele inainte de clasificare
    @return pipeline-ul folosit pentru predictia severitatii
    """
    base_estimators = [
        ("lr", LogisticRegression(solver='saga', max_iter=5000, class_weight='balanced', C=0.8, n_jobs=-1)),
        ("lsvc", CalibratedClassifierCV(LinearSVC(dual='auto', C=1.5, class_weight='balanced', max_iter=5000), cv=3)),
        ("gb", GradientBoostingClassifier(n_estimators=150, max_depth=6, learning_rate=0.1, subsample=0.8)),
        ("xgb", xgb.XGBClassifier(n_estimators=150, max_depth=6, learning_rate=0.1, n_jobs=-1, verbosity=0)),
    ]

    meta_classifier = LogisticRegression(solver='lbfgs', max_iter=1500, class_weight='balanced', n_jobs=-1)

    stacking = StackingClassifier(
        estimators=base_estimators,
        final_estimator=meta_classifier,
        cv=3,
        n_jobs=-1,
        verbose=0
    )

    return Pipeline([("preprocessor", preprocessor), ("clf", stacking)])


def build_category_ensemble(preprocessor):
    """
    construieste ansamblul de clasificatori pentru categoria bolii (LogisticRegression, RandomForestClassifier si XGBClassifier)

    @param preprocessor transformatorul care pregateste datele inainte de clasificare
    @return pipeline-ul folosit pentru predictia categoriei clinice
    """
    base_estimators = [
        ("lr", LogisticRegression(solver='saga', max_iter=3000, C=0.5, n_jobs=-1)),
        ("rf", RandomForestClassifier(n_estimators=100, max_depth=12, n_jobs=-1)),
        ("xgb", xgb.XGBClassifier(n_estimators=100, max_depth=7, learning_rate=0.15, n_jobs=-1, verbosity=0)),
    ]

    meta_classifier = LogisticRegression(solver='lbfgs', max_iter=1000, n_jobs=-1)

    stacking = StackingClassifier(
        estimators=base_estimators,
        final_estimator=meta_classifier,
        cv=3,
        n_jobs=-1,
        verbose=0
    )

    return Pipeline([("preprocessor", preprocessor), ("clf", stacking)])


def score_top3(y_true, y_pred_proba, labels):
    """
    calculeaza proportia cazurilor in care raspunsul corect apare in primele trei predictii

    @param y_true raspunsurile corecte din setul de evaluare
    @param y_pred_proba probabilitatile calculate de model pentru fiecare clasa
    @param labels etichetele claselor in aceeasi ordine cu probabilitatile
    @return scorul top 3 pentru predictiile modelului
    """
    k = min(3, len(labels) - 1)
    if k <= 0:
        return accuracy_score(y_true, np.argmax(y_pred_proba, axis=1))
    try:
        return top_k_accuracy_score(y_true, y_pred_proba, k=k, labels=labels)
    except Exception:
        return 0.0


def train_model(X_train, y_train, X_val, y_val, pipeline_builder, task_name, seed=42):
    """
    antreneaza variantele modelului si o pastreaza pe cea cu rezultatele cele mai bune

    @param X_train datele folosite pentru antrenare
    @param y_train etichetele corecte pentru datele de antrenare
    @param X_val datele folosite pentru validare
    @param y_val etichetele corecte pentru datele de validare
    @param pipeline_builder functia care construieste pipeline-ul de model
    @param task_name numele sarcinii antrenate, folosit in afisari si rezultate
    @param seed valoarea folosita pentru rezultate reproductibile
    @return modelul antrenat si informatiile de evaluare obtinute pe validare
    """
    print(f"\n  Preparing pipeline for {task_name}...", end="", flush=True)
    pipeline = pipeline_builder()
    print(" DONE")

    print(f"  Training {task_name} model (this may take a while)...", end="", flush=True)
    pipeline.fit(X_train, y_train)
    print(" DONE")

    y_pred = pipeline.predict(X_val)
    y_proba = pipeline.named_steps["clf"].predict_proba(pipeline.named_steps["preprocessor"].transform(X_val)) if hasattr(pipeline.named_steps["clf"], "predict_proba") else None

    acc = accuracy_score(y_val, y_pred)
    bal = balanced_accuracy_score(y_val, y_pred)
    macro_f1 = f1_score(y_val, y_pred, average="macro")
    top3 = score_top3(y_val, y_proba, pipeline.named_steps["clf"].classes_) if y_proba is not None else acc

    report = classification_report(y_val, y_pred, output_dict=True, zero_division=0)

    return pipeline, {
        "accuracy": acc,
        "balanced_accuracy": bal,
        "macro_f1": macro_f1,
        "top3_accuracy": top3,
        "report": report,
        "train_size": len(X_train),
        "val_size": len(X_val),
    }


def evaluate_trained_model(model, X_eval, y_eval):
    """
    calculeaza indicatorii de calitate pentru modelul deja antrenat

    @param model modelul care trebuie evaluat
    @param X_eval datele folosite pentru evaluare
    @param y_eval etichetele corecte pentru datele de evaluare
    @return dictionarul cu indicatorii de calitate calculati
    """
    y_pred = model.predict(X_eval)
    y_proba = None
    if hasattr(model, "predict_proba"):
        y_proba = model.predict_proba(X_eval)

    acc = accuracy_score(y_eval, y_pred)
    bal = balanced_accuracy_score(y_eval, y_pred)
    macro_f1 = f1_score(y_eval, y_pred, average="macro")
    report = classification_report(y_eval, y_pred, output_dict=True, zero_division=0)
    metrics = {
        "accuracy": float(acc),
        "balanced_accuracy": float(bal),
        "macro_f1": float(macro_f1),
        "report": report,
        "eval_size": int(len(X_eval)),
    }
    if y_proba is not None:
        labels = getattr(model, "classes_", None)
        if labels is not None:
            metrics["top3_accuracy"] = float(score_top3(y_eval, y_proba, labels))
    else:
        metrics["top3_accuracy"] = float(acc)
    return metrics


def main():
    """porneste antrenarea modelelor cand fisierul este rulat direct"""
    parser = argparse.ArgumentParser(description='Train Final AI Model')
    parser.add_argument('--dataset', type=str, default=str(DEFAULT_DATASET_PATH),
                        help='Dataset path')
    parser.add_argument('--out-dir', type=str, default=str(DEFAULT_OUTPUT_DIR),
                        help='Output directory')
    parser.add_argument('--seed', type=int, default=42, help='Random seed')
    parser.add_argument('--sample', type=int, default=0, help='Optional row sample for faster experiments')

    args = parser.parse_args()
    dataset_path = Path(args.dataset)
    if not dataset_path.is_absolute():
        dataset_path = BASE_DIR / dataset_path
    out_dir = Path(args.out_dir)
    if not out_dir.is_absolute():
        out_dir = BASE_DIR / out_dir
    args.dataset = str(dataset_path)
    args.out_dir = str(out_dir)

    print("\n" + "="*80)
    print("FINAL AI MODEL - ADVANCED ENSEMBLE TRAINING")
    print("="*80 + "\n")


    os.makedirs(args.out_dir, exist_ok=True)


    print(f"Loading dataset from: {args.dataset}")
    df = pd.read_csv(args.dataset)
    print(f"Loaded {len(df)} samples\n")


    missing = [c for c in REQUIRED_COLUMNS if c not in df.columns]
    if missing:
        print(f"ERROR: Missing columns: {missing}")
        return

    if args.sample and 0 < args.sample < len(df):
        df = df.sample(n=args.sample, random_state=args.seed).reset_index(drop=True)
        print(f"Sampled down to {len(df)} rows for this run\n")


    print("Preparing dataframe...")
    df = prepare_dataframe(df)

    X = df[['animal_species', 'animal_breed', 'age', 'gender',
            'symptom1', 'symptom2', 'symptom3', 'symptom4', 'symptom5',
            'duration_days', 'symptoms_text']].copy()

    y_diagnosis = df['final_diagnosis'].values
    y_severity = df['severity_level'].values
    y_category = df['disease_category'].values

    print(f"Features shape: {X.shape}")
    print(f"Diagnosis classes: {len(np.unique(y_diagnosis))}")
    print(f"Severity classes: {len(np.unique(y_severity))}")
    print(f"Category classes: {len(np.unique(y_category))}\n")

    X_train, X_test, y_diag_train, y_diag_test, y_sev_train, y_sev_test, y_cat_train, y_cat_test = train_test_split(
        X,
        y_diagnosis,
        y_severity,
        y_category,
        test_size=0.2,
        random_state=args.seed,
        shuffle=True,
        stratify=y_diagnosis,
    )

    print(f"Train/Test split: {len(X_train)} / {len(X_test)}\n")


    preprocessor_diagnosis = build_preprocessor(max_features=5000, ngram_max=2)
    preprocessor_severity = build_preprocessor(max_features=3000, ngram_max=2)
    preprocessor_category = build_preprocessor(max_features=2000, ngram_max=2)


    print("="*80)
    print("TRAINING DIAGNOSIS MODEL (Multi-Ensemble with Stacking)")
    print("="*80)
    diagnosis_model, diagnosis_metrics = train_model(
        X_train, y_diag_train, X_test, y_diag_test,
        lambda: build_diagnosis_ensemble(preprocessor_diagnosis),
        "Diagnosis",
        args.seed
    )


    class_prefixes = {str(c): diagnosis_prefix(c) for c in diagnosis_model.named_steps["clf"].classes_}
    diagnosis_model = SpeciesConstrainedDiagnosisModel(
        diagnosis_model,
        class_prefixes,
        SPECIES_ALLOWED_PREFIXES
    )
    diagnosis_metrics = evaluate_trained_model(diagnosis_model, X_test, y_diag_test)
    diagnosis_metrics["train_size"] = len(X_train)
    diagnosis_metrics["val_size"] = len(X_test)

    print(f"  Diagnosis Accuracy: {diagnosis_metrics['accuracy']:.4f}")
    print(f"  Diagnosis Balanced: {diagnosis_metrics['balanced_accuracy']:.4f}")
    print(f"  Diagnosis Macro-F1: {diagnosis_metrics['macro_f1']:.4f}")
    print(f"  Diagnosis Top-3: {diagnosis_metrics['top3_accuracy']:.4f}")


    print("\n" + "="*80)
    print("TRAINING SEVERITY MODEL (Multi-Ensemble with Stacking)")
    print("="*80)
    severity_model, severity_metrics = train_model(
        X_train, y_sev_train, X_test, y_sev_test,
        lambda: build_severity_ensemble(preprocessor_severity),
        "Severity",
        args.seed
    )

    print(f"  Severity Accuracy: {severity_metrics['accuracy']:.4f}")
    print(f"  Severity Balanced: {severity_metrics['balanced_accuracy']:.4f}")
    print(f"  Severity Macro-F1: {severity_metrics['macro_f1']:.4f}")
    print(f"  Severity Top-3: {severity_metrics['top3_accuracy']:.4f}")


    print("\n" + "="*80)
    print("TRAINING CATEGORY MODEL (Multi-Ensemble with Stacking)")
    print("="*80)
    category_model, category_metrics = train_model(
        X_train, y_cat_train, X_test, y_cat_test,
        lambda: build_category_ensemble(preprocessor_category),
        "Category",
        args.seed
    )

    print(f"  Category Accuracy: {category_metrics['accuracy']:.4f}")
    print(f"  Category Balanced: {category_metrics['balanced_accuracy']:.4f}")
    print(f"  Category Macro-F1: {category_metrics['macro_f1']:.4f}")
    print(f"  Category Top-3: {category_metrics['top3_accuracy']:.4f}")


    print("\n" + "="*80)
    print("SAVING MODELS")
    print("="*80)

    joblib.dump(diagnosis_model, os.path.join(args.out_dir, 'diagnosis_model.pkl'), compress=3)
    print(f"  Saved: {args.out_dir}/diagnosis_model.pkl")

    joblib.dump(severity_model, os.path.join(args.out_dir, 'severity_model.pkl'), compress=3)
    print(f"  Saved: {args.out_dir}/severity_model.pkl")

    joblib.dump(category_model, os.path.join(args.out_dir, 'category_model.pkl'), compress=3)
    print(f"  Saved: {args.out_dir}/category_model.pkl")


    metrics_summary = {
        "timestamp": datetime.now().isoformat(),
        "dataset": args.dataset,
        "dataset_size": len(df),
        "train_size": len(X_train),
        "test_size": len(X_test),
        "diagnosis": {
            "accuracy": float(diagnosis_metrics['accuracy']),
            "balanced_accuracy": float(diagnosis_metrics['balanced_accuracy']),
            "macro_f1": float(diagnosis_metrics['macro_f1']),
            "top3_accuracy": float(diagnosis_metrics['top3_accuracy']),
            "classes": int(len(np.unique(y_diagnosis))),
        },
        "severity": {
            "accuracy": float(severity_metrics['accuracy']),
            "balanced_accuracy": float(severity_metrics['balanced_accuracy']),
            "macro_f1": float(severity_metrics['macro_f1']),
            "top3_accuracy": float(severity_metrics['top3_accuracy']),
            "classes": int(len(np.unique(y_severity))),
        },
        "category": {
            "accuracy": float(category_metrics['accuracy']),
            "balanced_accuracy": float(category_metrics['balanced_accuracy']),
            "macro_f1": float(category_metrics['macro_f1']),
            "top3_accuracy": float(category_metrics['top3_accuracy']),
            "classes": int(len(np.unique(y_category))),
        },
    }

    with open(os.path.join(args.out_dir, 'metrics_summary.json'), 'w') as f:
        json.dump(metrics_summary, f, indent=2)
    print(f"  Saved: {args.out_dir}/metrics_summary.json")


    with open(os.path.join(args.out_dir, 'diagnosis_report.json'), 'w') as f:
        json.dump(diagnosis_metrics['report'], f, indent=2)

    with open(os.path.join(args.out_dir, 'severity_report.json'), 'w') as f:
        json.dump(severity_metrics['report'], f, indent=2)

    with open(os.path.join(args.out_dir, 'category_report.json'), 'w') as f:
        json.dump(category_metrics['report'], f, indent=2)


    print("\n" + "="*80)
    print("TRAINING COMPLETE")
    print("="*80 + "\n")
    print(f"Output directory: {os.path.abspath(args.out_dir)}\n")
    print("FINAL METRICS:")
    print(
        f"  Diagnosis Top-1: {diagnosis_metrics['accuracy']:.4f} | "
        f"Balanced: {diagnosis_metrics['balanced_accuracy']:.4f} | "
        f"Macro-F1: {diagnosis_metrics['macro_f1']:.4f} | "
        f"Top-3: {diagnosis_metrics['top3_accuracy']:.4f}"
    )
    print(
        f"  Severity Top-1:  {severity_metrics['accuracy']:.4f} | "
        f"Balanced: {severity_metrics['balanced_accuracy']:.4f} | "
        f"Macro-F1: {severity_metrics['macro_f1']:.4f} | "
        f"Top-3: {severity_metrics['top3_accuracy']:.4f}"
    )
    print(
        f"  Category Top-1:  {category_metrics['accuracy']:.4f} | "
        f"Balanced: {category_metrics['balanced_accuracy']:.4f} | "
        f"Macro-F1: {category_metrics['macro_f1']:.4f} | "
        f"Top-3: {category_metrics['top3_accuracy']:.4f}\n"
    )


if __name__ == '__main__':
    main()
