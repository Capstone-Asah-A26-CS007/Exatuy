"""Exatuy AI & Data Science microservice (FastAPI).

Endpoint (semua terdokumentasi otomatis di Swagger `/docs`, item #31):

    GET  /health                        health-check ringan (item #21)
    GET  /api/v1/health                 alias health-check sesuai PRD §5.2
    POST /api/ai/chat                   intent >= 4 kelas + routing (item #2)
    POST /api/ai/explain                pembahasan soal ramah anak (FR-005 #1)
    POST /api/ai/sentiment              sentimen ulasan positif/negatif (#4)
    POST /api/ai/webhook/messaging      webhook Telegram / WhatsApp (#22)
    GET  /api/ai/webhook/messaging      verifikasi challenge WhatsApp
    GET  /api/ai/routes                 tabel routing intent (transparansi)
    GET  /api/ds/analytics              analitik & prediksi remedial (#7)
    POST /api/ds/upload                 unggah & validasi dataset analitik CSV/JSON (#24)
"""

from __future__ import annotations

import socket
from contextlib import asynccontextmanager

from fastapi import FastAPI, File, HTTPException, Query, Request, UploadFile
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import JSONResponse

from . import analytics, messaging
from .config import settings
from .essay_grading import grade_essay
from .intent import get_classifier
from .llm import generate_explanation
from .rag import get_retriever
from .router import classifier_status, handle_chat, routing_table
from .schemas import (
    AnalyticsResponse,
    ChatRequest,
    ChatResponse,
    ExplainRequest,
    ExplainResponse,
    GradeEssayRequest,
    GradeEssayResponse,
    HealthResponse,
    MessagingWebhookRequest,
    MessagingWebhookResponse,
    Role,
    SentimentRequest,
    SentimentResponse,
    UploadAnalyticsResponse,
)
from .sentiment import get_predictor


def _db_reachable() -> dict:
    try:
        with socket.create_connection(
            (settings.mysql_host, settings.mysql_port), timeout=1.5
        ):
            return {"ok": True, "host": f"{settings.mysql_host}:{settings.mysql_port}"}
    except OSError as exc:
        return {"ok": False, "detail": str(exc)}


def _rag_status() -> dict:
    try:
        retriever = get_retriever()
        return {
            "ok": True,
            "backend": retriever.backend,
            "chunks": len(retriever.store.chunks),
            "top_k": settings.rag_top_k,
        }
    except Exception as exc:  # korpus belum siap
        return {"ok": False, "detail": str(exc)}


def _intent_status() -> dict:
    try:
        status = classifier_status()
        return {
            "ok": True,
            "model": status["model"],
            "trained": status["trained"],
            "macro_f1": (status.get("metrics") or {}).get("macro_f1"),
        }
    except Exception as exc:
        return {"ok": False, "detail": str(exc)}


@asynccontextmanager
async def lifespan(app: FastAPI):
    """Warm-up model agar request pertama tidak lambat."""
    for name, loader in (
        ("intent", get_classifier),
        ("rag", get_retriever),
        ("sentiment", get_predictor),
    ):
        try:
            loader()
        except Exception as exc:
            print(f"[warmup] {name} gagal dimuat: {exc}")
    print(f"[startup] {settings.app_name} v{settings.version} siap")
    yield


app = FastAPI(
    title=settings.app_name,
    version=settings.version,
    description=(
        "Microservice Gen AI & Data Science untuk platform Exatuy (Capstone A26-CS007).\n\n"
        "**Kelas intent:** tanya_materi, pembahasan_soal, info_kuota_pembayaran, "
        "jadwal_pengumuman, out_of_context.\n\n"
        "**RAG:** ChromaDB/FAISS berisi ringkasan Kurikulum Merdeka SD/SMP.\n\n"
        "**Fallback:** bila Gemini rate limit/timeout, pembahasan disajikan dari "
        "materi statis terverifikasi."
    ),
    lifespan=lifespan,
    openapi_tags=[
        {"name": "health", "description": "Pemantauan status layanan"},
        {"name": "ai", "description": "Gen AI: intent routing, explainer, sentimen"},
        {"name": "messaging", "description": "Webhook Telegram / WhatsApp Cloud API"},
        {"name": "data-science", "description": "Analitik & prediksi remedial"},
    ],
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],  # backend Java memanggil via server-to-server; batasi di produksi
    allow_credentials=False,
    allow_methods=["GET", "POST", "OPTIONS"],
    allow_headers=["*"],
)

# Shim agar app.config.settings bisa dipakai tanpa import melingkar di tests
app.state.settings = settings


