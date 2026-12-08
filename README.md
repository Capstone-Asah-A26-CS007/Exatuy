# EXATUY - Adu Pintar Tanpa Ribet

> **Exatuy** — *Adu Pintar Tanpa Ribet*
>
> Platform asesmen online untuk **bimbel, tempat les, kursus, dan lembaga
> pelatihan/sertifikasi**: bank soal, exam reader 1-per-1, dompet kuota 12 poin,
> presensi digital, papan pengumuman, materi belajar, transkrip nilai,
> pembayaran online (QRIS/VA), serta layanan Generative AI & Data Science.

---

## Tentang Exatuy

**Exatuy** adalah platform evaluasi kuis & exam **multi-lembaga** — dirancang untuk
bimbel, tempat les, kursus, hingga lembaga pelatihan/sertifikasi, baik yang
dijalankan oleh satu pengajar maupun tim. Dukungan jenjang **SD-1 s.d. SMP-9**
(dan dapat dipakai untuk pelatihan umum). Dibangun sebagai proyek Capstone
**A26-CS007** dan juga dipakai sebagai sarana evaluasi pada program **IDS Cyber
Security Academy**.

> Bimbel Mentari (bimbel UMKM ±50 siswa) adalah salah satu **pengguna awal**, bukan
> batasan platform. Seluruh teks antarmuka bersifat umum dan dapat dipakai lembaga lain.

Masalah operasional yang diselesaikan:

- **Penagihan & pembelian kuota** manual → dompet poin 12/bulan dengan pembayaran
  online (QRIS / Virtual Account).
- **Pelacakan kuota sesi** (Google Meet & Exam) yang sering terlupa → dipotong
  otomatis dan tercatat pada ledger.
- **Pembuatan ujian** yang memakan waktu → bank soal + impor CSV + dataset
  Kurikulum Merdeka siap pakai.
- **Pembahasan soal** yang tidak sempat diberikan pengajar → layanan AI
  (explainer + guardrails).
- **Ulasan & mutu pembelajaran** → form ulasan bintang + analisis sentimen.

---

## Fitur Utama

> Legenda: ✅ berjalan · ⚙️ tersedia tetapi nonaktif secara default · 🧩 modul lama · 🚧 belum ada

### 📚 Bank Soal & Exam
- ✅ Kuis pilihan ganda & esai singkat; durasi + timer countdown dengan auto-submit
- ✅ Deadline per kuis (timezone WIB), acak urutan soal, tampil/sembunyikan pembahasan
- ✅ Gambar pada soal (maks **2 MB**, JPG/PNG/GIF/WebP) dari volume `uploads/`
- ✅ Target kuis per kelas/tag siswa; impor & ekspor soal via CSV
- ✅ Exam reader 1 soal per layar + panel navigator nomor soal
- ✅ Watermark layar ujian (token acak, **tanpa** data pribadi)
- ✅ Dataset **Bank Soal Kurikulum Merdeka** (56 soal, SD 3–6 & SMP 7–9) siap diimpor

### 👥 Kelola Siswa & Tag
- ✅ CRUD siswa, tag/kelas, impor CSV, reset sandi/PIN, retake kuis
- ✅ Halaman **Siswa Pasif** — daftar siswa tidak aktif ≥ N hari + aksi "Ingatkan"

### 💳 Dompet Kuota (12 poin/bulan)
- ✅ Saldo maksimum 12 poin dengan `CHECK (quota_balance BETWEEN 0 AND 12)`
- ✅ Potong **1 poin** saat siswa memulai Exam (hanya untuk sesi baru)
- ✅ Potong **1 poin sekali per hari** saat membuka sesi Google Meet/Drive (masuk ulang gratis)
- ✅ Reset otomatis tanggal 1 pukul 00:00 WIB (scheduler + lazy-reset saat login)
- ✅ Ledger `quota_logs` (topup / exam / gmeet / monthly_reset) + badge & hitung mundur di navbar

