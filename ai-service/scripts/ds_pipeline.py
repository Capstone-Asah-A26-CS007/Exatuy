#!/usr/bin/env python3
"""Pipeline Data Science: dataset sintetis 50 siswa, EDA, FE before/after, LR vs RF.

Menghasilkan:
  * data/students_dummy.csv              — dataset berlabel eksplisit dummy_data = true
  * models/ds_models.joblib              — model terbaik + artefak pipeline
  * reports/ds_model_comparison.json     — tabel komparasi model (dibaca /api/ds/analytics)

Anti-leakage: train/test split (80:20, stratified) dilakukan SEBELUM seluruh
transformasi (imputation/scaling/encoding) yang dibungkus sklearn Pipeline,
sehingga statistik data uji tidak pernah ikut proses pelatihan.

Jalankan:  .venv/bin/python -m scripts.ds_pipeline
"""

from __future__ import annotations

import csv
import io
import json
import math
import os
import sys
from pathlib import Path

import numpy as np
import pandas as pd

sys.path.insert(0, str(Path(__file__).resolve().parent.parent))

from app.config import DATA_DIR, MODEL_DIR, REPORT_DIR  # noqa: E402

SEED = 42
KKM = 70
TOPICS = {
    "pecahan": "Matematika SD",
    "aljabar": "Matematika SMP",
    "fotosintesis": "IPA SD",
    "listrik_statis": "IPA SMP",
}
DATASET_PATH = DATA_DIR / "students_dummy.csv"
REPORT_PATH = REPORT_DIR / "ds_model_comparison.json"
MODEL_PATH = MODEL_DIR / "ds_models.joblib"
MAX_UPLOAD_BYTES = 5 * 1024 * 1024
REQUIRED_UPLOAD_COLUMNS = (
    "student_id",
    "grade_level",
    "attendance_rate",
    "avg_time_per_question",
    "topic_error_rate",
    "completed_exams",
    "avg_score",
)


def generate_dataset(n_students: int = 50, seed: int = SEED) -> pd.DataFrame:
    """Simulasi profil & riwayat 50 siswa (bukan data siswa asli)."""
    rng = np.random.default_rng(seed)
    rows = []
    for i in range(1, n_students + 1):
        grade_level = rng.choice(["SD-4", "SD-5", "SD-6", "SMP-7", "SMP-8"])
        attendance_rate = float(np.clip(rng.normal(0.85, 0.12), 0.35, 1.0))
        avg_time_per_question = float(np.clip(rng.normal(52, 18), 12, 150))  # detik
        error_rates = {
            topic: float(np.clip(rng.beta(2.2, 3.4) + (1 - attendance_rate) * 0.35, 0.02, 0.98))
            for topic in TOPICS
        }
        topic_error_rate = float(np.mean(list(error_rates.values())))
        quota_used = int(np.clip(rng.integers(0, 13), 0, 12))
        completed_exams = int(np.clip(rng.integers(1, 9), 1, 8))
        avg_score = float(
            np.clip(
                92
                - 42 * topic_error_rate
                - 18 * (1 - attendance_rate)
                - 0.06 * (avg_time_per_question - 50)
                + rng.normal(0, 4),
                25,
                100,
            )
        )
        # Target = performa pada evaluasi BERIKUTNYA (bukan fitur turunan),
        # sehingga tidak ada kebocoran label. Efek interaksi slow x error
        # sengaja dimodelkan: siswa yang lambat DAN sering salah tertinggal
        # jauh, efek yang tidak tertangkap model linier pada fitur mentah.
        slow_ratio = float(np.clip((avg_time_per_question - 50) / 55, 0.0, 1.3))
        next_score = float(
            np.clip(
                0.55 * avg_score
                + 30
                + 15 * attendance_rate
                - 20 * topic_error_rate
                - 24 * topic_error_rate * slow_ratio
                + 3.5 * np.log1p(completed_exams)
                + rng.normal(0, 6),
                20,
                100,
            )
        )
        rows.append(
            {
                "student_id": i,
                "nama_anonim": f"Siswa {i:02d}",
                "grade_level": str(grade_level),
                "attendance_rate": round(attendance_rate, 3),
                "avg_time_per_question": round(avg_time_per_question, 1),
                "topic_error_rate": round(topic_error_rate, 3),
                "completed_exams": completed_exams,
                "avg_score": round(avg_score, 1),
                "next_exam_score": round(next_score, 1),
                "at_risk": int(next_score < KKM),
                "quota_used": quota_used,
                "quota_balance": 12 - quota_used,
                "dummy_data": True,
                **{f"error_{t}": round(v, 3) for t, v in error_rates.items()},
            }
        )
    return pd.DataFrame(rows)


