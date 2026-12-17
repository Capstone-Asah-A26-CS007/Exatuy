from __future__ import annotations

from datetime import datetime
import time
from unittest.mock import MagicMock, Mock

import pytest

from app import essay_grading, feedback_cursor, feedback_repository
from app.main import app
from app.schemas import GradeEssayRequest


def _essay_payload() -> dict:
    return {
        "question": "Jelaskan fotosintesis",
        "student_answer": "Tumbuhan membuat makanan dengan cahaya.",
        "correct_answer": "Proses tumbuhan membuat makanan dengan bantuan cahaya.",
        "subject": "IPA",
        "grade_level": "SD-5",
    }


@pytest.fixture
def client():
    from fastapi.testclient import TestClient

    with TestClient(app) as test_client:
        yield test_client


@pytest.mark.parametrize(
    ("raw", "expected_status"),
    [
        ('{"score":84,"confidence":0.91,"reason":"Konsep tepat.","is_correct":true}', "gemini"),
    ],
)
def test_grade_essay_valid_gemini_response(monkeypatch, raw, expected_status):
    monkeypatch.setattr(essay_grading.settings, "gemini_api_key", "test-key")
    monkeypatch.setattr(essay_grading.llm.rate_limiter, "allow", lambda: True)

    async def fake_call(prompt: str) -> str:
        assert "student_answer" in prompt
        return raw

    monkeypatch.setattr(essay_grading.llm, "_call_gemini", fake_call)
    result = __import__("asyncio").run(essay_grading.grade_essay(GradeEssayRequest(**_essay_payload())))
    assert result.score == 84
    assert result.confidence == pytest.approx(0.91)
    assert result.provider == expected_status
    assert result.is_correct is True
    assert result.needs_review is False


@pytest.mark.parametrize(
    ("confidence", "needs_review"),
    [(0.6999, True), (0.70, False), (0.7001, False)],
)
def test_grade_essay_confidence_review_threshold(monkeypatch, confidence, needs_review):
    monkeypatch.setattr(essay_grading.settings, "gemini_api_key", "test-key")
    monkeypatch.setattr(essay_grading.llm.rate_limiter, "allow", lambda: True)

    async def fake_call(_prompt: str) -> str:
        return (
            '{"score":84,"confidence":' + str(confidence)
            + ',"reason":"Konsep tepat.","is_correct":true}'
        )

    monkeypatch.setattr(essay_grading.llm, "_call_gemini", fake_call)
    result = __import__("asyncio").run(
        essay_grading.grade_essay(GradeEssayRequest(**_essay_payload()))
    )
    assert result.provider == "gemini"
    assert result.needs_review is needs_review


@pytest.mark.parametrize(
    ("mode", "degraded"),
    [("timeout", "gemini_error:TimeoutError"), ("invalid", "invalid_gemini_response")],
)
def test_grade_essay_fallback_never_invents_score(monkeypatch, client, mode, degraded):
    monkeypatch.setattr(essay_grading.settings, "gemini_api_key", "test-key")
    monkeypatch.setattr(essay_grading.llm.rate_limiter, "allow", lambda: True)

    async def fake_call(_prompt: str) -> str:
        if mode == "timeout":
            raise TimeoutError("do not expose this")
        return '{"score":101,"confidence":1.4,"reason":"bad","is_correct":false}'

    monkeypatch.setattr(essay_grading.llm, "_call_gemini", fake_call)
    response = client.post("/api/ai/grade-essay", json=_essay_payload())
    assert response.status_code == 200
    body = response.json()
    assert body["score"] is None
    assert body["provider"] == "fallback"
    assert body["needs_review"] is True
    assert body["confidence"] == 0
    assert body["degraded_reason"] == degraded
    assert "do not expose" not in response.text


def test_grade_essay_disabled_and_rate_limited_fallback(monkeypatch):
    monkeypatch.setattr(essay_grading.settings, "gemini_api_key", "")
    disabled = __import__("asyncio").run(
        essay_grading.grade_essay(GradeEssayRequest(**_essay_payload()))
    )
    assert disabled.score is None
    assert disabled.degraded_reason == "gemini_disabled"

    monkeypatch.setattr(essay_grading.settings, "gemini_api_key", "test-key")
    monkeypatch.setattr(essay_grading.llm.rate_limiter, "allow", lambda: False)
    limited = __import__("asyncio").run(
        essay_grading.grade_essay(GradeEssayRequest(**_essay_payload()))
    )
    assert limited.score is None
    assert limited.degraded_reason == "rate_limit_15rpm"