### 💰 Pembayaran Online (QRIS / Virtual Account)
- ✅ Checkout paket 4 / 8 / 12 poin atau jumlah kustom (total ≤ 12)
- ✅ Halaman instruksi bayar: **payload QRIS** yang bisa dipindai atau **nomor VA**, plus tombol salin
- ✅ Opsi **transfer manual** (unggah bukti + konfirmasi admin)
- ✅ Konfirmasi pembayaran idempoten → transaksi `completed` + poin masuk dalam satu transaksi DB
- ✅ Webhook gateway dengan verifikasi `X-Webhook-Token` & idempotensi; API key disimpan terenkripsi **AES-256-GCM**
- ✅ Halaman pengaturan pembayaran oleh **owner** (API key, token webhook, mode sandbox/live, harga per poin)
- ✅ **Kwitansi PDF** per transaksi (`ReceiptServlet`, hanya pemilik/admin)
- ⚠️ Tanpa kredensial gateway, sistem berjalan dalam **mode simulasi** (QR/VA dibuat lokal, tombol "Saya sudah membayar" untuk demo)

### ✅ Presensi Digital
- ✅ Sesi presensi dengan kode unik (+ QR); pengajar menandai Hadir / Terlambat / Alpa
- ✅ Aktivasi & penutupan sesi otomatis oleh scheduler
- ✅ Rekap kehadiran + **ekspor CSV**
- ⚠️ Presensi tidak memotong kuota — pemotongan terjadi saat Exam & akses Google Meet

### 📣 Papan Pengumuman
- ✅ Kategori **Info Exam**, **Jadwal GMeet**, **Tagihan & Kuota**, **Umum**
- ✅ Target audiens (semua/peserta/admin), target jenjang (ALL, SD-1..SMP-9), batas tampil
- ✅ Empty state "belum ada pengumuman" di dashboard siswa

### 📖 Materi Belajar
- ✅ Kategori materi per jenjang & mata pelajaran; unggah/publikasi materi oleh pengajar
- ✅ Halaman baca materi untuk siswa, daftar materi terfilter kelas
- ✅ Dataset **14 modul ringkasan materi Kurikulum Merdeka** (Matematika & IPA, SD 3–6 & SMP 7–9)

### 🗂️ Kelola File
- ✅ Siswa: daftar & unduh file (publik atau miliknya sendiri)
- ✅ Admin: halaman **Kelola Files** (unggah/hapus/atur publikasi)

### 🎮 Arena Quiz (real-time)
- ✅ Kuis kompetitif live: pengajar membuat sesi + kode unik, peserta bergabung
- ✅ Soal tampil serentak, skor otomatis (jawaban benar × kecepatan), leaderboard langsung
- ✅ Host dapat memulai/mengakhiri sesi; hasil sesi tersimpan (`docs/ARENA.md`)

### 🎥 Sesi Google Meet
- ✅ Pengajar membuat tautan di menu **Link Google Meet** (judul, URL, kelas, jenjang, jadwal)
- ✅ Siswa melihat daftar sesi yang relevan; tautan ditampilkan di halaman akses (bukan redirect)
- ✅ Hanya domain `meet.google.com` / `drive.google.com` / `docs.google.com` yang diterima

### 📝 Nilai & Rapor
- ✅ Koreksi otomatis instan; transkrip nilai per siswa + filter mata pelajaran
- ✅ Ekspor rekap nilai ke CSV/Excel; pengajar dapat menyesuaikan skor

### 🏆 Gamifikasi & Leaderboard
- ✅ Achievement & poin (dikelola pengajar melalui menu **Achievements**)
- ✅ **Leaderboard berbasis nilai quiz** yang dikerjakan, **ditampilkan per Tag**, dengan
  **filter tag + pencarian nama/email**; publikasi diatur admin (Pengaturan)