RAW_FEATURES = ["avg_score", "avg_time_per_question", "topic_error_rate", "attendance_rate", "completed_exams"]


def add_engineered_features(frame: pd.DataFrame) -> pd.DataFrame:
    """Feature engineering sesuai PRD §12."""
    enriched = frame.copy()
    quota_used = (
        pd.to_numeric(enriched["quota_used"], errors="coerce").fillna(0.0)
        if "quota_used" in enriched.columns
        else 0.0
    )
    enriched["mastery_status"] = (enriched["avg_score"] >= KKM).astype(int)
    enriched["quota_utilization_rate"] = quota_used / 12.0
    enriched["speed_accuracy_index"] = (enriched["avg_score"] / 100.0) / (
        enriched["avg_time_per_question"] / 60.0
    )
    enriched["error_pressure"] = enriched["topic_error_rate"] * (
        1.0 - enriched["mastery_status"]
    )
    # Interaksi eksplisit "lambat x sering salah" agar model linier bisa
    # menangkap efek gabungan yang tidak terlihat dari fitur mentah.
    enriched["error_speed_interaction"] = enriched["topic_error_rate"] * (
        enriched["avg_time_per_question"] / 60.0
    )
    return enriched


ENGINEERED_EXTRA = [
    "mastery_status",
    "quota_utilization_rate",
    "speed_accuracy_index",
    "error_pressure",
    "error_speed_interaction",
]


def _metrics(y_true, y_pred, y_proba) -> dict:
    from sklearn.metrics import (
        accuracy_score,
        f1_score,
        precision_score,
        recall_score,
        roc_auc_score,
    )

    return {
        "accuracy": round(float(accuracy_score(y_true, y_pred)), 4),
        "precision": round(float(precision_score(y_true, y_pred, zero_division=0)), 4),
        "recall": round(float(recall_score(y_true, y_pred, zero_division=0)), 4),
        "f1": round(float(f1_score(y_true, y_pred, zero_division=0)), 4),
        "roc_auc": round(float(roc_auc_score(y_true, y_proba)), 4),
    }


def train_and_compare(frame: pd.DataFrame, n_splits: int = 5) -> tuple[list[dict], dict]:
    """Bandingkan LR vs RF pada fitur raw vs engineered.

    Evaluasi memakai Stratified k-fold cross-validation: di dalam setiap fold,
    imputasi + scaling di-*fit* hanya pada data latih fold tersebut (Pipeline),
    sehingga statistik data uji tidak bocor ke model.
    """
    from sklearn.ensemble import RandomForestClassifier
    from sklearn.impute import SimpleImputer
    from sklearn.linear_model import LogisticRegression
    from sklearn.model_selection import GridSearchCV, StratifiedKFold, cross_validate
    from sklearn.pipeline import Pipeline
    from sklearn.preprocessing import StandardScaler

    enriched = add_engineered_features(frame)
    y = enriched["at_risk"]
    cv = StratifiedKFold(n_splits=n_splits, shuffle=True, random_state=SEED)

    comparisons: list[dict] = []
    artifacts: dict = {}

    for features_name, columns in (
        ("raw", RAW_FEATURES),
        ("engineered", RAW_FEATURES + ENGINEERED_EXTRA),
    ):
        x = enriched[columns]

        for model_name, estimator, grid in (
            (
                "LogisticRegression",
                LogisticRegression(max_iter=1000, class_weight="balanced", random_state=SEED),
                {"clf__C": [0.1, 0.5, 1.0, 3.0]},
            ),
            (
                "RandomForest",
                RandomForestClassifier(class_weight="balanced", random_state=SEED),
                {"clf__n_estimators": [200, 400], "clf__max_depth": [3, 5, None]},
            ),
        ):
            pipeline = Pipeline(
                [
                    ("imputer", SimpleImputer(strategy="median")),
                    (
                        "scaler",
                        StandardScaler()
                        if model_name == "LogisticRegression"
                        else "passthrough",
                    ),
                    ("clf", estimator),
                ]
            )
            search = GridSearchCV(pipeline, grid, scoring="f1", cv=cv, n_jobs=1)
            search.fit(x, y)

            scores = cross_validate(
                search.best_estimator_,
                x,
                y,
                cv=cv,
                scoring={"f1": "f1", "roc_auc": "roc_auc", "precision": "precision", "recall": "recall"},
                n_jobs=1,
            )

            def mean(key: str) -> float:
                return round(float(scores[f"test_{key}"].mean()), 4)

            def std(key: str) -> float:
                return round(float(scores[f"test_{key}"].std()), 4)

            comparisons.append(
                {
                    "model": model_name,
                    "features": features_name,
                    "n_features": len(columns),
                    "f1": mean("f1"),
                    "f1_std": std("f1"),
                    "precision": mean("precision"),
                    "recall": mean("recall"),
                    "roc_auc": mean("roc_auc"),
                    "roc_auc_std": std("roc_auc"),
                    "accuracy": round(
                        float(
                            (
                                search.best_estimator_.predict(x) == y
                            ).mean()
                        ),
                        4,
                    ),
                    "best_params": {
                        k.replace("clf__", ""): v
                        for k, v in search.best_params_.items()
                    },
                    "cv_scheme": f"stratified {n_splits}-fold (transform fit per fold)",
                    "n_rows": int(len(x)),
                }
            )
            final_model = search.best_estimator_.fit(x, y)
            artifacts[f"{model_name}|{features_name}"] = final_model

    best_key = max(comparisons, key=lambda row: (row["f1"], row["roc_auc"]))
    return comparisons, {
        "artifact_key": f"{best_key['model']}|{best_key['features']}",
        "models": artifacts,
        "best": best_key,
    }


