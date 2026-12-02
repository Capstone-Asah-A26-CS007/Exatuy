#!/bin/bash
# =============================================================================
# create-task-issues.sh — buat issue GitHub berisi status task per anggota
# -----------------------------------------------------------------------------
# Membuat 1 issue tracking + 1 issue per anggota aktif, masing-masing memuat
# checklist sehingga jelas siapa yang belum selesai.
#
# Pemakaian:
#   GITHUB_TOKEN=<token> ./scripts/create-task-issues.sh
#
# Aman dijalankan berulang? TIDAK — setiap eksekusi membuat issue baru.
# Hapus/tutup issue lama secara manual bila perlu.
# =============================================================================
set -euo pipefail

REPO="${REPO:-Capstone-Asah-A26-CS007/Exatuy}"
API="https://api.github.com/repos/${REPO}/issues"
: "${GITHUB_TOKEN:?GITHUB_TOKEN wajib diisi}"

create_issue() {
  local title="$1" body="$2"
  local payload
  payload="$(python3 - "$title" "$body" <<'PY'
import json, sys
print(json.dumps({"title": sys.argv[1], "body": sys.argv[2]}))
PY
)"
  local out
  out="$(curl -s -m 30 -X POST "$API" \
      -H "Authorization: Bearer ${GITHUB_TOKEN}" \
      -H "Accept: application/vnd.github+json" \
      -d "$payload")"
  echo "$(printf '%s' "$out" | python3 -c 'import json,sys;d=json.load(sys.stdin);print(d.get("html_url") or d.get("message"))')"
}

echo "== Issue tracking =="
create_issue "📋 Tracking: Status Task Tim A26-CS007 (per anggota)" "$(cat <<'BODY'
Ringkasan status seluruh tugas (31 item gap analysis + temuan QA + roadmap) **per anggota aktif**.
Diperbarui berdasarkan verifikasi langsung ke repositori & produksi `https://exatuy.my.id`.

**Legenda:** ✅ selesai & terverifikasi · 🟡 sebagian · ❌ belum dikerjakan

| Anggota | Selesai | Belum |
|---|---|---|
| **Fahri** (`FS013B6Y1874`) | Semua itemnya (`#8`, `#9`, `#11`–`#15`, `#21`, `#23`, `#28`, `#29`, `#30`, FR-002 backend) | temuan **F7** (pesan error mentah) |
| **Rizal** (`FS335B6Y1938`) | `#10`, `#16`, `#17`, `#18`, `#19`, `#20`, `#24`, `#25`, `#27`, FR-002 UI | **UI AI/DS belum ada** (chatbot, grafik analitik, kartu sentimen, upload CSV), **F4** (CSV injection), **F6** (encode jawaban), **F15** (leaderboard kosong) |
| **Andrian** (`AE211B6Y0233`) | `#1`, `#4` (model), `#6`, `#26` | **`#5` form bintang 1–5 + tabel `student_feedbacks`** (P0 terakhir), `#4` agregasi dashboard, `#30` skema |
| **Evan** (`DS001B6Y0523`) | `#31` (data dictionary, dummy label, requirements DS), mesin `#7` di ai-service | **dataset Bank Soal/Materi**, **`POST /api/ds/upload`**, kurasi FR-002, integrasi korpus RAG |
| **Martin** (`AE340B6Y0165`) | Lead QA (`F1`–`F12`), `#2/#3/#6/#22/#29/#31`, deployment publik, `F13/F14`, `A2/A3`, `D16/D17`, uji end-to-end, **D18**, hardening keamanan (path traversal + spam), roadmap `B4/B5/A1/A4` | — (semua selesai ✅) |

Detail per orang ada pada issue terpisah (Rizal, Fahri, Andrian, Evan, Martin).

**Jalur kritis menuju demo (24–31 Des 2026):**
1. `#5` form ulasan bintang + `student_feedbacks` (Andrian) — P0 terakhir
2. F15 leaderboard dialihkan ke data lokal (Rizal) — halaman saat ini kosong
3. UI AI/DS (Rizal) — endpoint sudah siap
4. ~~Uji end-to-end + serah terima (Martin)~~ ✅ selesai — 0 error 500 lintas 3 peran
BODY
)"

echo "== Issue per anggota =="
create_issue "Rizal — sisa task UI AI/DS + temuan review (F4, F6, F15)" "$(cat <<'BODY'
**PIC:** Muhammad Rizal Anditama Nugraha (`FS335B6Y1938`)

### ✅ Sudah selesai & terverifikasi
- [x] `#10` UI pengaturan pembayaran + checkout kuota (QRIS/VA)
- [x] `#16` Laporan kas masuk per status + export CSV
- [x] `#17` Kategori pengumuman PRD + `target_grade`
- [x] `#18` Badge kuota `X / 12` + hitung mundur reset
- [x] `#19` Batas upload gambar soal **2 MB**
- [x] `#20` Empty state pengumuman & rekap nilai
- [x] `#24` zoom gambar soal · `#25` sinkronisasi `localStorage` · `#27` filter mata pelajaran
- [x] FR-002 UI materi belajar

