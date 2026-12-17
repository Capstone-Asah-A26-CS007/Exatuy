"""Versioned, signed cursors for bounded negative-feedback traversal."""

from __future__ import annotations

import base64
from datetime import datetime
import hashlib
import hmac
import json
import time
from typing import Any

CURSOR_VERSION = 1
CURSOR_TTL_SECONDS = 30 * 60
MAX_CURSOR_LENGTH = 2048
MIN_SECRET_BYTES = 32
_EXPECTED_FIELDS = {
    "v", "iat", "exp", "watermark_id", "after_created_at", "after_id",
    "total_negative_found",
}


def _b64encode(value: bytes) -> str:
    return base64.urlsafe_b64encode(value).decode("ascii").rstrip("=")


def _b64decode(value: str) -> bytes:
    padded = value + "=" * (-len(value) % 4)
    return base64.b64decode(padded, altchars=b"-_", validate=True)


def _valid_int(value: Any, *, minimum: int = 0) -> bool:
    return isinstance(value, int) and not isinstance(value, bool) and value >= minimum


def _validate_payload(payload: Any, now: int) -> dict[str, Any]:
    if not isinstance(payload, dict) or set(payload) != _EXPECTED_FIELDS:
        raise ValueError("invalid cursor")
    if payload["v"] != CURSOR_VERSION or isinstance(payload["v"], bool):
        raise ValueError("invalid cursor")
    if not _valid_int(payload["iat"]) or not _valid_int(payload["exp"], minimum=1):
        raise ValueError("invalid cursor")
    if payload["iat"] > now + 60 or payload["exp"] <= now:
        raise ValueError("invalid cursor")
    if not 0 < payload["exp"] - payload["iat"] <= CURSOR_TTL_SECONDS:
        raise ValueError("invalid cursor")
    if not _valid_int(payload["watermark_id"]):
        raise ValueError("invalid cursor")
    if not _valid_int(payload["after_id"], minimum=1):
        raise ValueError("invalid cursor")
    if payload["after_id"] > payload["watermark_id"]:
        raise ValueError("invalid cursor")
    if not _valid_int(payload["total_negative_found"]):
        raise ValueError("invalid cursor")
    timestamp = payload["after_created_at"]
    if not isinstance(timestamp, str) or len(timestamp) > 40:
        raise ValueError("invalid cursor")
    try:
        datetime.fromisoformat(timestamp)
    except ValueError as exc:
        raise ValueError("invalid cursor") from exc
    return payload


def encode_cursor(payload: dict[str, Any], secret: bytes) -> str:
    if len(secret) < MIN_SECRET_BYTES:
        raise ValueError("invalid cursor configuration")
    normalized = _validate_payload(payload, int(time.time()))
    body = json.dumps(normalized, separators=(",", ":"), sort_keys=True).encode("utf-8")
    body_part = _b64encode(body)
    signature = hmac.new(secret, body_part.encode("ascii"), hashlib.sha256).digest()
    return f"{body_part}.{_b64encode(signature)}"


def decode_cursor(token: str, secret: bytes, *, now: int | None = None) -> dict[str, Any]:
    if len(secret) < MIN_SECRET_BYTES or not isinstance(token, str) or len(token) > MAX_CURSOR_LENGTH:
        raise ValueError("invalid cursor")
    parts = token.split(".")
    if len(parts) != 2 or not all(parts):
        raise ValueError("invalid cursor")
    body_part, signature_part = parts
    try:
        signed_value = body_part.encode("ascii")
        provided_signature = _b64decode(signature_part)
        body = _b64decode(body_part)
        payload = json.loads(body.decode("utf-8"))
    except (ValueError, UnicodeError, json.JSONDecodeError):
        raise ValueError("invalid cursor") from None
    expected_signature = hmac.new(secret, signed_value, hashlib.sha256).digest()
    if not hmac.compare_digest(provided_signature, expected_signature):
        raise ValueError("invalid cursor")
    return _validate_payload(payload, int(time.time()) if now is None else now)


def new_cursor_state(watermark_id: int, *, now: int | None = None) -> dict[str, Any]:
    issued_at = int(time.time()) if now is None else now
    return {
        "v": CURSOR_VERSION,
        "iat": issued_at,
        "exp": issued_at + CURSOR_TTL_SECONDS,
        "watermark_id": watermark_id,
        "after_created_at": None,
        "after_id": None,
        "total_negative_found": 0,
    }