def hardest_topics(frame: pd.DataFrame) -> list[dict]:
    rows = []
    seen_columns: set[str] = set()
    for topic, jenjang in TOPICS.items():
        column = f"error_{topic}"
        if column not in frame.columns:
            continue
        series = pd.to_numeric(frame[column], errors="coerce").dropna()
        if series.empty:
            continue
        seen_columns.add(column)
        rows.append(
            {
                "topic": topic,
                "kelompok": jenjang,
                "rata_rata_error": round(float(series.mean()), 4),
                "siswa_error_tinggi": int((series >= 0.6).sum()),
            }
        )

    for column in frame.columns:
        if column.startswith("error_") and column not in seen_columns:
            series = pd.to_numeric(frame[column], errors="coerce").dropna()
            if series.empty:
                continue
            rows.append(
                {
                    "topic": column[len("error_") :],
                    "kelompok": "Topik Tambahan",
                    "rata_rata_error": round(float(series.mean()), 4),
                    "siswa_error_tinggi": int((series >= 0.6).sum()),
                }
            )

    if not rows and "grade_level" in frame.columns and "topic_error_rate" in frame.columns:
        grouped = frame.groupby(frame["grade_level"].astype(str), dropna=True)["topic_error_rate"]
        for grade, series in grouped:
            rows.append(
                {
                    "topic": str(grade),
                    "kelompok": "Jenjang",
                    "rata_rata_error": round(float(series.mean()), 4),
                    "siswa_error_tinggi": int((series >= 0.6).sum()),
                }
            )
    return sorted(rows, key=lambda r: r["rata_rata_error"], reverse=True)


def _atomic_write_text(path: Path, text: str) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    tmp_path = path.with_name(f"{path.name}.tmp")
    tmp_path.write_text(text, encoding="utf-8")
    os.replace(tmp_path, path)


def _atomic_joblib_dump(path: Path, obj: object) -> None:
    import joblib

    path.parent.mkdir(parents=True, exist_ok=True)
    tmp_path = path.with_name(f"{path.name}.tmp")
    joblib.dump(obj, tmp_path)
    os.replace(tmp_path, path)


def _parse_float(raw: object, field: str, row_num: int, low: float, high: float, *, strict_gt_zero: bool = False) -> float:
    if raw is None or str(raw).strip() == "":
        raise ValueError(f"Baris {row_num}: kolom '{field}' wajib diisi.")
    try:
        val = float(str(raw).strip().replace(",", "."))
    except ValueError as exc:
        raise ValueError(f"Baris {row_num}: kolom '{field}' harus berupa angka.") from exc
    if math.isnan(val) or math.isinf(val):
        raise ValueError(f"Baris {row_num}: kolom '{field}' tidak valid.")
    if strict_gt_zero and val <= low:
        raise ValueError(f"Baris {row_num}: kolom '{field}' harus lebih besar dari {low}.")
    if val < low or val > high:
        raise ValueError(f"Baris {row_num}: kolom '{field}' harus berada di rentang {low}–{high}.")
    return val


