# EXATUY - Adu Pintar Tanpa Ribet

> **Exatuy** — *Adu Pintar Tanpa Ribet*
> 
> Platform evaluasi kuis & exam mandiri untuk bimbingan belajar: bank soal, exam reader
> 1-per-1, dompet kuota 12 poin, presensi digital, papan pengumuman, transkrip nilai,
> pembayaran online (QRIS/VA), serta layanan Generative AI & Data Science.

---

## Tentang Exatuy

**Exatuy** adalah platform asesmen online modern untuk **Bimbel Mentari** — bimbingan
belajar UMKM dengan ±50 siswa aktif (SD & SMP) yang dibimbing oleh satu pengajar.
Aplikasi ini dibangun sebagai proyek Capstone **A26-CS007** dan juga dipakai sebagai
sarana evaluasi pada program **IDS Cyber Security Academy**.

Masalah operasional yang diselesaikan:

- **Penagihan & pembelian kuota** yang sebelumnya manual — kini lewat dompet poin 12/bulan
  dengan pembayaran online (QRIS / Virtual Account).
- **Pelacakan kuota sesi** (Google Meet & Exam) yang sering terlupa — dipotong otomatis
  dan tercatat pada ledger.
- **Pembuatan ujian** yang memakan waktu tiap ganti materi — bank soal + impor CSV.
- **Pembahasan soal yang tidak sempat diberikan** satu pengajar untuk 50 siswa — dijawab
  layanan AI (explainer + guardrails).

Dukungan jenjang: SD-1 s.d. SMP-9 (dan dapat dipakai untuk pelatihan umum).

---

## Fitur Utama

> Legenda: ✅ berjalan di produksi · ⚙️ tersedia tetapi nonaktif secara default · 🧩 modul lama (data masih ada, alur utama sudah digantikan)

### 📚 Bank Soal & Exam
- ✅ Kuis pilihan ganda & esai singkat; durasi + timer countdown dengan auto-submit
- ✅ Deadline per kuis (timezone WIB), acak urutan soal, tampil/sembunyikan pembahasan
- ✅ Gambar pada soal (maks **2 MB**, JPG/PNG/GIF/WebP) dari volume `uploads/`
- ✅ Target kuis per kelas/tag siswa; impor & ekspor soal via CSV
- ✅ Exam reader 1 soal per layar + panel navigator nomor soal
- ✅ Watermark layar ujian (token acak, **tanpa** data pribadi)

### 💳 Dompet Kuota (12 poin/bulan)
- ✅ Saldo maksimum 12 poin dengan `CHECK (quota_balance BETWEEN 0 AND 12)`
- ✅ Potong **1 poin** saat siswa memulai Exam (hanya untuk sesi baru)
- ✅ Potong **1 poin sekali per hari** saat membuka sesi Google Meet/Drive (masuk ulang gratis)
- ✅ Reset otomatis tanggal 1 pukul 00:00 WIB (scheduler + lazy-reset saat login)
- ✅ Ledger `quota_logs` (topup / exam / gmeet / monthly_reset) + badge & hitung mundur di navbar

### 💰 Pembayaran Online (QRIS / Virtual Account)
- ✅ Checkout paket 4 / 8 / 12 poin atau jumlah kustom (total ≤ 12)
- ✅ Halaman instruksi bayar: **payload QRIS** yang bisa dipindai atau **nomor VA**, plus tombol salin
- ✅ Konfirmasi pembayaran idempoten → transaksi `completed` + poin masuk dalam satu transaksi DB
- ✅ Webhook gateway dengan verifikasi `X-Webhook-Token` & idempotensi; API key disimpan terenkripsi **AES-256-GCM**
- ✅ Pengaturan pembayaran oleh pengajar (API key, token webhook, mode sandbox/live, harga per poin)
- ⚠️ Tanpa kredensial gateway, sistem berjalan dalam **mode simulasi** (QR/VA dibuat lokal, tombol "Saya sudah membayar" untuk demo)

### ✅ Presensi Digital
- ✅ Sesi presensi dengan kode unik; pengajar menandai Hadir / Terlambat / Alpa
- ✅ Aktivasi & penutupan sesi otomatis oleh scheduler
- ✅ Rekap kehadiran + **ekspor CSV**
- ⚠️ Presensi tidak memotong kuota — pemotongan terjadi saat Exam & akses Google Meet