def test_grade_essay_accepts_missing_key_but_returns_no_score(monkeypatch, client):
    call_gemini = Mock()
    monkeypatch.setattr("app.essay_grading.llm._call_gemini", call_gemini)
    payload = {**_essay_payload(), "correct_answer": ""}
    response = client.post("/api/ai/grade-essay", json=payload)
    assert response.status_code == 200
    assert response.json()["score"] is None
    assert response.json()["degraded_reason"] == "missing_correct_answer"
    call_gemini.assert_not_called()


@pytest.mark.parametrize(
    ("field", "value"),
    [
        ("student_answer", "   "),
        ("student_answer", "x" * 12001),
        ("correct_answer", "x" * 8001),
        ("question", "x" * 4001),
    ],
)
def test_grade_essay_rejects_blank_or_overlong_fields(client, field, value):
    response = client.post("/api/ai/grade-essay", json={**_essay_payload(), field: value})
    assert response.status_code == 422


def _row(row_id: int, label, text: str, day: int) -> dict:
    return {
        "id": row_id,
        "student_id": row_id,
        "star_rating": 1,
        "feedback_text": text,
        "sentiment_label": label,
        "created_at": datetime(2026, 12, day),
        "author": f"Student {row_id}",
    }


def _patch_scanner(monkeypatch, fetch):
    class FakeScanner:
        def __enter__(self):
            return self

        def __exit__(self, *_args):
            return None

        def fetch(self, offset, limit):
            return fetch(offset, limit)

    monkeypatch.setattr(feedback_repository, "FeedbackScanner", FakeScanner)


def test_negative_feedback_paginates_after_stored_and_null_classification(monkeypatch, client):
    rows = [
        _row(4, "positif", "baik", 4),
        _row(3, None, "NULL negative", 3),
        _row(2, "negatif", "stored negative", 2),
        _row(1, "positif", "positif", 1),
    ]
    _patch_scanner(monkeypatch, lambda offset, limit: rows[offset:offset + limit])
    predictor = Mock()
    predictor.predict_many.return_value = {
        "results": [{"label": "negatif", "confidence": 0.8}]
    }
    monkeypatch.setattr("app.main.get_predictor", lambda: predictor)

    response = client.get("/api/ai/sentiment/negative-feedback?limit=1&offset=1")
    assert response.status_code == 200
    body = response.json()
    assert body["items"][0]["text"] == "stored negative"
    assert body["items"][0]["author"] == "Student 2"
    assert body["total"] == 2
    assert body["totalIsExact"] is True
    assert body["hasMore"] is False
    predictor.predict_many.assert_called_once_with(["NULL negative"])


def test_negative_feedback_classifies_empty_labels_and_scans_past_1000(monkeypatch, client):
    monkeypatch.setattr(feedback_repository, "MAX_CANDIDATES_PER_REQUEST", 1200)
    calls = []

    def fetch(offset, limit):
        calls.append((offset, limit))
        count = min(limit, 1001 - offset)
        return [
            _row(offset + i + 1, "" if offset + i == 0 else None,
                 "negative after boundary" if offset + i == 1000 else "ordinary feedback", 1)
            for i in range(count)
        ]

    class Predictor:
        def __init__(self):
            self.inputs = []

        def predict_many(self, texts):
            self.inputs.extend(texts)
            return {"results": [
                {"label": "negatif" if text == "negative after boundary" else "positif"}
                for text in texts
            ]}

    predictor = Predictor()
    _patch_scanner(monkeypatch, fetch)
    monkeypatch.setattr("app.main.get_predictor", lambda: predictor)

    response = client.get("/api/ai/sentiment/negative-feedback?limit=1&offset=0")
    body = response.json()
    assert response.status_code == 200
    assert body["items"][0]["text"] == "negative after boundary"
    assert body["total"] == 1
    assert body["totalIsExact"] is True
    assert body["hasMore"] is False
    assert calls[-1] == (1000, 100)
    assert len(predictor.inputs) == 1001


def test_negative_feedback_limit_and_bounded_scan(monkeypatch, client):
    monkeypatch.setattr(feedback_repository, "MAX_CANDIDATES_PER_REQUEST", 2)
    calls = []

    def fetch(offset, limit):
        calls.append((offset, limit))
        return [_row(offset + index + 1, "positif", "ok", 1) for index in range(limit)]

    _patch_scanner(monkeypatch, fetch)
    response = client.get("/api/ai/sentiment/negative-feedback?limit=1")
    assert response.status_code == 200
    assert response.json()["items"] == []
    assert response.json()["totalIsExact"] is False
    assert response.json()["hasMore"] is True
    assert calls == [(0, 2)]
    assert client.get("/api/ai/sentiment/negative-feedback?limit=101").status_code == 422
    assert client.get("/api/ai/sentiment/negative-feedback?offset=-1").status_code == 422


