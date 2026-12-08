"""Uji dataset Kurikulum Merdeka (14 modul materi + 56 bank soal) & integrasi RAG (#24)."""

from __future__ import annotations

import csv
import json
from pathlib import Path

import pytest

from app.config import DATA_DIR
from app.rag import get_retriever

CURRICULUM_DIR = DATA_DIR / "curriculum"
EXPECTED_GRADES = ("SD-3", "SD-4", "SD-5", "SD-6", "SMP-7", "SMP-8", "SMP-9")
EXPECTED_SUBJECTS = ("Matematika", "IPA")
EXPECTED_COMBINATIONS = {(g, s) for g in EXPECTED_GRADES for s in EXPECTED_SUBJECTS}
VALID_QUESTION_CATEGORIES = {"Matematika SD", "IPA SD", "Matematika SMP", "IPA SMP"}
QUESTION_CSV_HEADERS = [
    "question_text",
    "option_a",
    "option_b",
    "option_c",
    "option_d",
    "correct_answer",
    "category",
    "explanation",
]


def test_ringkasan_materi_mencakup_semua_jenjang_dan_mapel() -> None:
    json_path = CURRICULUM_DIR / "ringkasan_materi_kurikulum_merdeka.json"
    csv_path = CURRICULUM_DIR / "ringkasan_materi_kurikulum_merdeka.csv"
    assert json_path.exists()
    assert csv_path.exists()

    materials = json.loads(json_path.read_text(encoding="utf-8"))
    assert len(materials) == 14
    combos = {(item["grade_level"], item["subject"]) for item in materials}
    assert combos == EXPECTED_COMBINATIONS
    for item in materials:
        assert item["doc_id"].startswith("km-")
        assert item["title"] and item["summary"] and len(item["content"]) >= 120
        assert item["key_formulas"] and item["example_problem"]

    with csv_path.open("r", encoding="utf-8") as f:
        rows = list(csv.DictReader(f))
    assert len(rows) == 14
    assert {(r["grade_level"], r["subject"]) for r in rows} == EXPECTED_COMBINATIONS


def test_bank_soal_csv_sesuai_header_question_import_dan_valid() -> None:
    json_path = CURRICULUM_DIR / "bank_soal_kurikulum_merdeka.json"
    csv_path = CURRICULUM_DIR / "bank_soal_kurikulum_merdeka.csv"
    assert json_path.exists()
    assert csv_path.exists()

    questions = json.loads(json_path.read_text(encoding="utf-8"))
    assert len(questions) == 56
    assert {(q["grade_level"], q["subject"]) for q in questions} == EXPECTED_COMBINATIONS
    for q in questions:
        assert q["correct_answer"] in {"A", "B", "C", "D"}
        assert q["category"] in VALID_QUESTION_CATEGORIES
        assert q["question_text"] and q["explanation"]
        assert all(q[k] for k in ("option_a", "option_b", "option_c", "option_d"))

    with csv_path.open("r", encoding="utf-8") as f:
        reader = csv.reader(f)
        header = next(reader)
        data_rows = list(reader)
    assert header == QUESTION_CSV_HEADERS
    assert len(data_rows) == 56
    for row in data_rows:
        assert len(row) == len(QUESTION_CSV_HEADERS)
        assert row[5] in {"A", "B", "C", "D"}
        assert row[6] in VALID_QUESTION_CATEGORIES
        assert row[7].strip()


@pytest.mark.parametrize(
    "query,grade_level,subject,expected_doc",
    [
        ("kpk dan fpb serta luas segitiga", "SD-4", "Matematika", "km-mat-sd-4"),
        ("alveolus dan enzim ptialin pencernaan", "SD-5", "IPA", "km-ipa-sd-5"),
        ("teorema pythagoras dan gradien garis lurus", "SMP-8", "Matematika", "km-mat-smp-8"),
        ("hukum ohm dan daya listrik transformator", "SMP-9", "IPA", "km-ipa-smp-9"),
    ],
)
def test_rag_menemukan_materi_kurikulum_merdeka_baru(
    query: str, grade_level: str, subject: str, expected_doc: str
) -> None:
    retriever = get_retriever()
    sources = retriever.retrieve(
        query, grade_level=grade_level, subject=subject, strict_subject=True, top_k=4
    )
    assert sources, f"RAG tidak mengembalikan hasil untuk: {query}"
    assert expected_doc in [s.doc_id for s in sources], [s.doc_id for s in sources]


def test_sql_seed_kurikulum_merdeka_tersedia() -> None:
    sql_path = Path(DATA_DIR).parent.parent / "sql" / "seed_kurikulum_merdeka_fr002.sql"
    if not sql_path.exists():
        pytest.skip(
            "sql/seed_kurikulum_merdeka_fr002.sql tidak ada di build context ai-service "
            "(folder sql/ berada di root repo, bukan bagian image ai-service)"
        )
    sql_text = sql_path.read_text(encoding="utf-8")
    assert "INSERT INTO materials" in sql_text
    assert "INSERT INTO questions" in sql_text
    assert sql_text.count("WHERE NOT EXISTS (SELECT 1 FROM questions") == 56