### 📣 Papan Pengumuman
- ✅ Kategori sesuai PRD: **Info Exam**, **Jadwal GMeet**, **Tagihan & Kuota**, **Umum**
- ✅ Target audiens (semua/peserta/admin), target jenjang (ALL, SD-1..SMP-9), batas tampil
- ✅ Empty state "belum ada pengumuman" di dashboard siswa

### 🎥 Sesi Google Meet
- ✅ Pengajar membuat tautan di menu **Link Google Meet** (judul, URL, kelas, jenjang, jadwal)
- ✅ Siswa melihat daftar sesi yang relevan; tautan ditampilkan di halaman akses (bukan redirect)
- ✅ Hanya domain `meet.google.com` / `drive.google.com` / `docs.google.com` yang diterima

### 📖 Materi Belajar
- ✅ Kategori materi per jenjang & mata pelajaran; unggah/publikasi materi oleh pengajar
- ✅ Halaman baca materi untuk siswa, daftar materi terfilter kelas

### 📝 Nilai & Rapor
- ✅ Koreksi otomatis instan; transkrip nilai per siswa + filter mata pelajaran
- ✅ Ekspor rekap nilai ke CSV/Excel; pengajar dapat menyesuaikan skor

### 🏆 Gamifikasi
- ✅ Achievement & poin, leaderboard (dapat dipublikasikan/disembunyikan admin)

### 💵 Keuangan
- ✅ **Laporan Kas Masuk** per status (`Berhasil`/`Pending`/`Gagal`) + total nominal + ekspor CSV
- ✅ Pencatatan pengeluaran operasional dan ringkasan bulanan
- 🧩 Tagihan SPP lama & "paket sesi belajar" (tabel `invoices`, `session_packages`) masih tersimpan
  sebagai data, tetapi menu Paket Kuota sudah dihapus dan alur utama memakai dompet poin

### 💬 Chat
- ⚙️ Chat siswa ↔ pengajar tersedia (`ChatServlet`, tabel `chat_messages`), namun **nonaktif secara default**
  (`app_settings.chat_enabled = false`); admin dapat mengaktifkannya

### 🤖 AI & Data Science (microservice FastAPI)
- ✅ Klasifikasi **5 kelas intent** + routing (`/api/ai/chat`)
- ✅ **RAG** (FAISS/ChromaDB) atas materi kurikulum + explainer soal (`/api/ai/explain`)
- ✅ **Guardrails**: 14/14 prompt out-of-context + 5/5 prompt-injection ditolak
- ✅ Analisis sentimen ulasan (`/api/ai/sentiment`) dan analitik siswa berisiko remedial (`/api/ds/analytics`)
- ✅ Webhook Telegram/WhatsApp (opsional) & Swagger `/docs`

### 🔒 Keamanan
- ✅ BCrypt (`$2a$`) untuk password & PIN siswa (6 digit); lockout 5 percobaan gagal / 15 menit per IP + per akun
- ✅ Cookie sesi `Secure; HttpOnly; SameSite=Lax`, HSTS, CSP, `X-Frame-Options: DENY`
- ✅ CSRF token global (whitelist eksplisit + pembanding constant-time), rate limiting
- ✅ Seluruh query `PreparedStatement`; parameter ID dari klien diabaikan (memakai identitas sesi)
- ✅ Health-check `GET /health` (DB, scheduler, keterjangkauan AI service)

### 🚧 Belum tersedia (jangan diasumsikan ada)
- **Portal Orang Tua** — aplikasi hanya memiliki role `admin` dan `peserta`; orang tua
  menggunakan akun siswa atau menerima laporan cetak dari pengajar.
- Notifikasi tagihan/WhatsApp otomatis terjadwal (endpoint webhook AI tersedia, tetapi belum
  terhubung ke pengiriman pesan rutin).
- Aplikasi mobile native (aplikasi ini web responsif).

---

## Peran Pengguna

Aplikasi memiliki **dua role** di database (`users.role` = `admin` | `peserta`).
Peran "Pengajar" adalah akun `admin` dengan tag khusus (mis. `Pengajar`).

| Peran | Akses |
|-------|-------|
| **Owner / Admin** | Dashboard lengkap: kelola siswa & tag, kuota, transaksi, presensi, bank soal, pengumuman, materi, tautan Google Meet, laporan kas & keuangan, pengaturan pembayaran, audit log |
| **Pengajar** (admin + tag `Pengajar`) | Input presensi, buat kuis & impor soal, tautan Google Meet, lihat hasil & transkrip siswa, kirim email massal |
| **Siswa** (`peserta`) | Kerjakan exam (1 soal per layar), lihat nilai & transkrip, materi, presensi, achievement/leaderboard, beli kuota, buka sesi Google Meet, profil, chat (bila diaktifkan) |

