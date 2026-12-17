"""Read-only, bounded candidate scans for the negative feedback endpoint."""

from __future__ import annotations

from .database import connect_mysql

SCAN_BATCH_SIZE = 100
# Legacy offset requests retain their existing work cap.
MAX_CANDIDATES_PER_REQUEST = 10_000
CURSOR_SCAN_LIMIT = 500

_CANDIDATE_FILTER = (
    "(sf.sentiment_label IS NULL "
    "OR TRIM(sf.sentiment_label) = '' "
    "OR LOWER(TRIM(sf.sentiment_label)) IN ('negatif', 'negative'))"
)

_CANDIDATES_SQL = (
    "SELECT sf.id, sf.student_id, sf.star_rating, sf.feedback_text, "
    "sf.sentiment_label, sf.created_at, u.name AS author "
    "FROM student_feedbacks AS sf "
    "LEFT JOIN users AS u ON sf.student_id = u.id "
    "WHERE " + _CANDIDATE_FILTER + " "
    "ORDER BY sf.created_at DESC, sf.id DESC LIMIT %s OFFSET %s"
)

_MAX_ID_SQL = "SELECT COALESCE(MAX(id), 0) AS watermark_id FROM student_feedbacks"

_CURSOR_FIRST_PAGE_SQL = (
    "SELECT sf.id, sf.student_id, sf.star_rating, sf.feedback_text, "
    "sf.sentiment_label, sf.created_at, u.name AS author "
    "FROM student_feedbacks AS sf "
    "LEFT JOIN users AS u ON sf.student_id = u.id "
    "WHERE " + _CANDIDATE_FILTER + " AND sf.id <= %s "
    "ORDER BY sf.created_at DESC, sf.id DESC LIMIT %s"
)

_CURSOR_NEXT_PAGE_SQL = (
    "SELECT sf.id, sf.student_id, sf.star_rating, sf.feedback_text, "
    "sf.sentiment_label, sf.created_at, u.name AS author "
    "FROM student_feedbacks AS sf "
    "LEFT JOIN users AS u ON sf.student_id = u.id "
    "WHERE " + _CANDIDATE_FILTER + " AND sf.id <= %s "
    "AND (sf.created_at < %s "
    "OR (sf.created_at = %s AND sf.id < %s)) "
    "ORDER BY sf.created_at DESC, sf.id DESC LIMIT %s"
)


class FeedbackScanner:
    """One connection per request; all operations are read-only and parameterized."""

    def __init__(self) -> None:
        self.connection = None
        self.cursor = None

    def __enter__(self) -> "FeedbackScanner":
        self.connection = connect_mysql()
        try:
            self.cursor = self.connection.cursor()
            self.cursor.execute("START TRANSACTION READ ONLY")
        except Exception:
            self.connection.close()
            self.connection = None
            raise
        return self

    def fetch(self, offset: int, limit: int) -> list[dict]:
        if self.cursor is None:
            raise RuntimeError("feedback scanner is not open")
        self.cursor.execute(_CANDIDATES_SQL, (limit, offset))
        return list(self.cursor.fetchall())

    def max_id(self) -> int:
        if self.cursor is None:
            raise RuntimeError("feedback scanner is not open")
        self.cursor.execute(_MAX_ID_SQL)
        row = self.cursor.fetchone()
        return int(row["watermark_id"]) if row else 0

    def fetch_after(
        self,
        watermark_id: int,
        after_created_at,
        after_id: int | None,
        limit: int,
    ) -> list[dict]:
        if self.cursor is None:
            raise RuntimeError("feedback scanner is not open")
        if after_created_at is None or after_id is None:
            self.cursor.execute(_CURSOR_FIRST_PAGE_SQL, (watermark_id, limit))
        else:
            self.cursor.execute(
                _CURSOR_NEXT_PAGE_SQL,
                (watermark_id, after_created_at, after_created_at, after_id, limit),
            )
        return list(self.cursor.fetchall())

    def has_candidates_after(
        self, watermark_id: int, after_created_at, after_id: int | None
    ) -> bool:
        return bool(self.fetch_after(watermark_id, after_created_at, after_id, 1))

    def __exit__(self, exc_type, exc_value, traceback) -> None:
        try:
            if self.cursor is not None:
                self.cursor.close()
        finally:
            if self.connection is not None:
                try:
                    self.connection.rollback()
                finally:
                    self.connection.close()