### ⭐ Ulasan Siswa (pasca-exam) & Sentimen
- ✅ Form ulasan **bintang 1–5 + teks** setelah ujian selesai (`student_feedbacks`)
- ✅ Agregasi sentimen (`positif`/`negatif`) pada dashboard pengajar
  (`SentimentSummaryService`)
- ⏳ Pembatasan **1 ulasan/bulan** + jendela minggu terakhir bulan — belum (tercatat sebagai issue)

### 💬 Testimonial ("Kata Mereka")
- ✅ Siswa mengirim testimonial dari dashboard; admin memoderasi (publish/tolak)
- ✅ Testimonial terbit hanya tampil di halaman depan **bila ada** (kalau kosong, bagian ini tidak dirender)

### 💵 Keuangan
- ✅ **Laporan Kas Masuk** per status (`Berhasil`/`Pending`/`Gagal`) + total nominal + ekspor CSV
- ✅ Pencatatan pengeluaran operasional dan ringkasan bulanan
- 🧩 Tagihan SPP lama & "paket sesi belajar" (tabel `invoices`, `session_packages`) masih tersimpan
  sebagai data; alur utama memakai dompet poin

### 💬 Chat
- ⚙️ Chat siswa ↔ pengajar tersedia (`ChatServlet`, tabel `chat_messages`), namun **nonaktif secara default**
  (`app_settings.chat_enabled = false`); admin dapat mengaktifkannya

### 🤖 AI & Data Science (microservice FastAPI)
- ✅ Klasifikasi **5 kelas intent** + routing (`/api/ai/chat`)
- ✅ **RAG** (FAISS/ChromaDB) atas materi kurikulum — korpus **20 dokumen** (termasuk Kurikulum Merdeka)
- ✅ **Guardrails**: 14/14 prompt out-of-context + 5/5 prompt-injection ditolak
- ✅ Analisis sentimen ulasan (`/api/ai/sentiment`) dan analitik siswa berisiko remedial (`/api/ds/analytics`)
- ✅ **Unggah dataset analitik** `POST /api/ds/upload` (validasi skema CSV/JSON)
- ✅ Webhook Telegram/WhatsApp (opsional) & Swagger `/docs`

### 🔒 Keamanan
- ✅ BCrypt (`$2a$`) untuk password & PIN siswa (6 digit); lockout 5 percobaan gagal / 15 menit per IP + per akun
- ✅ Cookie sesi `Secure; HttpOnly; SameSite=Lax`, HSTS, CSP, `X-Frame-Options: DENY`
- ✅ CSRF token global (whitelist eksplisit + pembanding constant-time), rate limiting
- ✅ Seluruh query `PreparedStatement`; parameter ID dari klien diabaikan (memakai identitas sesi)
- ✅ **Lupa PIN self-service** (`ForgotPinServlet`, token sekali pakai via email; mode demo bila email belum dikonfigurasi)
- ✅ Health-check `GET /health` (DB, scheduler, keterjangkauan AI service)

### 🚧 Belum tersedia (jangan diasumsikan ada)
- **Portal Orang Tua** — aplikasi hanya memiliki role `admin` dan `peserta`; orang tua
  menggunakan akun siswa atau menerima laporan cetak dari pengajar.
- **Notifikasi terjadwal otomatis** (WhatsApp/email tagihan rutin) — endpoint webhook AI
  tersedia, tetapi belum terhubung ke pengiriman pesan berkala.
- **Halaman Achievement untuk siswa** — menu lama dihapus; untuk saat ini achievement
  dikelola pengajar.
- Aplikasi mobile native (aplikasi ini web responsif).

---

## Peran Pengguna

Aplikasi memiliki **dua role** di database (`users.role` = `admin` | `peserta`).
Peran "Pengajar" adalah akun `admin` dengan tag khusus (mis. `Pengajar`); peran
"Owner" adalah `admin` dengan tag `Owner` (hak tertinggi: kredensial pembayaran & reset data).