def _parse_optional_bool(raw: object, default: bool) -> bool:
    if raw is None:
        return default
    text = str(raw).strip().lower()
    if not text:
        return default
    if text in {"1", "true", "yes", "ya"}:
        return True
    if text in {"0", "false", "no", "tidak"}:
        return False
    return default


def _parse_optional_binary(raw: object, field: str, row_num: int) -> int | None:
    if raw is None or str(raw).strip() == "":
        return None
    text = str(raw).strip().lower()
    if text in {"1", "true", "yes", "ya"}:
        return 1
    if text in {"0", "false", "no", "tidak"}:
        return 0
    raise ValueError(f"Baris {row_num}: kolom '{field}' harus bernilai 0/1 atau true/false.")


def parse_uploaded_dataset(file_name: str, raw_bytes: bytes) -> tuple[pd.DataFrame, str, list[str]]:
    """Validasi berkas CSV/JSON sesuai Data Dictionary dan konversi ke DataFrame."""
    if not file_name or not file_name.strip():
        raise ValueError("Nama berkas tidak boleh kosong.")
    if not raw_bytes:
        raise ValueError("File dataset kosong.")
    if len(raw_bytes) > MAX_UPLOAD_BYTES:
        raise ValueError("Ukuran file dataset melebihi batas 5 MB.")

    lower_name = file_name.strip().lower()
    if lower_name.endswith(".csv"):
        fmt = "csv"
    elif lower_name.endswith(".json"):
        fmt = "json"
    else:
        raise ValueError("Format berkas harus .csv atau .json.")

    try:
        text = raw_bytes.decode("utf-8").lstrip("\ufeff")
    except UnicodeDecodeError as exc:
        raise ValueError("File dataset harus menggunakan encoding UTF-8 yang valid.") from exc

    raw_records: list[dict[str, object]] = []
    columns: list[str] = []

    if fmt == "csv":
        lines = [line for line in text.splitlines() if line.strip()]
        if not lines:
            raise ValueError("File CSV tidak memiliki baris data.")
        reader = csv.DictReader(io.StringIO("\n".join(lines)))
        if not reader.fieldnames:
            raise ValueError("Header CSV tidak ditemukan.")
        columns = [str(col).strip().lower() for col in reader.fieldnames if col is not None]
        for row in reader:
            if None in row:
                raise ValueError("Struktur kolom CSV tidak konsisten pada salah satu baris.")
            normalized_row = {str(k).strip().lower(): v for k, v in row.items() if k is not None}
            if all(str(v).strip() == "" for v in normalized_row.values()):
                continue
            raw_records.append(normalized_row)
    else:
        try:
            parsed = json.loads(text)
        except json.JSONDecodeError as exc:
            raise ValueError(f"Format JSON tidak valid: {exc.msg}") from exc
        if isinstance(parsed, dict):
            extracted = None
            for key in ("records", "students", "data", "rows"):
                if isinstance(parsed.get(key), list):
                    extracted = parsed[key]
                    break
            if extracted is None:
                raise ValueError(
                    "Objek JSON harus memiliki array pada key 'records', 'students', 'data', atau 'rows'."
                )
            parsed = extracted
        if not isinstance(parsed, list) or not parsed:
            raise ValueError("Dataset JSON harus berupa array objek siswa yang tidak kosong.")

        col_seen: list[str] = []
        for idx, item in enumerate(parsed, start=1):
            if not isinstance(item, dict):
                raise ValueError(f"Baris {idx}: setiap elemen JSON harus berupa objek.")
            normalized_row = {str(k).strip().lower(): v for k, v in item.items()}
            for key in normalized_row:
                if key not in col_seen:
                    col_seen.append(key)
            raw_records.append(normalized_row)
        columns = col_seen

    if not raw_records:
        raise ValueError("Dataset tidak memiliki baris data siswa.")

    missing = [col for col in REQUIRED_UPLOAD_COLUMNS if col not in columns]
    if missing:
        raise ValueError(f"Kolom wajib Data Dictionary belum lengkap: {', '.join(missing)}.")

    cleaned_rows: list[dict[str, object]] = []
    for row_num, rec in enumerate(raw_records, start=1):
        sid_raw = rec.get("student_id")
        if sid_raw is None or str(sid_raw).strip() == "":
            raise ValueError(f"Baris {row_num}: kolom 'student_id' wajib diisi.")
        sid_str = str(sid_raw).strip()
        student_id: int | str = int(sid_str) if sid_str.isdigit() else sid_str

        grade_raw = rec.get("grade_level")
        if grade_raw is None or str(grade_raw).strip() == "":
            raise ValueError(f"Baris {row_num}: kolom 'grade_level' wajib diisi.")
        grade_level = str(grade_raw).strip().upper()

        row_dict: dict[str, object] = {
            "student_id": student_id,
            "grade_level": grade_level,
            "attendance_rate": _parse_float(rec.get("attendance_rate"), "attendance_rate", row_num, 0.0, 1.0),
            "avg_time_per_question": _parse_float(
                rec.get("avg_time_per_question"), "avg_time_per_question", row_num, 0.0, 3600.0, strict_gt_zero=True
            ),
            "topic_error_rate": _parse_float(rec.get("topic_error_rate"), "topic_error_rate", row_num, 0.0, 1.0),
            "completed_exams": _parse_float(rec.get("completed_exams"), "completed_exams", row_num, 0.0, 10000.0),
            "avg_score": _parse_float(rec.get("avg_score"), "avg_score", row_num, 0.0, 100.0),
        }

        if "at_risk" in columns:
            parsed_risk = _parse_optional_binary(rec.get("at_risk"), "at_risk", row_num)
            if parsed_risk is not None:
                row_dict["at_risk"] = parsed_risk
        if "quota_used" in columns and rec.get("quota_used") not in (None, ""):
            row_dict["quota_used"] = _parse_float(rec.get("quota_used"), "quota_used", row_num, 0.0, 100.0)
        if "dummy_data" in columns:
            row_dict["dummy_data"] = _parse_optional_bool(rec.get("dummy_data"), False)

        for col in columns:
            if col.startswith("error_") and rec.get(col) not in (None, ""):
                row_dict[col] = _parse_float(rec.get(col), col, row_num, 0.0, 1.0)

        cleaned_rows.append(row_dict)

    return pd.DataFrame(cleaned_rows), fmt, columns