### ❌ Belum selesai
- [ ] **UI AI/DS (4 komponen)** — endpoint sudah siap dipakai (`AiServlet` + `docs/AI_SERVLET_CONTRACT.md`):
  - [ ] widget/modal **Chatbot Tanya Tutor AI** di dashboard siswa (`POST /AiServlet action=chat`)
  - [ ] grafik **topik tersulit** + tabel **siswa berisiko remedial** (`GET /api/ds/analytics`)
  - [ ] form **unggah CSV/JSON analitik**
  - [ ] kartu ringkasan **sentimen** di dashboard pengajar (menunggu `student_feedbacks` dari Andrian)
- [ ] **F4** — CSV formula injection di `CashInReportServlet.escapeCSV` (nilai berawalan `= + - @` belum diblokir)
- [ ] **F6** — `selectedAnswer` belum di-encode di `take-exam.jsp` (pakai `URLSearchParams`); jawaban esai berisi `&`/`=` bisa rusak
- [ ] **F15 (P1)** — Leaderboard kosong: `LeaderboardServlet` mengambil data dari Google Sheets yang kini balas **401**; alihkan ke data lokal (`UserPointsDAO.getLeaderboard()`) atau jadikan URL konfigurasi + fallback lokal

### Catatan teknik
- Alert error leaderboard sudah diperbaiki agar tidak melebarkan halaman di ponsel (F14) — jangan dikembalikan ke pesan panjang tanpa `text-break`.
BODY
)"

create_issue "Fahri — sisa task: temuan F7 (pesan error mentah)" "$(cat <<'BODY'
**PIC:** Fahriaji Anjastrivinata (`FS013B6Y1874`)

### ✅ Sudah selesai & terverifikasi (seluruh item)
- [x] `#8` Backend pembayaran: API key AES-256-GCM, checkout, **webhook `X-Webhook-Token` + idempotensi**, kredit poin dalam satu transaksi
- [x] `#9` Gmail Auto-BCC 4 grup (batch 40) + pratinjau + templat
- [x] `#11` Dompet kuota maks 12 · `#12` auto-reset tgl 1 00:00 WIB + lazy reset · `#13` validasi top-up ≤ 12
- [x] `#14` potong 1 poin GMeet (1×/hari/tautan) · `#15` potong 1 poin Exam (sesi baru) + timer server
- [x] FR-002 backend materi + impor CSV bank soal
- [x] `#21` `GET /health` · `#23` login PIN siswa · `#28` pemetaan role
- [x] `#29` konektor Java↔FastAPI · `#30` migrasi skema MySQL
- [x] Perbaikan temuan review: **F1** (kunci enkripsi wajib), **F2/F3** (atomik & webhook), **F5** (CSRF), **F8** (PIN 6 digit + lockout per akun), **F9** (guard checkout)

### ❌ Belum selesai
- [ ] **F7** — `PaymentSettingsServlet` menampilkan `e.getMessage()` mentah ke pengguna ("Gagal membuat pesanan kuota: ..."); ganti pesan ramah + log detail di server

Tidak ada item PRD lain yang tersisa untukmu. Terima kasih — pekerjaanmu yang paling cepat selesai. 🎉
BODY
)"

create_issue "Andrian — sisa task P0: form bintang 1–5 + tabel student_feedbacks" "$(cat <<'BODY'
**PIC:** Ardiyan Dias Dwi Septiawan (`AE211B6Y0233`)

### ✅ Sudah selesai & terverifikasi
- [x] `#1` Quiz Explainer (Gemini, persona "Kakak Tutor Mentari") + fallback statis
- [x] `#4` model sentimen `positif`/`negatif` di `ai-service` (macro F1 0.916)
- [x] `#6` guardrails: 14/14 prompt out-of-context + 5/5 prompt-injection ditolak
- [x] `#26` caching pembahasan + fallback statis

### ❌ Belum selesai (ini P0 terakhir yang tersisa di seluruh proyek)
- [ ] **`#5` Form ulasan bintang 1–5 + field ulasan** setelah nilai exam muncul (`user/exam-result.jsp` + `FeedbackServlet`)
- [ ] **`#30` Tabel `student_feedbacks`** (`attempt_id`, `student_id`, `star_rating`, `feedback_text`, `sentiment_label`) — idempoten seperti `sql/*.sql` lainnya
- [ ] **`#4` agregasi dashboard**: endpoint ringkasan rata-rata bintang + persentase sentimen supaya Rizal bisa menampilkan kartu sentimen

### Kenapa ini jalur kritis
Tanpa tabel ini, kartu sentimen di dashboard pengajar (bagian UI AI/DS Rizal) tidak bisa dikerjakan,
sehingga dua item tersandera oleh satu pekerjaan ini.
BODY
)"

create_issue "Evan — sisa task: dataset bank soal/materi + validator upload DS" "$(cat <<'BODY'
**PIC:** Evan Gavrila Andri (`DS001B6Y0523`)