| Peran | Akses |
|-------|-------|
| **Owner** (admin + tag `Owner`) | Semua menu, termasuk **Pembayaran Online** (kredensial) & **Pengaturan** (reset data) |
| **Pengajar** (admin non-owner) | Kelola quiz/soal, siswa, presensi, materi, Files, Arena, GMeet, pengumuman, testimonial, nilai, kas, email massal |
| **Siswa** (`peserta`) | Kerjakan exam (1 soal per layar), nilai & transkrip, materi, presensi, leaderboard, ulasan, beli kuota, sesi Google Meet, profil, chat (bila diaktifkan) |

> Orang tua/wali belum memiliki akun sendiri — lihat bagian "Belum tersedia".

---

## Technology Stack

| Komponen | Teknologi |
|----------|-----------|
| Backend | Java 11+, JSP, Servlet (Jakarta EE 10) |
| Server | Apache Tomcat 10.1 |
| Database | MySQL 8.0 (skema dimigrasikan lewat `sql/*.sql` idempoten) |
| Connection Pool | HikariCP |
| Frontend | HTML5, CSS3, Bootstrap 5 (**CDN jsDelivr**; salinan lokal ada di `assets/vendor/`), Chart.js |
| Tema | Krayon hand-drawn (`handdrawn.css`) + font Google **Nunito / Architects Daughter / Caveat** |
| Export | iText (PDF) + ekspor CSV/Excel |
| Build Tool | Maven |
| Container | Docker & Docker Compose (+ volume `uploads/`) |
| AI & DS Service | Python 3.11+ / FastAPI / scikit-learn |
| Vector Database | FAISS (default) / ChromaDB |
| LLM | Google Gemini API (`gemini-2.0-flash`) + fallback statis |
| Pengujian | JUnit 5 + Mockito (**94 test**) & pytest (**~84 test**) |
| Edge / TLS | Cloudflare (HTTPS, HSTS) → origin Tomcat |

---

## Quick Start

```bash
git clone https://github.com/Capstone-Asah-A26-CS007/Exatuy.git
cd Exatuy

# 1) siapkan konfigurasi (JANGAN commit .env)
cp .env.example .env          # isi MYSQL_ROOT_PASSWORD, MYSQL_DATABASE, MYSQL_USER, MYSQL_PASSWORD
                              # opsional: EXATUY_ENCRYPTION_KEY (wajib bila memakai pembayaran online)

# 2) jalankan Tomcat + MySQL
docker compose up -d          # tunggu MySQL healthy (±20 detik)

# 3) terapkan migrasi + data demo (akun default, dataset kurikulum, dll.)
for f in sql/*.sql; do
  docker exec -i examora-mysql sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" examora_db' < "$f"
done

# 4) (opsional) AI & DS service — Swagger di http://localhost:8090/docs
docker compose --profile ai up -d ai-service
```

Akses aplikasi: **http://localhost:8888** · akun demo ada di tabel di bawah.

> Catatan: `sql/*.sql` bersifat idempoten (aman dijalankan berulang). Urutannya tidak ketat.

---

## Default Accounts

| Role | Email | Password |
|------|-------|----------|
| Owner | owner@belajarku.id | Admin123! |
| Pengajar | pengajar@belajarku.id | Guru123! |
| Siswa Demo | siswa@belajarku.id | Siswa123! |

---

## AI & Data Science Service (FastAPI)

Arsitektur **hybrid (Opsi A)**: aplikasi inti tetap Java JSP/Servlet + Tomcat 10,
sedangkan seluruh kebutuhan Generative AI dan Data Science dilayani microservice
Python terpisah di folder **`ai-service/`** melalui REST API.

