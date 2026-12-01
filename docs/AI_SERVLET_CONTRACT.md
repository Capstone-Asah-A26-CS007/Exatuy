# Kontrak Frontend ke AiServlet

`AiServlet` adalah pintu resmi frontend Java ke layanan AI/DS (FastAPI), sesuai
PRD #29. Semua aksi dipanggil lewat **POST** ke `/AiServlet` dan selalu
mengembalikan **JSON**. CSRF berlaku: sertakan token seperti form lain
(`csrfToken` dari session, atau header `X-CSRF-Token` untuk AJAX).

Konvensi respons seragam:

```jsonc
{ "available": true,  /* false bila AI tidak terjangkau */
  "fallback": false,   /* true bila respons memakai fallback lokal */
  ... }                /* kolom dari FastAPI diteruskan apa adanya */
```

Saat `available:false`, selalu ada kunci `fallback:true` dan pesan fallback
yang aman ditampilkan. Kegagalan AI **tidak** memakai HTTP 500.

---

## 1. `explain` — pembahasan soal

**Request**

| Parameter | Tipe | Wajib | Keterangan |
|---|---|---|---|
| `action` | string | ya | `explain` |
| `question` | string | ya | teks soal (maks 4000 char) |
| `options` | array | tidak | daftar opsi (boleh berulang, dikirim `options=a&options=b`) |
| `studentAnswer` | string | tidak | jawaban siswa |
| `correctAnswer` | string | tidak | kunci jawaban |
| `subject` | string | tidak | mis. `Matematika` |
| `gradeLevel` | string | tidak | mis. `SD-4` |

**Response sukses** (kolom dari FastAPI):

```jsonc
{ "available": true, "fallback": false,
  "explanation": "…", "steps": ["…"], "sources": [
    { "doc_id": "…", "title": "…", "grade_level": "SD-4",
      "subject": "Matematika", "score": 0.87, "snippet": "…" } ],
  "provider": "gemini",   // "gemini" | "fallback"
  "cached": false,
  "degraded_reason": null }
```

**Response fallback** (AI mati):

```jsonc
{ "available": false, "fallback": true,
  "explanation": "Tutor AI sedang tidak dapat dihubungi. …" }
```

---

## 2. `chat` — chatbot dengan routing intent

**Request**

| Parameter | Tipe | Wajib | Keterangan |
|---|---|---|---|
| `action` | string | ya | `chat` |
| `message` | string | ya | pesan siswa (maks 2000 char) |
| `gradeLevel` | string | tidak | mis. `SD-4` |

Role, `user_id`, dan grade diteruskan `AiServlet` dari user yang login.

**Response sukses**:

```jsonc
{ "available": true, "fallback": false,
  "intent": "tanya_materi",       // tanya_materi | info_kuota_pembayaran | out_of_context | …
  "confidence": 0.93,
  "routed_to": "rag_llm",         // atau "backend_kuota", dll.
  "blocked": false,
  "guardrail_reason": null,
  "answer": "…",
  "sources": [ … ],               // sama seperti SourceChunk di atas
  "cached": false,
  "provider": "gemini" }
```

**Response fallback**:

```jsonc
{ "available": false, "fallback": true,
  "reply": "Maaf, asisten AI sedang tidak tersedia. Silakan coba lagi nanti." }
```

Catatan UI: jika `blocked:true` atau `intent:"out_of_context"`, tampilkan
`answer` sebagai penolakan sopan (bukan jawaban materi).

---

## 3. `sentiment` — label sentimen ulasan

**Request**

| Parameter | Tipe | Wajib | Keterangan |
|---|---|---|---|
| `action` | string | ya | `sentiment` |
| `texts` | array | ya | teks ulasan (boleh berulang, `texts=a&texts=b`) |

**Response sukses**:

```jsonc
{ "available": true, "fallback": false,
  "results": [
    { "text": "…", "label": "positif", "confidence": 0.98,
      "probabilities": { "positif": 0.98, "negatif": 0.02 } } ],
  "summary": { "total": 1, "positif": 1, "negatif": 0 } }
```

**Response fallback**:

```jsonc
{ "available": false, "fallback": true, "labels": [] }
```

---

## Kode error

| Kondisi | HTTP | Body |
|---|---|---|
| Belum login | 401 | `{ "available": false, "error": "Silakan masuk terlebih dahulu." }` |
| Aksi/parameter tidak valid | 400 | `{ "available": false, "error": "…" }` |

---

## Implementasi terkait

- `AiServiceClient.java` — klien HTTP ke FastAPI (timeout + fail-soft).
- `AiServlet.java` — endpoint `explain` / `chat` / `sentiment`.
- Skema kontrak FastAPI — `ai-service/app/schemas.py`.