### ✅ Sudah selesai & terverifikasi
- [x] `#31` Data dictionary + pelabelan eksplisit `dummy_data = true` + keterbatasan model (di `ai-service/README.md`)
- [x] `#7` mesin analitik: LR vs RF (F1 0.825 vs 0.760; AUC 0.925 vs 0.852), FE before/after, anti-leakage (`sklearn.pipeline.Pipeline` per fold)
- [x] `requirements.txt` bagian Data Science

### ❌ Belum selesai
- [ ] **Dataset Bank Soal & Ringkasan Materi Kurikulum Merdeka** (Matematika & IPA, SD 3–6 & SMP 7–9) dalam CSV/JSON — korpus RAG saat ini masih berisi 6 dokumen ringkasan buatan pengembang
- [ ] **Kurasi FR-002** untuk dipakai Fitur Materi (Rizal/Fahri) dan bank soal
- [ ] **`POST /api/ds/upload`** — validator skema CSV/JSON pembaruan dataset dari dashboard pengajar (belum ada di `ai-service/app/main.py`)
- [ ] Integrasi dataset ke korpus RAG: setelah berkas tersedia, jalankan `python -m scripts.build_index` agar retrieval memakai materi kurikulum

### Dampak
Item ini menutup dua hal sekaligus: kualitas jawaban AI (RAG) dan widget analitik di dashboard pengajar.
BODY
)"

create_issue "Martin (Lead QA) — semua task selesai ✅" "$(cat <<'BODY'
**PIC:** Amin Sumartin (`AE340B6Y0165`)

### ✅ Sudah selesai & terverifikasi
- [x] Lead QA: review semua PR (temuan `F1`–`F12`) + verifikasi tiap PR tim (`#5`–`#17`): `mvn test` 62 lulus, deploy, uji live
- [x] Revisi `prd.md` (Lampiran D: arsitektur Opsi A, skema, kontrak API, status `#1`–`#31`), `README.md`, `requirements.txt`
- [x] `#2` intent ≥ 4 kelas (macro F1 0.9492) · `#3` RAG FAISS/ChromaDB (2 backend setara) · `#6` guardrails · `#22` webhook Telegram/WA · `#29` arsitektur hybrid · `#31` Swagger `/docs` + dokumentasi
- [x] Koordinasi deployment publik (`https://exatuy.my.id`, Cloudflare → VPS, hybrid Tomcat+FastAPI, `/health` ok)
- [x] Uji tampilan ponsel 390×844 (screenshot) + perbaikan `F13` (HTTP/1.1 agar body POST tidak hilang), `F14` (leaderboard melebar)
- [x] Perbaikan alur: `A2` lanjutkan ujian tertunda · `A3` QR kode absensi · `D16` backup terjadwal + **uji restore** · `D17` reset data demo aman
- [x] `docs/ROADMAP.md` — usulan fitur di luar 31 item

### ✅ Selesai pada putaran terakhir (bukti: `docs/CODE_REVIEW.md` §9)
- [x] **D18 — pisah hak owner vs pengajar di backend**: `User.isOwner()`, gate server `AdminServlet` (reset/settings/import), `PaymentSettingsServlet` owner-only, menu sidebar tersembunyi. **Bukti:** pengajar → **403**, owner → 200; menu sensitif hanya muncul untuk owner
- [x] **Verifikasi keamanan** `FileManagementServlet` → **path traversal diperbaiki** (canonical containment): traversal `../` → **404**, isi di luar `uploads/` tidak bocor · `TestimonialServlet` → guard **maks 1 ulasan / 24 jam** (2 POST → 1 baris)
- [x] **Uji end-to-end** (smoke) lintas 3 peran → **0 error 500**, 0 error kompilasi JSP. `mvn test` **67 lulus** (62 lama + 5 `UserRoleTest`)

### ✅ Selesai pada putaran kelima — fitur roadmap (bukti: `docs/CODE_REVIEW.md` §10)
- [x] **B4** aksi AI untuk soal sering salah — tombol "Bahas AI" per soal → `AiServlet action=explain`
- [x] **B5** daftar siswa pasif — `AdminServlet?action=inactiveStudents` + menu sidebar
- [x] **A1** lupa PIN self-service — `ForgotPinServlet` + tabel `pin_reset_tokens` (token SHA-256, sekali pakai, 30 menit)
- [x] **A4** kwitansi pembayaran PDF — `ReceiptServlet` (pemilik transaksi / admin saja)
- [x] Uji **end-to-end penuh**: login 3 peran → kuota dipotong 12→11 → kerjakan exam → submit → result → halaman lain — 0 error 500

### ❌ Belum selesai
- Tidak ada item Martin yang tersisa. ✅

> Catatan rilis: `https://exatuy.my.id` masih WAR lama — semua perubahan **ada di kode**, live setelah `examora.war` root diganti & `docker compose up -d --build tomcat`.
BODY
)"