```bash
cd ai-service
python3 -m venv .venv && .venv/bin/pip install -r requirements.txt
.venv/bin/python -m scripts.train_intent     # latih & bandingkan 3 model intent
.venv/bin/python -m scripts.ds_pipeline      # dataset 50 siswa sintetis + LR vs RF
.venv/bin/python -m scripts.build_index      # bangun indeks RAG dari data/knowledge
.venv/bin/uvicorn app.main:app --port 8000   # Swagger: http://localhost:8000/docs

# atau lewat Docker (profil opsional, stack utama tidak terpengaruh)
docker compose --profile ai up -d ai-service
```

### Fitur & endpoint

| Endpoint | Fungsi | Item |
|---|---|---|
| `POST /api/ai/chat` | Klasifikasi intent ≥ 4 kelas + routing + jawaban RAG | `#2` |
| `POST /api/ai/explain` | Pembahasan soal salah dengan persona "Kakak Tutor Mentari" | `#1` |
| `POST /api/ai/sentiment` | Sentimen ulasan siswa `positif`/`negatif` + agregasi | `#4` |
| `POST /api/ds/upload` | Validasi & unggah dataset analitik (CSV/JSON) | `#24` |
| `POST /api/ai/webhook/messaging` | Webhook Telegram Bot / WhatsApp Cloud API | `#22` |
| `GET /api/ds/analytics` | Topik tersulit + daftar siswa berisiko remedial | `#7` |
| `GET /health`, `GET /api/v1/health` | Health-check model, RAG, Gemini, MySQL | `#21` |
| `GET /docs` | OpenAPI/Swagger interaktif | `#31` |

### Definisi masalah AI

Siswa belajar mandiri dan sering tidak paham **mengapa** jawabannya salah, sementara
seorang pengajar membimbing banyak siswa. Tujuannya: memberi pembahasan instan yang
kontekstual dengan Kurikulum Merdeka, menyaring pertanyaan di luar konteks belajar,
menyalurkan pertanyaan non-akademik ke modul yang tepat, serta menandai siswa
berisiko remedial sebelum evaluasi berikutnya.

### Perbandingan model NLP (Macro F1, data evaluasi terpisah 60 baris)

| Model | Macro F1 | Accuracy | Hyperparameter |
|---|---|---|---|
| TF-IDF word + Logistic Regression | 0.9314 | 0.9333 | `C=0.5`, n-gram (1,2) |
| **TF-IDF word + Linear SVC** *(dipilih)* | **0.9492** | **0.9500** | `C=3.0`, n-gram (1,2) |
| TF-IDF char_wb + Complement NB | 0.9119 | 0.9167 | `alpha=0.25` |

**Class imbalance:** `class_weight='balanced'` pada model linear + `ComplementNB`
sebagai pembanding; distribusi kelas dipantau pada laporan
`ai-service/reports/intent_model_comparison.json`.
**Hyperparameter tuning:** `GridSearchCV` (`scoring='f1_macro'`, 3-fold) hanya
pada data latih; evaluasi memakai berkas terpisah.
**Prediksi remedial (DS):** Random Forest unggul atas Logistic Regression
(F1 0.825 vs 0.760; ROC-AUC 0.925 vs 0.852) dengan *feature engineering*
meningkatkan F1 LR dari 0.760 → 0.779 dan ROC-AUC 0.852 → 0.870.

### Data dummy & keterbatasan

