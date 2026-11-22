# GAP ANALYSIS — Exatuy vs PRD

> **Dokumen acuan:** `PRD.md` (Exatuy — Platform Evaluasi Kuis & Exam Mandiri, Bimbel Mentari, Tim A26-CS007)
> **Aplikasi yang diaudit:** `Exatuy-main/` (JSP/Servlet + Tomcat 10 + MySQL 8)
> **Tanggal audit:** 14 November 2026
> **Sifat dokumen:** Daftar kekurangan. **Tidak ada kode yang diubah** dalam audit ini.

---

## 0. Metode & Tingkat Keyakinan

| Aspek | Cara verifikasi |
|---|---|
| Fitur ada/tidak | Baca kode (`src/main/java`, `src/main/webapp`) + grep kata kunci provider/protokol |
| Entitas data | Query `information_schema` pada database `examora_db` yang berjalan |
| Alur berjalan | Baca jalur tulis (servlet → service → DAO) |

**Yang TIDAK diverifikasi:** klik manual seluruh flow di browser. Semua status di bawah
berbasis **kode dan skema database**, bukan uji end-to-end UI.

**Catatan penting soal PRD:** checklist di PRD §18 menandai semua Main/Side Quest `[x]`.
Itu aspirasi saat PRD ditulis, bukan bukti implementasi. Audit ini menguji ulang satu per
satu dan hasilnya berbeda jauh untuk Gen AI dan Data Science.

---

## 1. Ringkasan Kesesuaian

| Modul PRD | Status | Ringkas |
|---|---|---|
| FR-001 Exam Reader 1-per-1 + Timer + Auto-Grading | 🟢 **~85%** | Inti reader lengkap; potong kuota & GMeet tidak ada |
| FR-002 Paket Exam, Upload Soal Gambar/Teks, Timer | 🟢 **~90%** | Lengkap; storage masih lokal, bukan cloud |
| FR-003 Papan Pengumuman | 🟡 **~70%** | Ada, tapi model kategori/jenjang beda dari PRD |
| FR-004 Rekap Nilai Pengajar | 🟢 **~85%** | Transcript + filter + export CSV/Excel |
| FR-005 Gen AI (Explainer, Intent, RAG, Sentimen) | 🔴 **0%** | Tidak ada sama sekali |
| FR-006 Analitik & Prediksi Data Science | 🔴 **~10%** | Hanya statistik deskriptif, tanpa model |
| FR-007 Kuota 12 Poin + Sumopod + Auto-Reset | 🔴 **~15%** | Model kuota berbeda total; tanpa payment gateway |
| FR-008 Laporan Kas Masuk (Berhasil/Pending/Gagal) | 🔴 **~20%** | Yang ada income/expense manual |
| FR-009 Gmail Auto-BCC Bulk Email | 🔴 **0%** | Tidak ada |
| Supporting Features (§5.2) | 🟡 **~40%** | Navigator & auth ada; badge kuota, Telegram/WA, health tidak |

Persentase dihitung dari jumlah sub-requirement yang terpenuhi di tiap FR, bukan estimasi
beban kerja.

---

## 2. Status Detail per Functional Requirement

### FR-001 — Exam Reader 1-per-1, Timer, Navigasi Bebas, Auto-Grading

**Status: 🟢 ~85%**