def test_negative_feedback_database_error_is_sanitized(monkeypatch, client):
    def fail(_offset, _limit):
        raise RuntimeError("password=secret feedback private")

    _patch_scanner(monkeypatch, fail)
    response = client.get("/api/ai/sentiment/negative-feedback")
    assert response.status_code == 503
    assert "secret" not in response.text
    assert "private" not in response.text


def test_negative_feedback_predictor_error_is_sanitized(monkeypatch, client):
    _patch_scanner(monkeypatch, lambda _offset, _limit: [_row(1, None, "private feedback", 1)])

    class BrokenPredictor:
        def predict_many(self, _texts):
            raise RuntimeError("private feedback and credentials")

    monkeypatch.setattr("app.main.get_predictor", BrokenPredictor)
    response = client.get("/api/ai/sentiment/negative-feedback")
    assert response.status_code == 503
    assert "private feedback" not in response.text
    assert "credentials" not in response.text


def test_repository_uses_bound_parameters_and_closes_connection(monkeypatch):
    cursor = MagicMock()
    cursor.__enter__.return_value = cursor
    cursor.fetchall.return_value = []
    connection = Mock()
    connection.cursor.return_value = cursor
    monkeypatch.setattr(feedback_repository, "connect_mysql", lambda: connection)

    scanner = feedback_repository.FeedbackScanner()
    with scanner:
        assert scanner.fetch(25, 50) == []
    query, params = cursor.execute.call_args_list[-1].args
    assert "LEFT JOIN users AS u ON sf.student_id = u.id" in query
    assert "ORDER BY sf.created_at DESC, sf.id DESC" in query
    assert "TRIM(sf.sentiment_label) = ''" in query
    assert "LIMIT %s OFFSET %s" in query
    assert params == (50, 25)
    assert cursor.execute.call_args_list[0].args == ("START TRANSACTION READ ONLY",)
    cursor.close.assert_called_once()
    connection.rollback.assert_called_once()
    connection.close.assert_called_once()


def _patch_cursor_scanner(monkeypatch, rows, watermark_id):
    class FakeCursorScanner:
        def __enter__(self):
            return self

        def __exit__(self, *_args):
            return None

        def max_id(self):
            return watermark_id

        def fetch_after(self, watermark, after_created_at, after_id, limit):
            after_time = (
                datetime.fromisoformat(after_created_at)
                if isinstance(after_created_at, str) else after_created_at
            )
            remaining = []
            for row in rows:
                if row["id"] > watermark:
                    continue
                if after_id is not None and not (
                    row["created_at"] < after_time
                    or (row["created_at"] == after_time and row["id"] < after_id)
                ):
                    continue
                remaining.append(row)
            return remaining[:limit]

        def has_candidates_after(self, watermark, after_created_at, after_id):
            return bool(self.fetch_after(watermark, after_created_at, after_id, 1))

    monkeypatch.setattr(feedback_repository, "FeedbackScanner", FakeCursorScanner)


class _MappedPredictor:
    def __init__(self, labels):
        self.labels = labels
        self.inputs = []

    def predict_many(self, texts):
        self.inputs.extend(texts)
        return {"results": [{"label": self.labels[text]} for text in texts]}


def test_cursor_paginates_across_scan_limit_without_duplicates_or_skips(monkeypatch, client):
    monkeypatch.setattr(feedback_repository, "CURSOR_SCAN_LIMIT", 2)
    monkeypatch.setattr(feedback_repository, "SCAN_BATCH_SIZE", 2)
    rows = [
        _row(4, None, "first positive", 4),
        _row(3, "negatif", "negative three", 3),
        _row(2, "", "second positive", 2),
        _row(1, "negatif", "negative one", 1),
        _row(11, "negatif", "post-watermark row", 5),
    ]
    _patch_cursor_scanner(monkeypatch, rows, watermark_id=10)
    predictor = _MappedPredictor({"first positive": "positif", "second positive": "positif"})
    monkeypatch.setattr("app.main.get_predictor", lambda: predictor)
    monkeypatch.setattr("app.main.settings.negative_feedback_cursor_secret", "s" * 32)

    first = client.get("/api/ai/sentiment/negative-feedback?limit=1&pagination=cursor")
    assert first.status_code == 200
    first_body = first.json()
    assert [item["text"] for item in first_body["items"]] == ["negative three"]
    assert first_body["total"] == 1
    assert first_body["totalIsExact"] is False
    assert first_body["hasMore"] is True
    assert first_body["nextCursor"]

    second = client.get(
        "/api/ai/sentiment/negative-feedback?limit=1&cursor=" + first_body["nextCursor"]
    )
    assert second.status_code == 200
    second_body = second.json()
    assert [item["text"] for item in second_body["items"]] == ["negative one"]
    assert second_body["total"] == 2
    assert second_body["totalIsExact"] is True
    assert second_body["hasMore"] is False
    assert second_body["nextCursor"] is None
    assert "post-watermark row" not in [item["text"] for item in first_body["items"] + second_body["items"]]
    assert predictor.inputs == ["first positive", "second positive"]