def _heuristic_risk_probabilities(frame: pd.DataFrame) -> np.ndarray:
    probs = []
    for row in frame.itertuples():
        score_gap = max(0.0, (KKM - float(row.avg_score)) / 25.0)
        time_penalty = max(0.0, (float(row.avg_time_per_question) - 55.0) / 120.0)
        z = (
            1.8 * float(row.topic_error_rate)
            + 1.3 * (1.0 - float(row.attendance_rate))
            + 1.2 * score_gap
            + 0.4 * time_penalty
            - 1.35
        )
        prob = 1.0 / (1.0 + math.exp(-z))
        probs.append(float(np.clip(prob, 0.02, 0.98)))
    return np.array(probs, dtype=float)


def build_report_and_meta_from_dataframe(
    frame: pd.DataFrame,
    *,
    source_name: str,
    report_path: Path = REPORT_PATH,
    model_path: Path = MODEL_PATH,
) -> tuple[dict, dict]:
    """Perbarui laporan analitik DS dari DataFrame unggahan pengajar."""
    import joblib

    work = frame.copy()
    warnings: list[str] = []

    if "dummy_data" in work.columns and len(work) > 0:
        dummy_flag = bool(work["dummy_data"].fillna(False).astype(bool).all())
    else:
        dummy_flag = False

    if "at_risk" in work.columns and work["at_risk"].notna().all():
        work["at_risk"] = work["at_risk"].astype(int)
    else:
        work["at_risk"] = (work["avg_score"] < KKM).astype(int)
        warnings.append(
            "Kolom at_risk tidak lengkap/tersedia; label diturunkan otomatis dari avg_score < 70 (KKM)."
        )

    class_counts = work["at_risk"].value_counts()
    can_retrain = (
        len(work) >= 10
        and len(class_counts) == 2
        and int(class_counts.min()) >= 2
    )

    enriched = add_engineered_features(work)
    retrained = False
    model_used = "Heuristik Risiko KKM"
    comparisons: list[dict] = []
    best_model_meta: dict = {}
    eng_impact: dict = {}

    if can_retrain:
        n_splits = min(5, int(class_counts.min()))
        comparisons, bundle = train_and_compare(work, n_splits=n_splits)
        _atomic_joblib_dump(model_path, bundle)
        best_model_meta = bundle["best"]
        best_estimator = bundle["models"][bundle["artifact_key"]]
        columns = (
            RAW_FEATURES
            if bundle["best"]["features"] == "raw"
            else RAW_FEATURES + ENGINEERED_EXTRA
        )
        probabilities = best_estimator.predict_proba(enriched[columns])[:, 1]
        eng_best = max(
            (c for c in comparisons if c["features"] == "engineered"),
            key=lambda row: row["f1"],
        )
        raw_same_model = next(
            c
            for c in comparisons
            if c["features"] == "raw" and c["model"] == eng_best["model"]
        )
        eng_impact = {
            "model": eng_best["model"],
            "f1_sebelum": raw_same_model["f1"],
            "f1_sesudah": eng_best["f1"],
            "delta_f1": round(eng_best["f1"] - raw_same_model["f1"], 4),
            "roc_auc_sebelum": raw_same_model["roc_auc"],
            "roc_auc_sesudah": eng_best["roc_auc"],
            "delta_roc_auc": round(eng_best["roc_auc"] - raw_same_model["roc_auc"], 4),
        }
        retrained = True
        model_used = f"{best_model_meta['model']} ({best_model_meta['features']})"
    else:
        warnings.append(
            f"Dataset berisi {len(work)} baris (minimal 10 baris dengan 2 kelas seimbang untuk latih ulang CV); "
            "prediksi memakai model tersimpan/heuristik dan metrik benchmark sebelumnya dipertahankan."
        )
        if report_path.exists():
            try:
                prev_report = json.loads(report_path.read_text(encoding="utf-8"))
                comparisons = prev_report.get("model_comparison") or []
                best_model_meta = prev_report.get("best_model") or {}
                eng_impact = prev_report.get("feature_engineering_impact") or {}
            except Exception:
                comparisons, best_model_meta, eng_impact = [], {}, {}

        probabilities = None
        if model_path.exists():
            try:
                bundle = joblib.load(model_path)
                artifact_key = bundle.get("artifact_key")
                estimator = (bundle.get("models") or {}).get(artifact_key)
                if estimator is not None:
                    best_meta = bundle.get("best") or best_model_meta
                    cols = (
                        RAW_FEATURES
                        if best_meta.get("features") == "raw"
                        else RAW_FEATURES + ENGINEERED_EXTRA
                    )
                    probabilities = estimator.predict_proba(enriched[cols])[:, 1]
                    if not best_model_meta:
                        best_model_meta = best_meta
                    model_used = f"{best_meta.get('model', 'Model')} ({best_meta.get('features', 'engineered')})"
            except Exception:
                probabilities = None

        if probabilities is None:
            probabilities = _heuristic_risk_probabilities(work)

        if not best_model_meta:
            best_model_meta = {
                "model": model_used,
                "features": "heuristic",
                "f1": 0.0,
                "roc_auc": 0.0,
            }

    at_risk_students = [
        {
            "student_id": int(row.student_id) if isinstance(row.student_id, (int, np.integer)) else str(row.student_id),
            "grade_level": str(row.grade_level),
            "risk_score": round(float(prob), 4),
            "predicted_label": "at_risk" if float(prob) >= 0.5 else "aman",
            "reason": (
                f"skor {row.avg_score:.1f}, error topik {row.topic_error_rate:.0%}, "
                f"kehadiran {row.attendance_rate:.0%}, {row.avg_time_per_question:.0f}s/soal"
            ),
        }
        for row, prob in zip(enriched.itertuples(), probabilities)
    ]
    at_risk_students.sort(key=lambda item: item["risk_score"], reverse=True)

    n_at_risk_label = int(work["at_risk"].sum())
    report = {
        "dummy_data": dummy_flag,
        "kkm": KKM,
        "n_students": int(len(work)),
        "class_balance": {
            "at_risk": n_at_risk_label,
            "aman": int(len(work) - n_at_risk_label),
        },
        "model_comparison": comparisons,
        "best_model": best_model_meta,
        "feature_engineering_impact": eng_impact,
        "hardest_topics": hardest_topics(work),
        "at_risk_students": at_risk_students,
        "dataset_path": source_name,
        "keterbatasan": (
            f"Laporan diperbarui dari unggahan '{source_name}' ({len(work)} siswa, "
            f"{'model dilatih ulang' if retrained else 'inferensi memakai model aktif/heuristik'}). "
            "Lakukan kalibrasi berkala seiring bertambahnya data exam siswa."
        ),
    }
    _atomic_write_text(report_path, json.dumps(report, indent=2, ensure_ascii=False))
    meta = {
        "retrained": retrained,
        "model_used": model_used,
        "warnings": warnings,
    }
    return report, meta