| Sub-requirement | Status | Bukti |
|---|---|---|
| Tampilan 1 soal per layar | ✅ | `user/take-exam.jsp` — `currentQuestionIndex`, `loadQuestion(index)` |
| Soal diacak unik per akses | ✅ | `ExamServlet:583` — `submissionService.reshuffleQuestionOrder()` tiap page load |
| Flag acak per quiz | ✅ | `quiz.shuffle_questions` (`QuizService`) |
| Navigasi Next/Prev bebas (kosong/terisi) | ✅ | `take-exam.jsp` — `prevQuestion()` / `nextQuestion()` tidak memblokir soal kosong |
| Countdown timer dari server | ✅ | `take-exam.jsp:27` — `remainingTimeSeconds` dihitung server |
| Peringatan waktu < 5 menit | ✅ | `take-exam.jsp:1191` — `timeRemaining <= 300` → class `warning` |
| Auto-submit saat waktu habis | ✅ | `take-exam.jsp:1195` — `proceedWithSubmit()` saat `timeRemaining <= 0` |
| Simpan jawaban per soal ke server | ✅ | `take-exam.jsp:1096` — `saveAnswerToServer()` → `ExamServlet?action=saveAnswer` |
| Panel navigator nomor soal | ✅ | `take-exam.jsp:749` — `.question-nav` |
| Auto-grading + skor langsung | ✅ | `SubmissionService`, `exam-result.jsp` |
| **Potong 1 kuota saat mulai exam** | ❌ | Tidak ada pemotongan kuota di alur `ExamServlet` |
| **Akses GMeet dengan potong 1 poin** | ❌ | Tidak ada fitur GMeet sama sekali |
| Sinkronisasi `localStorage` saat offline | ❌ | Yang ada hanya `freezeTimer()` saat tab hidden/offline |

**Konsekuensi:** aturan bisnis inti PRD ("setiap sesi exam/GMeet memotong 1 poin") tidak
ditegakkan, sehingga kontrol pendapatan bulanan tidak berjalan.

---

### FR-002 — Manajemen Paket Exam, Upload Soal Gambar/Teks, Timer

**Status: 🟢 ~90%**

| Sub-requirement | Status | Bukti |
|---|---|---|
| CRUD paket exam | ✅ | `QuizServlet`, `admin/quiz-form.jsp`, `quiz-list.jsp` |
| Atur durasi timer (menit) | ✅ | `quiz.duration` di `QuizService` |
| Upload gambar soal | ✅ | `admin/question-form.jsp:77` — `enctype="multipart/form-data"`, field `questionImage` |
| Soal teks murni | ✅ | `questions.question_text` |
| Publikasi ke dashboard siswa | ✅ | `is_published` + `autoPublishScheduledQuizzes()` |
| Validasi MIME type gambar | ✅ | `QuestionServlet:49` — whitelist jpeg/png/gif/webp |
| Batas ukuran file 2 MB | ❌ | **`QuestionServlet:34` = 5 MB** (`MAX_FILE_SIZE = 1024*1024*5`). `FileUploadUtil` punya 2 MB, tapi jalur upload soal memakai 5 MB |
| Storage cloud (Supabase/Cloudinary) | ❌ | File disimpan lokal di volume `uploads/` |

---

### FR-003 — Papan Pengumuman

**Status: 🟡 ~70%**

Ada: `admin/information_board.jsp`, `InformationBoardDAO`, banner di `user/dashboard.jsp:212`.

| Sub-requirement PRD | Kondisi aktual |
|---|---|
| Kategori `Info Exam` / `Jadwal GMeet` / `Tagihan & Kuota` / `Umum` | ❌ Pakai `info_type` + `priority` (bukan kategori PRD) |
| `target_grade` (ALL, SD-3..SMP-9) | ⚠️ Ada `target_audience`, tapi bukan jenjang kelas |
| `is_active` + urut terbaru | ✅ |
| Empty state "Belum ada pengumuman baru hari ini" | ❌ | `user/dashboard.jsp:209` — section disembunyikan total saat kosong, tanpa pesan |

**Konsekuensi:** targeting per jenjang kelas seperti yang diminta PRD belum bisa dilakukan,
dan siswa tidak mendapat konfirmasi apa pun saat belum ada pengumuman.

---

### FR-004 — Dashboard Rekapitulasi & Monitoring Nilai

**Status: 🟢 ~85%**