@app.get("/", tags=["health"], summary="Info layanan")
def root() -> dict:
    return {
        "service": settings.app_name,
        "version": settings.version,
        "docs": "/docs",
        "openapi": "/openapi.json",
        "endpoints": [
            "/health",
            "/api/ai/chat",
            "/api/ai/explain",
            "/api/ai/grade-essay",
            "/api/ai/sentiment",
            "/api/ai/sentiment/negative-feedback",
            "/api/ai/webhook/messaging",
            "/api/ai/routes",
            "/api/ds/analytics",
            "/api/ds/upload",
        ],
    }


@app.get("/health", response_model=HealthResponse, tags=["health"], summary="Health-check")
@app.get("/api/v1/health", response_model=HealthResponse, include_in_schema=False)
def health() -> HealthResponse:
    components: dict = {
        "intent_classifier": _intent_status(),
        "rag": _rag_status(),
        "gemini": {
            "ok": settings.gemini_enabled,
            "model": settings.gemini_model,
            "mode": "live" if settings.gemini_enabled else "fallback-statis",
        },
    }
    if settings.check_database:
        components["mysql"] = _db_reachable()

    healthy = all(
        part.get("ok", True) for name, part in components.items() if name != "gemini"
    )
    return HealthResponse(
        status="ok" if healthy else "degraded",
        service=settings.app_name,
        version=settings.version,
        components=components,
    )


@app.post("/api/ai/chat", response_model=ChatResponse, tags=["ai"], summary="Chat + intent routing")
async def chat(request: ChatRequest) -> ChatResponse:
    return await handle_chat(request)


@app.post("/api/ai/explain", response_model=ExplainResponse, tags=["ai"], summary="Pembahasan soal")
async def explain(request: ExplainRequest) -> ExplainResponse:
    try:
        retriever = get_retriever()
    except Exception as exc:
        raise HTTPException(status_code=503, detail=f"RAG belum siap: {exc}") from exc

    query = " ".join(
        part for part in [request.subject, request.question, request.correct_answer] if part
    )
    sources = retriever.retrieve(
        query,
        grade_level=request.grade_level,
        subject=request.subject,
        strict_subject=bool(request.subject),
    )
    payload = {
        "question": request.question,
        "options": request.options,
        "student_answer": request.student_answer,
        "correct_answer": request.correct_answer,
        "grade_level": request.grade_level,
        "subject": request.subject,
    }
    result = await generate_explanation(payload, sources)
    return ExplainResponse(
        explanation=result.explanation,
        steps=result.steps,
        sources=sources,
        provider=result.provider,
        cached=result.cached,
        degraded_reason=result.degraded_reason,
    )


@app.post("/api/ai/grade-essay", response_model=GradeEssayResponse, tags=["ai"], summary="Penilaian esai")
async def grade_essay_endpoint(request: GradeEssayRequest) -> GradeEssayResponse:
    return await grade_essay(request)


@app.get("/api/ai/sentiment/negative-feedback", tags=["ai"], summary="Daftar ulasan negatif")
def negative_feedback(
    limit: int = Query(default=10, ge=1, le=100),
    offset: int = Query(default=0, ge=0),
    pagination: str | None = Query(default=None),
    cursor: str | None = Query(default=None, max_length=2048),
) -> dict:
    if pagination not in (None, "cursor"):
        raise HTTPException(status_code=400, detail="Mode pagination tidak valid")
    cursor_mode = pagination == "cursor" or cursor is not None
    if cursor_mode and offset != 0:
        raise HTTPException(status_code=400, detail="Cursor tidak dapat digunakan bersama offset")
    if pagination == "cursor" and cursor is not None:
        raise HTTPException(status_code=400, detail="Gunakan cursor atau pagination=cursor")
    if cursor_mode:
        return _negative_feedback_cursor(limit, cursor)

    from .feedback_repository import (
        MAX_CANDIDATES_PER_REQUEST,
        SCAN_BATCH_SIZE,
        FeedbackScanner,
    )

    predictor = None
    candidates: list[dict] = []
    scanned = 0
    exhausted = False
    try:
        with FeedbackScanner() as scanner:
            while scanned < MAX_CANDIDATES_PER_REQUEST and len(candidates) < offset + limit:
                batch_limit = min(SCAN_BATCH_SIZE, MAX_CANDIDATES_PER_REQUEST - scanned)
                batch = scanner.fetch(scanned, batch_limit)
                if not batch:
                    exhausted = True
                    break
                scanned += len(batch)
                pending_rows = [
                    row for row in batch
                    if row.get("sentiment_label") is None
                    or (isinstance(row.get("sentiment_label"), str)
                        and not row["sentiment_label"].strip())
                ]
                predicted: list[dict] = []
                if pending_rows:
                    try:
                        if predictor is None:
                            predictor = get_predictor()
                        predicted = predictor.predict_many(
                            [str(row.get("feedback_text") or "") for row in pending_rows]
                        )["results"]
                        if len(predicted) != len(pending_rows):
                            raise ValueError("predictor result count mismatch")
                    except Exception:
                        raise HTTPException(
                            status_code=503, detail="Model sentiment tidak tersedia"
                        ) from None
                predicted_iter = iter(predicted)
                for row in batch:
                    label = row.get("sentiment_label")
                    if label is None or (isinstance(label, str) and not label.strip()):
                        label = next(predicted_iter).get("label")
                    if isinstance(label, str) and label.strip().lower() in {"negatif", "negative"}:
                        candidates.append(row)
                if len(batch) < batch_limit:
                    exhausted = True
                    break

            if (not exhausted and scanned < MAX_CANDIDATES_PER_REQUEST
                    and len(candidates) >= offset + limit):
                exhausted = not scanner.fetch(scanned, 1)
    except HTTPException:
        raise
    except Exception:
        raise HTTPException(status_code=503, detail="Database feedback tidak tersedia") from None

    page_rows = candidates[offset:offset + limit]
    has_more = len(candidates) > offset + limit or not exhausted
    return {
        "items": [
            {
                "author": row.get("author") or "Siswa",
                "rating": row.get("star_rating"),
                "text": row.get("feedback_text") or "",
                "createdAt": row["created_at"].isoformat(sep=" ")
                if hasattr(row.get("created_at"), "isoformat") else row.get("created_at"),
            }
            for row in page_rows
        ],
        "total": len(candidates),
        "totalIsExact": exhausted,
        "hasMore": has_more,
    }