> Orang tua/wali belum memiliki akun sendiri — lihat bagian "Belum tersedia".

---

## Technology Stack

| Komponen | Teknologi |
|----------|-----------|
| Backend | Java 11+, JSP, Servlet (Jakarta EE 10) |
| Server | Apache Tomcat 10.1 |
| Database | MySQL 8.0 (skema dimigrasikan lewat `sql/*.sql` idempoten) |
| Connection Pool | HikariCP |
| Frontend | HTML5, CSS3, Bootstrap 5 (aset lokal di `assets/vendor/`), Chart.js |
| Export | iText (PDF) + ekspor CSV/Excel |
| Build Tool | Maven |
| Container | Docker & Docker Compose (+ volume `uploads/`) |
| AI & DS Service | Python 3.11+ / FastAPI / scikit-learn |
| Vector Database | FAISS (default) / ChromaDB |
| LLM | Google Gemini API (`gemini-2.0-flash`) + fallback statis |
| Pengujian | JUnit 5 + Mockito (57 test) & pytest (70 test) |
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

# 3) terapkan migrasi + data demo (akun default & 2 contoh per fitur)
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
| `POST /api/ai/webhook/messaging` | Webhook Telegram Bot / WhatsApp Cloud API | `#22` |
| `GET /api/ds/analytics` | Topik tersulit + daftar siswa berisiko remedial | `#7` |
| `GET /health`, `GET /api/v1/health` | Health-check model, RAG, Gemini, MySQL | `#21` |
| `GET /docs` | OpenAPI/Swagger interaktif | `#31` |

### Definisi masalah AI

Siswa Bimbel Mentari belajar mandiri dan sering tidak paham **mengapa** jawabannya
salah, sementara satu pengajar membimbing ±50 siswa. Tujuannya: memberi
pembahasan instan yang kontekstual dengan Kurikulum Merdeka, menyaring pertanyaan
di luar konteks belajar, menyalurkan pertanyaan non-akademik ke modul yang tepat,
serta menandai siswa berisiko remedial sebelum evaluasi berikutnya.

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
(`numpy.default_rng(42)`) — **bukan data siswa asli** Bimbel Mentari, dan nama
disimpan anonim (`Siswa 01`). Keterbatasan utama: ukuran sampel kecil (50 siswa,
180 kalimat intent) sehingga interval kepercayaan lebar dan model rentan
overfitting pada kelas minoritas; kalibrasi ulang wajib dilakukan saat data asli
terkumpul. Kamus data lengkap ada di
[`ai-service/README.md` §9](ai-service/README.md#9-data-dictionary).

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

# 1) WAJIB: migrasi database (idempoten, aman diulang) sebelum demo
for f in sql/add_quota_wallet.sql sql/add_student_pin.sql \
         sql/migration_payment_cashin_quota.sql sql/reconcile_payment_settings.sql \
         sql/add_transaction_payment_details.sql sql/add_announcement_category_grade.sql \
         sql/add_meet_links.sql; do
  docker exec -i examora-mysql sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" examora_db' < "$f"
done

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
  membuat fitur baru (kuota, PIN, GMeet, kategori pengumuman, navbar baru) tidak muncul.
* `.env` (rahasia DB Sumopod/DSB.) tidak pernah di-commit; gunakan `.env.example`
  sebagai acuan.
* `EXATUY_ENCRYPTION_KEY` di `.env` **wajib** diisi (`openssl rand -base64 32`). Tanpa itu
  API key pembayaran tidak bisa disimpan maupun dibaca. API key yang tersimpan sebelum
  kunci ini diisi perlu diinput ulang di menu Pembayaran Online.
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
| [docs/CODE_REVIEW.md](docs/CODE_REVIEW.md) | Temuan QA & status perbaikan (F1–F12) |
| [docs/PRD.md](docs/PRD.md) | PRD lengkap + Lampiran D (rekonsiliasi arsitektur Opsi A, skema, kontrak API, status #1–#31) |

---

## License

MIT License — dibuat oleh [Re-xist](https://github.com/Re-xist)

---

**Exatuy** — Adu Pintar Tanpa Ribet