| Sub-requirement | Status | Bukti |
|---|---|---|
| Tabel rekap nilai real-time | ✅ | `admin/transcript.jsp`, `TranscriptServlet` |
| Filter (kelas/mapel/pencarian) | ⚠️ | Ada filter `tag`, `user`, dan sort; filter mata pelajaran tidak ada |
| Export CSV / Excel | ✅ | `TranscriptServlet:289-379` — `exportToCSV()` |
| Kartu statistik KPI | ✅ | `admin/statistics.jsp` (Chart.js) |
| Empty state + tombol reset filter | ❌ | `admin/transcript.jsp` tidak punya pesan kosong; hanya flag `hasActiveFilter` |

---

### FR-005 — Generative AI (Quiz Explainer, Intent Routing, Sentimen, RAG)

**Status: 🔴 0% — TIDAK ADA**

Hasil grep pada `src/main/java` dan `src/main/webapp`:

| Komponen | Hasil |
|---|---|
| Gemini / OpenAI / Anthropic / LLM client | ❌ tidak ada (hanya class `ApiKey` untuk API key internal app) |
| Quiz Explainer AI | ❌ tidak ada |
| Klasifikasi intent ≥4 kelas | ❌ tidak ada |
| Routing per intent | ❌ tidak ada |
| RAG (ChromaDB/FAISS/embedding) | ❌ tidak ada |
| Model sentimen `positif`/`negatif` | ❌ tidak ada |
| Tabel `student_feedbacks` | ❌ tidak ada di database |
| Form ulasan siswa setelah exam | ❌ tidak ada |
| Guardrails penolakan out-of-context | ❌ tidak ada |
| Caching + fallback explanation | ❌ tidak ada |

Yang ada hanya `ans.getExplanation()` — pembahasan **statis** yang diisi pengajar, bukan
AI.

---

### FR-006 — Dasbor Analitik & Prediksi Data Science

**Status: 🔴 ~10% — hanya deskriptif, bukan prediktif**

| Sub-requirement | Status | Bukti |
|---|---|---|
| Distribusi nilai & grafik | ✅ | `admin/statistics.jsp` |
| Tingkat kesulitan soal | ✅ | `admin/question-analytics.jsp` — label Mudah/Sedang/Sulit |
| Prediksi siswa berisiko remedial | ❌ | Tidak ada model ML |
| Feature engineering (`topic_error_rate`, `avg_time_per_question`, `speed_accuracy_index`, `mastery_status`) | ❌ | Tidak ada |
| Perbandingan ≥2 model (LR vs RF) | ❌ | Tidak ada |
| Evaluasi before/after feature engineering | ❌ | Tidak ada |
| Unggah dataset CSV untuk analitik | ⚠️ | Ada import CSV soal, bukan dataset DS |
| Label eksplisit data dummy + dokumentasi keterbatasan | ❌ | Tidak ada |

---

### FR-007 — Kuota 12 Poin, Sumopod, Auto-Reset Bulanan

**Status: 🔴 ~15% — model berbeda, bukan sekadar belum selesai**

| Sub-requirement | Status | Bukti |
|---|---|---|
| **Konsep kuota** | ⚠️ **BERBEDA** | `quota_tracker` = `total_sesi` / `sisa_sesi` per paket sesi belajar, bukan dompet poin bulanan |
| Batas maksimal 12 poin | ❌ | Tidak ada constraint/validasi 12 |
| Konfigurasi API Key Sumopod | ❌ | `payment_settings` tidak ada; grep "sumopod" = 0 hasil |
| Checkout + `payment_link_url` | ❌ | Tidak ada |
| Webhook `payment.completed/failed/expired` | ❌ | Tidak ada |
| Enkripsi AES-256 API key | ❌ | Tidak ada |
| Harga dummy per poin yang bisa diubah admin | ❌ | Tidak ada |
| Auto-reset tanggal 1 00:00 WIB | ❌ | Scheduler hanya absensi + publish quiz |
| Fail-safe lazy-reset saat login | ❌ | Tidak ada |
| Tabel `transactions` & `quota_logs` | ❌ | Tidak ada (yang ada `invoices` manual & `point_transactions`) |