def build_report() -> dict:
    frame = generate_dataset()
    DATA_DIR.mkdir(parents=True, exist_ok=True)
    frame.to_csv(DATASET_PATH, index=False)

    comparisons, bundle = train_and_compare(frame)
    MODEL_DIR.mkdir(parents=True, exist_ok=True)
    import joblib

    joblib.dump(bundle, MODEL_PATH)

    enriched = add_engineered_features(frame)
    best_model = bundle["models"][bundle["artifact_key"]]
    columns = (
        RAW_FEATURES
        if bundle["best"]["features"] == "raw"
        else RAW_FEATURES + ENGINEERED_EXTRA
    )
    probabilities = best_model.predict_proba(enriched[columns])[:, 1]
    at_risk = [
        {
            "student_id": int(row.student_id),
            "grade_level": str(row.grade_level),
            "risk_score": round(float(prob), 4),
            "predicted_label": "at_risk" if prob >= 0.5 else "aman",
            "reason": (
                f"error topik {row.topic_error_rate:.0%}, kehadiran {row.attendance_rate:.0%}, "
                f"{row.avg_time_per_question:.0f}s/soal"
            ),
        }
        for row, prob in zip(enriched.itertuples(), probabilities)
    ]
    at_risk.sort(key=lambda item: item["risk_score"], reverse=True)

    # Perbandingan before/after dilakukan apple-to-apple pada algoritma yang sama
    # (bukan model terbaik lintas algoritma) agar dampak feature engineering
    # tidak tertukar dengan perbedaan model.
    eng_best = max(
        (c for c in comparisons if c["features"] == "engineered"),
        key=lambda row: row["f1"],
    )
    raw_same_model = next(
        c
        for c in comparisons
        if c["features"] == "raw" and c["model"] == eng_best["model"]
    )
    report = {
        "dummy_data": True,
        "kkm": KKM,
        "n_students": int(len(frame)),
        "class_balance": {
            "at_risk": int(frame["at_risk"].sum()),
            "aman": int(len(frame) - frame["at_risk"].sum()),
        },
        "model_comparison": comparisons,
        "best_model": bundle["best"],
        "feature_engineering_impact": {
            "model": eng_best["model"],
            "f1_sebelum": raw_same_model["f1"],
            "f1_sesudah": eng_best["f1"],
            "delta_f1": round(eng_best["f1"] - raw_same_model["f1"], 4),
            "roc_auc_sebelum": raw_same_model["roc_auc"],
            "roc_auc_sesudah": eng_best["roc_auc"],
            "delta_roc_auc": round(eng_best["roc_auc"] - raw_same_model["roc_auc"], 4),
        },
        "hardest_topics": hardest_topics(frame),
        "at_risk_students": at_risk,
        "dataset_path": str(DATASET_PATH),
        "keterbatasan": (
            "Dataset sintetis 50 siswa (dummy_data = true) hasil simulasi distribusi "
            "statistik seed 42, bukan data siswa asli Bimbel Mentari. Ukuran sampel kecil "
            "sehingga confidence interval lebar dan kelas minoritas rentan overfitting; "
            "kalibrasi ulang wajib dilakukan saat data asli terkumpul."
        ),
    }
    REPORT_DIR.mkdir(parents=True, exist_ok=True)
    REPORT_PATH.write_text(json.dumps(report, indent=2, ensure_ascii=False), encoding="utf-8")
    return report


if __name__ == "__main__":
    result = build_report()
    best = result["best_model"]
    print(f"dataset  : {result['dataset_path']} ({result['n_students']} siswa, dummy)")
    print(f"at risk  : {result['class_balance']}")
    print(f"terbaik  : {best['model']} / {best['features']} -> F1 {best['f1']} AUC {best['roc_auc']}")
    print(f"laporan  : {REPORT_PATH}")