def _negative_feedback_cursor(limit: int, token: str | None) -> dict:
    from datetime import datetime

    from .feedback_cursor import decode_cursor, encode_cursor, new_cursor_state
    from .feedback_repository import CURSOR_SCAN_LIMIT, SCAN_BATCH_SIZE, FeedbackScanner

    secret = settings.negative_feedback_cursor_secret.encode("utf-8")
    if len(secret) < 32:
        raise HTTPException(status_code=503, detail="Pagination cursor tidak tersedia")
    try:
        state = decode_cursor(token, secret) if token is not None else None
    except ValueError:
        raise HTTPException(status_code=400, detail="Cursor tidak valid atau kedaluwarsa") from None

    items: list[dict] = []
    scanned = 0
    exhausted = False
    try:
        with FeedbackScanner() as scanner:
            if state is None:
                state = new_cursor_state(scanner.max_id())

            after_created_at = state["after_created_at"]
            after_id = state["after_id"]
            while scanned < CURSOR_SCAN_LIMIT and len(items) < limit:
                batch_limit = min(SCAN_BATCH_SIZE, CURSOR_SCAN_LIMIT - scanned)
                batch = scanner.fetch_after(state["watermark_id"], after_created_at, after_id, batch_limit)
                if not batch:
                    exhausted = True
                    break

                pending_rows = [
                    row for row in batch
                    if row.get("sentiment_label") is None
                    or (isinstance(row.get("sentiment_label"), str)
                        and not row["sentiment_label"].strip())
                ]
                predicted_by_id: dict[int, str | None] = {}
                if pending_rows:
                    try:
                        predictions = get_predictor().predict_many(
                            [str(row.get("feedback_text") or "") for row in pending_rows]
                        )["results"]
                        if len(predictions) != len(pending_rows):
                            raise ValueError("predictor result count mismatch")
                        predicted_by_id = {
                            int(row["id"]): prediction.get("label")
                            for row, prediction in zip(pending_rows, predictions)
                        }
                    except Exception:
                        raise HTTPException(
                            status_code=503, detail="Model sentiment tidak tersedia"
                        ) from None

                processed_in_batch = 0
                for row in batch:
                    label = row.get("sentiment_label")
                    if label is None or (isinstance(label, str) and not label.strip()):
                        label = predicted_by_id.get(int(row["id"]))

                    # The cursor advances only through rows whose classification
                    # has been consumed. Later rows in an already fetched batch
                    # are fetched again on continuation if the page fills.
                    after_created_at = row["created_at"]
                    after_id = int(row["id"])
                    processed_in_batch += 1
                    scanned += 1
                    if isinstance(label, str) and label.strip().lower() in {"negatif", "negative"}:
                        items.append({
                            "author": row.get("author") or "Siswa",
                            "rating": row.get("star_rating"),
                            "text": row.get("feedback_text") or "",
                            "createdAt": after_created_at.isoformat(sep=" ")
                            if isinstance(after_created_at, datetime) else after_created_at,
                        })
                        state["total_negative_found"] += 1
                        if len(items) >= limit:
                            break

                state["after_created_at"] = after_created_at.isoformat(sep=" ")
                state["after_id"] = after_id
                if processed_in_batch < len(batch):
                    break
                if len(batch) < batch_limit:
                    exhausted = True
                    break

            has_more = False if exhausted else scanner.has_candidates_after(
                state["watermark_id"], after_created_at, after_id
            )
            exhausted = exhausted or not has_more
    except HTTPException:
        raise
    except Exception:
        raise HTTPException(status_code=503, detail="Database feedback tidak tersedia") from None

    next_cursor = None
    if not exhausted:
        try:
            next_cursor = encode_cursor(state, secret)
        except ValueError:
            raise HTTPException(status_code=503, detail="Pagination cursor tidak tersedia") from None
    return {
        "items": items,
        "total": state["total_negative_found"],
        "totalIsExact": exhausted,
        "hasMore": not exhausted,
        "nextCursor": next_cursor,
    }