**Konsekuensi:** dua aturan bisnis inti PRD — "maks 12 poin/bulan" dan "hangus tiap tanggal
1" — tidak dapat ditegakkan sama sekali. Ini bukan penambahan kecil, tapi penggantian
model kuota.

---

### FR-008 — Laporan Kas Masuk (Berhasil / Pending / Gagal)

**Status: 🔴 ~20%**

| Sub-requirement | Status | Bukti |
|---|---|---|
| 3 kartu ringkasan status pembayaran | ❌ | Tidak ada |
| Filter status + periode + pencarian invoice | ⚠️ | `billing-list.jsp` ada list invoice, tanpa ringkasan status |
| Tabel transaksi berstatus `completed/pending/failed` | ❌ | Status invoice beda konsep (verifikasi manual oleh admin) |
| Export CSV laporan kas | ⚠️ | Export ada di transcript, belum di finance |
| Income/expense manual | ✅ | `FinanceServlet`, `finance-summary.jsp`, `expenses` |

**Konsekuensi:** laporan kas yang diminta adalah rekap **per status transaksi pembayaran**,
sedangkan yang ada adalah pencatatan pemasukan/pengeluaran manual. Bukan fitur yang sama.

---

### FR-009 — Auto-Bulk Email Reminder (Gmail Auto-BCC)

**Status: 🔴 0% — TIDAK ADA**

| Komponen | Hasil |
|---|---|
| Tautan `mail.google.com/mail/?view=cm&bcc=...` | ❌ grep "bcc" / "mail.google.com" = 0 hasil |
| 4 grup penerima (tagihan, kuota habis, pengingat exam, modul baru) | ❌ |
| Pratinjau penerima | ❌ |
| Batching maks 40 email/tautan | ❌ |
| SMTP sending (`EmailService`) | ⚠️ Ada service SMTP, tapi bukan alur BCC grup yang diminta |

---

### Supporting Features (§5.2 PRD)

| # | Fitur | Status | Catatan |
|---|---|---|---|
| 1 | Autentikasi siswa & pengajar | 🟡 | Ada (`LoginServlet`, bcrypt), tapi **email + password**, bukan email + PIN |
| 2 | Badge kuota `8 / 12 Poin` + countdown reset | ❌ | Tidak ada |
| 3 | Panel navigator nomor soal | ✅ | `take-exam.jsp:749` |
| 4 | Webhook Telegram / WhatsApp Cloud API | ❌ | grep "telegram/whatsapp" = 0 hasil (selain CSS icon) |
| 5 | Health-check endpoint | ❌ | Tidak ada |

---

## 3. TODOLIST — Prioritas

### 🔴 P0 — Wajib PRD, belum ada sama sekali

| # | Item | FR |
|---|---|---|
| 1 | Layanan Gen AI: quiz explainer ramah anak (persona "Kakak Tutor Mentari") | FR-005 |
| 2 | Klasifikasi intent ≥4 kelas + logika routing + `out_of_context` | FR-005 |
| 3 | RAG pipeline (ChromaDB/FAISS + materi Kurikulum Merdeka SD/SMP) | FR-005 |
| 4 | Model sentimen ulasan siswa (`positif`/`negatif`) + agregasi dashboard | FR-005 |
| 5 | Form + tabel ulasan siswa setelah exam (`student_feedbacks`) | FR-005 |
| 6 | Guardrails: tolak ≥10 prompt out-of-context | FR-005 |
| 7 | Dasbor analitik & prediksi siswa berisiko remedial (LR vs RF) + feature engineering + before/after | FR-006 |
| 8 | Integrasi Sumopod: API key terenkripsi, checkout, webhook, harga dummy | FR-007 |
| 9 | Gmail Auto-BCC 4 grup + pratinjau + batching | FR-009 |
| 10 | Halaman pengaturan pembayaran (API key, webhook token, mode, harga) | FR-007 |