def test_cursor_can_continue_after_empty_page_with_candidates_remaining(monkeypatch, client):
    monkeypatch.setattr(feedback_repository, "CURSOR_SCAN_LIMIT", 2)
    monkeypatch.setattr(feedback_repository, "SCAN_BATCH_SIZE", 2)
    rows = [
        _row(3, None, "positive one", 3),
        _row(2, None, "positive two", 2),
        _row(1, "negatif", "negative later", 1),
    ]
    _patch_cursor_scanner(monkeypatch, rows, watermark_id=3)
    predictor = _MappedPredictor({"positive one": "positif", "positive two": "positif"})
    monkeypatch.setattr("app.main.get_predictor", lambda: predictor)
    monkeypatch.setattr("app.main.settings.negative_feedback_cursor_secret", "s" * 32)

    first = client.get("/api/ai/sentiment/negative-feedback?pagination=cursor")
    body = first.json()
    assert first.status_code == 200
    assert body["items"] == []
    assert body["hasMore"] is True
    assert body["totalIsExact"] is False
    assert body["nextCursor"]

    second = client.get("/api/ai/sentiment/negative-feedback?cursor=" + body["nextCursor"])
    assert second.status_code == 200
    assert [item["text"] for item in second.json()["items"]] == ["negative later"]


def test_cursor_rejects_offset_and_fails_closed_without_secret(monkeypatch, client):
    monkeypatch.setattr("app.main.settings.negative_feedback_cursor_secret", "")
    _patch_scanner(monkeypatch, lambda _offset, _limit: [])
    assert client.get(
        "/api/ai/sentiment/negative-feedback?pagination=cursor&offset=1"
    ).status_code == 400
    assert client.get(
        "/api/ai/sentiment/negative-feedback?pagination=cursor"
    ).status_code == 503
    legacy = client.get("/api/ai/sentiment/negative-feedback?limit=1&offset=0")
    assert legacy.status_code == 200
    assert "nextCursor" not in legacy.json()


def test_cursor_signature_version_and_expiry_validation():
    secret = b"c" * 32
    state = feedback_cursor.new_cursor_state(9, now=int(time.time()))
    state["after_created_at"] = "2026-12-01 10:00:00"
    state["after_id"] = 9
    token = feedback_cursor.encode_cursor(state, secret)
    assert feedback_cursor.decode_cursor(token, secret, now=state["iat"] + 1) == state
    with pytest.raises(ValueError):
        feedback_cursor.decode_cursor(token, b"d" * 32, now=state["iat"] + 1)
    with pytest.raises(ValueError):
        feedback_cursor.decode_cursor(token, secret, now=state["exp"])
    with pytest.raises(ValueError):
        feedback_cursor.decode_cursor(token + "x", secret, now=state["iat"] + 1)
    wrong_version = {**state, "v": 2}
    with pytest.raises(ValueError):
        feedback_cursor.encode_cursor(wrong_version, secret)


def test_cursor_repository_query_binds_keyset_and_watermark(monkeypatch):
    cursor = MagicMock()
    cursor.fetchone.return_value = {"watermark_id": 99}
    cursor.fetchall.return_value = []
    connection = Mock()
    connection.cursor.return_value = cursor
    monkeypatch.setattr(feedback_repository, "connect_mysql", lambda: connection)
    after = datetime(2026, 12, 1, 10, 0)

    with feedback_repository.FeedbackScanner() as scanner:
        assert scanner.max_id() == 99
        assert scanner.fetch_after(99, None, None, 10) == []
        assert scanner.fetch_after(99, after, 50, 10) == []

    first_query, first_params = cursor.execute.call_args_list[2].args
    assert "AND sf.id <= %s" in first_query
    assert first_params == (99, 10)
    query, params = cursor.execute.call_args_list[3].args
    assert "(sf.sentiment_label IS NULL" in query
    assert "AND sf.id <= %s" in query
    assert "AND (sf.created_at < %s OR (sf.created_at = %s AND sf.id < %s))" in query
    assert "ORDER BY sf.created_at DESC, sf.id DESC LIMIT %s" in query
    assert params == (99, after, after, 50, 10)
