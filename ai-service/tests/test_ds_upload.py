"""Uji endpoint POST /api/ds/upload, validator skema CSV/JSON, & integrasi analytics (#24)."""

from __future__ import annotations

import json
import shutil
from pathlib import Path

import pytest

from app import analytics
from scripts import ds_pipeline


@pytest.fixture()
def isolated_ds_storage(tmp_path):
    """Arahkan artefak laporan & model DS ke tmp_path agar baseline repo tidak berubah."""
    orig_report = analytics.REPORT_PATH
    orig_pipeline_report = ds_pipeline.REPORT_PATH
    orig_model = ds_pipeline.MODEL_PATH

    tmp_report = tmp_path / "ds_model_comparison.json"
    tmp_model = tmp_path / "ds_models.joblib"
    if orig_report.exists():
        shutil.copy2(orig_report, tmp_report)
    if orig_model.exists():
        shutil.copy2(orig_model, tmp_model)

    with pytest.MonkeyPatch.context() as mp:
        mp.setattr(analytics, "REPORT_PATH", tmp_report)
        mp.setattr(ds_pipeline, "REPORT_PATH", tmp_report)
        mp.setattr(ds_pipeline, "MODEL_PATH", tmp_model)
        analytics.reload_report()
        yield tmp_report, tmp_model

    assert analytics.REPORT_PATH == orig_report
    assert ds_pipeline.MODEL_PATH == orig_model
    analytics.reload_report()


def test_upload_csv_lengkap_retrain_dan_perbarui_analytics(api_client, isolated_ds_storage) -> None:
    lines = [
        "student_id,nama_anonim,grade_level,attendance_rate,avg_time_per_question,topic_error_rate,completed_exams,avg_score,at_risk,quota_used,dummy_data,error_pecahan,error_aljabar"
    ]
    for i in range(1, 25):
        risk = 1 if i <= 10 else 0
        grade = "SD-5" if i % 2 == 0 else "SMP-8"
        att = 0.52 if risk else 0.94
        sec = 92.0 if risk else 41.0
        err = 0.72 if risk else 0.16
        exams = 2 if risk else 6
        score = 54.0 if risk else 88.0
        lines.append(
            f"STU{i:02d},Siswa {i:02d},{grade},{att},{sec},{err},{exams},{score},{risk},4,false,{err},{round(err * 0.9, 2)}"
        )
    csv_bytes = ("\n".join(lines) + "\n").encode("utf-8")

    resp = api_client.post(
        "/api/ds/upload",
        files={"file": ("cohort_24.csv", csv_bytes, "text/csv")},
    )
    assert resp.status_code == 200, resp.text
    body = resp.json()
    assert body["valid"] is True
    assert body["uploaded"] is True
    assert body["format"] == "csv"
    assert body["rows_processed"] == 24
    assert body["retrained"] is True
    assert body["dummy_data"] is False
    assert body["at_risk_count"] >= 1

    # /api/ds/analytics langsung menyajikan dataset baru yang diunggah
    ana = api_client.get("/api/ds/analytics", params={"top_n": 30})
    assert ana.status_code == 200
    ana_body = ana.json()
    assert ana_body["dummy_data"] is False
    assert ana_body["kpi"]["total_siswa"] == 24
    topic_names = {t["topic"] for t in ana_body["hardest_topics"]}
    assert {"pecahan", "aljabar"} <= topic_names


def test_upload_csv_minimal_2_baris_sample_ui_berhasil(api_client, isolated_ds_storage) -> None:
    sample_csv = (
        "student_id,nama_anonim,grade_level,attendance_rate,avg_time_per_question,"
        "topic_error_rate,completed_exams,avg_score,at_risk,dummy_data\n"
        "S01,Siswa Demo 1,SMP-8,0.62,88,0.65,2,58,1,false\n"
        "S02,Siswa Demo 2,SMP-8,0.95,40,0.15,6,89,0,false\n"
    ).encode("utf-8")

    resp = api_client.post(
        "/api/ds/upload",
        files={"file": ("sample-ui.csv", sample_csv, "text/csv")},
    )
    assert resp.status_code == 200, resp.text
    body = resp.json()
    assert body["valid"] is True
    assert body["uploaded"] is True
    assert body["rows_processed"] == 2
    assert body["retrained"] is False
    assert body["dummy_data"] is False
    assert body["warnings"], "dataset kecil harus menyertakan warning informatif"

    ana = api_client.get("/api/ds/analytics", params={"grade_level": "SMP-8", "top_n": 5})
    assert ana.status_code == 200
    ana_body = ana.json()
    assert ana_body["dummy_data"] is False
    assert ana_body["kpi"]["total_siswa"] == 2
    assert [s["student_id"] for s in ana_body["at_risk_students"]]
    assert ana_body["hardest_topics"], "fallback hardest_topics per jenjang wajib tersedia"


def test_upload_json_wrapped_records_berhasil(api_client, isolated_ds_storage) -> None:
    payload = {
        "records": [
            {
                "student_id": "J01",
                "grade_level": "SD-4",
                "attendance_rate": 0.70,
                "avg_time_per_question": 75,
                "topic_error_rate": 0.55,
                "completed_exams": 3,
                "avg_score": 64.0,
            },
            {
                "student_id": "J02",
                "grade_level": "SD-4",
                "attendance_rate": 0.92,
                "avg_time_per_question": 42,
                "topic_error_rate": 0.18,
                "completed_exams": 5,
                "avg_score": 86.0,
            },
        ]
    }
    resp = api_client.post(
        "/api/ds/upload",
        files={"file": ("kelas_sd4.json", json.dumps(payload).encode("utf-8"), "application/json")},
    )
    assert resp.status_code == 200, resp.text
    body = resp.json()
    assert body["valid"] is True
    assert body["uploaded"] is True
    assert body["format"] == "json"
    assert body["rows_processed"] == 2
    assert body["avg_score"] == pytest.approx(75.0)
    assert body["dummy_data"] is False


@pytest.mark.parametrize(
    "filename,content,expected_hint",
    [
        ("bad.txt", b"student_id,avg_score\n1,80\n", ".csv atau .json"),
        ("empty.csv", b"", "kosong"),
        ("missing_col.csv", b"student_id,grade_level,avg_score\n1,SD-4,80\n", "Kolom wajib"),
        (
            "out_of_range.csv",
            b"student_id,grade_level,attendance_rate,avg_time_per_question,topic_error_rate,completed_exams,avg_score\n"
            b"S1,SD-4,1.5,45,0.2,3,80\n",
            "attendance_rate",
        ),
    ],
)
def test_upload_schema_atau_nilai_tidak_valid_ditolak_400(
    api_client, isolated_ds_storage, filename: str, content: bytes, expected_hint: str
) -> None:
    resp = api_client.post(
        "/api/ds/upload",
        files={"file": (filename, content, "application/octet-stream")},
    )
    assert resp.status_code == 400
    assert expected_hint.lower() in resp.json()["detail"].lower()