@app.post("/api/ai/sentiment", response_model=SentimentResponse, tags=["ai"], summary="Sentimen ulasan")
def sentiment(request: SentimentRequest) -> SentimentResponse:
    predictor = get_predictor()
    output = predictor.predict_many(request.texts)
    return SentimentResponse(results=output["results"], summary=output["summary"])


@app.get("/api/ai/routes", tags=["ai"], summary="Tabel routing intent")
def routes() -> dict:
    return {
        "routes": routing_table(),
        "classifier": classifier_status(),
        "min_confidence": settings.intent_min_confidence,
    }


@app.get("/api/ai/webhook/messaging", tags=["messaging"], summary="Verifikasi WhatsApp webhook")
def verify_messaging_webhook(
    mode: str = Query(default="", alias="hub.mode"),
    token: str = Query(default="", alias="hub.verify_token"),
    challenge: str = Query(default="", alias="hub.challenge"),
):
    if mode == "subscribe" and token == settings.whatsapp_verify_token:
        return JSONResponse(content=int(challenge) if challenge.isdigit() else challenge)
    raise HTTPException(status_code=403, detail="verify_token tidak cocok")


@app.post(
    "/api/ai/webhook/messaging",
    response_model=MessagingWebhookResponse,
    tags=["messaging"],
    summary="Webhook Telegram / WhatsApp",
)
async def messaging_webhook(
    payload: MessagingWebhookRequest, request: Request
) -> MessagingWebhookResponse:
    if payload.platform == "telegram":
        provided = request.headers.get("x-telegram-bot-api-secret-token")
        if not messaging.verify_token(provided):
            raise HTTPException(status_code=401, detail="secret token webhook tidak valid")

    incoming = messaging.extract_incoming(payload.platform, payload.payload)
    if not incoming.text:
        return MessagingWebhookResponse(
            ok=True,
            platform=payload.platform,
            chat_id=incoming.chat_id,
            detail="payload tanpa teks (mis. update status) — diabaikan",
        )

    chat_response = await handle_chat(
        ChatRequest(message=incoming.text, role=Role.student)
    )

    delivered = False
    detail = "chat_id tidak tersedia"
    if incoming.chat_id:
        delivered, detail = await messaging.deliver(
            payload.platform, incoming.chat_id, chat_response.answer
        )

    return MessagingWebhookResponse(
        ok=True,
        platform=payload.platform,
        chat_id=incoming.chat_id,
        incoming_text=incoming.text,
        intent=chat_response.intent,
        reply=chat_response.answer,
        delivered=delivered,
        detail=detail,
    )


@app.get(
    "/api/ds/analytics",
    response_model=AnalyticsResponse,
    tags=["data-science"],
    summary="Analitik & prediksi siswa berisiko",
)
def ds_analytics(
    grade_level: str | None = Query(default=None, description="mis. SD-4 / SMP-8"),
    top_n: int = Query(default=5, ge=1, le=50),
) -> AnalyticsResponse:
    payload = analytics.build_payload(grade_level=grade_level, top_n=top_n)
    return AnalyticsResponse(**payload)


@app.post(
    "/api/ds/upload",
    response_model=UploadAnalyticsResponse,
    tags=["data-science"],
    summary="Unggah & validasi dataset analitik CSV/JSON",
)
async def ds_upload(file: UploadFile = File(...)) -> UploadAnalyticsResponse:
    raw_bytes = await file.read()
    try:
        result = analytics.ingest_uploaded_dataset(file.filename or "dataset.csv", raw_bytes)
    except ValueError as exc:
        raise HTTPException(status_code=400, detail=str(exc)) from exc
    return UploadAnalyticsResponse(**result)