Seluruh dataset (intent, ulasan, profil 50 siswa) adalah **data sintetis** berlabel
eksplisit `dummy_data = true`, dibangkitkan dengan simulasi statistik ber-seed
(`numpy.default_rng(42)`) — **bukan data siswa asli**, dan nama disimpan anonim
(`Siswa 01`). Keterbatasan utama: ukuran sampel kecil (50 siswa, 180 kalimat intent)
sehingga interval kepercayaan lebar dan model rentan overfitting pada kelas
minoritas; kalibrasi ulang wajib dilakukan saat data asli terkumpul. Kamus data
lengkap ada di [`ai-service/README.md` §9](ai-service/README.md#9-data-dictionary).

### Guardrails

Dua lapis: leksikon 8 kategori out-of-context + deteksi prompt-injection, lalu
lapis model intent dengan ambang keyakinan `0.35`. Pengujian otomatis menolak
**14/14** prompt out-of-context dan 5/5 prompt-injection sambil memastikan 8
pertanyaan sah tetap lolos (`ai-service/tests/test_guardrails.py`). Bila Gemini
kena rate limit/timeout, sistem menyajikan pembahasan statis dari materi
(`degraded_reason` terisi).

Dokumentasi teknis lengkap, kontrak JSON, dan data dictionary: **`ai-service/README.md`**.

---

## Deployment Publik

**URL produksi:** `https://exatuy.my.id` (Cloudflare → VPS ini; origin Tomcat di port `8888`).

```bash
cd Exatuy-main

# 1) WAJIB: migrasi database (semua idempoten, aman diulang) sebelum deploy
for f in sql/*.sql; do
  docker exec -i examora-mysql sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" examora_db' < "$f"
done
# Termasuk migrasi terbaru: add_pin_reset_tokens.sql, migration_student_feedbacks.sql,
# seed_kurikulum_merdeka_fr002.sql

# 2) build WAR terbaru lalu deploy
docker run --rm -v "$PWD":/app -w /app -v /root/.m2:/root/.m2 \
  maven:3.9-eclipse-temurin-11 mvn -B package -DskipTests
cp target/examora.war examora.war
docker compose up -d --build tomcat     # downtime ±10–20 detik

# 3) AI & DS service (opsional, untuk fitur AI penuh)
docker compose --profile ai up -d --build ai-service
# Swagger: http://<host>:8090/docs  (di VPS ini 8000/8001/8002 sudah terpakai)
```

Verifikasi setelah deploy:

```bash
curl -s https://exatuy.my.id/health | python3 -m json.tool   # status, DB, scheduler, AI
curl -s -o /dev/null -w '%{http_code}\n' https://exatuy.my.id/common/login.jsp
```

Catatan operasional:

* `examora.war` di root repo **harus** lebih baru dari commit terakhir — WAR lama
  membuat fitur baru tidak muncul.
* `.env` (rahasia DB/pembayaran) tidak pernah di-commit; gunakan `.env.example` sebagai acuan.
* `EXATUY_ENCRYPTION_KEY` di `.env` **wajib** diisi (`openssl rand -base64 32`). Tanpa itu
  API key pembayaran tidak bisa disimpan maupun dibaca.
* Health-check memantau DB, scheduler reset kuota, dan keterjangkauan AI service;
  `ai_service.reachable: false` **bukan** kegagalan aplikasi (fitur AI bersifat opsional).

---

## Kontribusi, Kode Etik & Keamanan

| Dokumen | Isi |
|---|---|
| [CONTRIBUTING.md](CONTRIBUTING.md) | Cara menyiapkan lingkungan, gaya kode, alur migrasi DB, checklist PR, dan proses review |
| [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md) | Standar perilaku kontributor (adaptasi Contributor Covenant 2.1), termasuk larangan membagikan data siswa |
| [SECURITY.md](SECURITY.md) | Cara melaporkan kerentanan secara privat, cakupan, kontrol keamanan yang diterapkan, dan riwayat perbaikan |
| [LICENSE](LICENSE) | MIT License |
| [docs/CODE_REVIEW.md](docs/CODE_REVIEW.md) | Temuan QA & status perbaikan (F1–F12 + D18/keamanan) |
| [docs/ROADMAP.md](docs/ROADMAP.md) · [docs/ROADMAP-BARU.md](docs/ROADMAP-BARU.md) | Usulan fitur & roadmap |
| [docs/PRD.md](docs/PRD.md) | PRD lengkap + Lampiran D (rekonsiliasi arsitektur Opsi A, skema, kontrak API, status #1–#31) |

---

## License

MIT License — dibuat oleh [Re-xist](https://github.com/Re-xist)

---

**Exatuy** — Adu Pintar Tanpa Ribet