### 🟠 P1 — Ada/diminta, tapi aturan bisnis belum sesuai

| # | Item | Kondisi sekarang |
|---|---|---|
| 11 | Dompet kuota maks 12 poin/bulan | `quota_tracker` berbasis paket sesi (`total_sesi`/`sisa_sesi`) |
| 12 | Auto-reset saldo tanggal 1 00:00 WIB + fail-safe lazy-reset | Scheduler hanya absensi & publish quiz |
| 13 | Validasi pembelian agar saldo ≤ 12 | Tidak ada |
| 14 | Akses GMeet dengan potong 1 poin | Fitur GMeet tidak ada |
| 15 | Potong 1 poin saat mulai exam | Tidak ada pemotongan di `ExamServlet` |
| 16 | Laporan kas masuk per status (Berhasil/Pending/Gagal) + export | Yang ada income/expense manual |
| 17 | Kategori pengumuman sesuai PRD + `target_grade` | Pakai `info_type`/`priority`/`target_audience` |
| 18 | Badge sisa kuota di header siswa | Tidak ada |
| 19 | Batas upload gambar soal 2 MB | `QuestionServlet:34` memakai **5 MB** |
| 20 | Empty state pengumuman siswa & rekap nilai | Section disembunyikan tanpa pesan saat data kosong |

### 🟡 P2 — Supporting & polish

| # | Item |
|---|---|
| 21 | Health-check endpoint `GET /health` (DB + scheduler) |
| 22 | Webhook Telegram Bot / WhatsApp Cloud API |
| 23 | Login PIN siswa (PRD: email + PIN) |
| 24 | Zoom/preview gambar soal di Exam Reader |
| 25 | Sinkronisasi jawaban `localStorage` saat koneksi terputus |
| 26 | Caching pembahasan AI + fallback statis saat rate limit Gemini |
| 27 | Filter mata pelajaran pada rekap nilai |
| 28 | Pemetaan istilah role `peserta`/`admin` → `student`/`teacher` (catatan, bukan cacat) |

### ⚙️ Keputusan Arsitektur — bukan todo, tapi percabangan

| # | Isu | Konsekuensi |
|---|---|---|
| 29 | **Stack berbeda**: PRD = React/Vite + Express + PostgreSQL + FastAPI; aplikasi = JSP/Servlet + Tomcat + MySQL | Tidak ada REST API `/api/v1/...`, JWT, validasi Joi, Swagger. Semua fitur P0 di atas perlu dibangun dengan pendekatan berbeda |
| 30 | **Model data berbeda**: PRD = UUID + PostgreSQL; aplikasi = INT auto-increment + MySQL | Tabel `announcements`, `quiz_attempts`, `student_feedbacks`, `payment_settings`, `transactions`, `quota_logs` tidak ada padanan langsung |
| 31 | **Dokumen AI/DS**: PRD minta tabel perbandingan model, penanganan class imbalance, data dictionary di README | Belum ada artefak apa pun |

**Dua opsi:**
- **(A)** Tetap di stack Java. Bangun fitur PRD di atasnya; Gen AI & DS sebagai service
  Python/FastAPI terpisah yang dipanggil dari servlet.
- **(B)** Migrasi ke stack PRD (React/Express/Postgres/FastAPI). Sesuai dokumen, tapi
  praktis menulis ulang aplikasi.

---

## 4. Catatan Penutup

- Item P0 #1–#9 adalah **differentiator** yang dinilai di checklist Asah 2026 (Gen AI &
  Data Science). Tanpa itu, aplikasi hanya memenuhi Full-Stack Main Quest.
- FR-001 (reader 1-per-1, shuffle, timer, auto-submit) adalah bagian terkuat dan sudah
  sesuai PRD — tidak perlu dibangun ulang.
- Semua item di daftar ini **belum dikerjakan**. Menunggu keputusan A atau B sebelum
  eksekusi.
