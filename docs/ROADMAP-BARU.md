# Roadmap Baru — Usulan Fitur Tambahan (di luar Gap Analysis & ROADMAP)

Dokumen ini mencatat usulan **fitur/alur tambahan** untuk Exatuy yang muncul dari
pembacaan ulang kode (130 file Java, ~36k LOC) dan penelusuran langsung ke sumber
(`controller/`, `service/`, `dao/`, `webapp/`, `ai-service/`).

Tujuannya melengkapi, **bukan menggantikan**, dua dokumen yang sudah ada:

| Dokumen | Isi | Status |
|---|---|---|
| `GAP-ANALYSIS-PRD.md` | 31 item gap vs PRD (#1–#31) | sebagian besar sudah dikerjakan |
| `docs/ROADMAP.md` | Usulan A1–E5 (alur buntu, belajar, AI lanjutan, operasional, utang teknis) | sebagian sudah selesai |

Item di bawah ini **belum tercantum di kedua dokumen di atas** (kecuali ditandai
"perluasan"). Kode bernomor `R…` agar tidak bentrok dengan penomoran lama.

**Keterangan usaha:** **S** = ≤ 1 hari · **M** = 1–3 hari · **L** = > 3 hari

---

## Ringkasan yang sudah kuat (jangan dibangun ulang)

Exam reader 1-per-1 + timer server + auto-submit, dompet kuota 12 poin + ledger,
pembayaran online (QRIS/VA) + webhook terverifikasi, presensi digital + QR,
AI service (intent `#2`, RAG `#3`, guardrails `#6`, sentimen `#4`, analitik `#7`),
arena, gamifikasi, health-check `/health`, backup DB terjadwal + uji restore.
Fondasi ini sudah lebih lengkap dari rata-rata capstone.

---

## 1. Prioritas utama (nilai tinggi, belum ada di roadmap lama)

| # | Fitur | Masalah saat ini | Bukti di kode | Usaha |
|---|---|---|---|---|
| R1 | **Penilaian esai otomatis berbasis rubrik (AI)** | Soal "esai singkat" dinilai **exact-match** — jawaban benar dengan kalimat berbeda dianggap salah | `service/SubmissionService.java:235` → `selectedAnswer.equalsIgnoreCase(question.getCorrectAnswer())`. Gateway AI + fallback statis sudah tersedia | M |
| R2 | **Telemetri integritas ujian di sisi server** | Anti-contek 100% klien (JS bisa dimatikan); tidak ada jejak di server. Risiko tinggi untuk ujian IDS Cyber Security Academy | Blokir copy/paste & deteksi DevTools **hanya di browser** (`take-exam.jsp`); tidak ada pencatatan pelanggaran ke DB | M |
| R3 | **PWA + ujian mode offline (service worker)** | Siswa SD/SMP sering kehabisan kuota / sinyal putus | `assets/img/site.webmanifest` ada, **tanpa service worker**; jawaban disimpan per soal ke server, tak ada antrean offline → jawaban bisa hilang | M |
| R4 | **Privasi data anak & kepatuhan UU PDP** | Aplikasi menyimpan data anak SD/SMP; belum ada consent orang tua, masa retensi, hak hapus, ekspor data pribadi | Tidak ada menu/data-retention/consent; nama tampil di leaderboard | M |
| R5 | **Bank soal → pemetaan Capaian Pembelajaran (CP/TP) + mastery per tujuan** | Menutup lingkaran analitik DS: bukan cuma "nilai rendah", tapi "belum kuasai TP ini" | `admin/question-analytics.jsp` punya tingkat kesulitan, **tak ada** relasi soal ↔ tujuan pembelajaran | M |

## 2. Pengalaman belajar

| # | Fitur | Catatan | Usaha |
|---|---|---|---|
| R6 | **Mode latihan pengulangan berjarak (spaced repetition)** dari soal yang sering salah | Perluasan C2 — bukan sekadar "rekomendasi", tapi mesin kartu ulang berbasis error rate | M |
| R7 | **Tanya-jawab berutas per soal (diskusi kelas)** | Chat yang ada **1-on-1** (`ChatServlet` / `chat_messages`); belum ada diskusi publik ter-thread per soal | M |
| R8 | **Baca-soal (text-to-speech) & font ramah disleksia** | Menyasar siswa SD; D5 baru sebatas `aria-label` | S |
| R9 | **Sertifikat/piagam PDF penyelesaian paket** | Gamifikasi ada, e-rapor B2 direncanakan — sertifikat penyelesaian belum | S |

## 3. Operasional & skala

| # | Fitur | Catatan | Usaha |
|---|---|---|---|
| R10 | **Langganan kuota berulang (auto-renew)** | Checkout sekarang sekali bayar; dompet 12 poin/bulan cocok untuk auto-debit terjadwal | M |
| R11 | **Web Push / notifikasi lonceng asli (PWA)** | A6 = lonceng in-app, A5 = email; push browser belum | M |
| R12 | **Manajemen kelas/kelompok + multi-pengajar** | Model role masih `enum('admin','peserta')` (satu pengajar); D3 hanya memisah owner vs pengajar | L |
| R13 | **Impor massal siswa dari CSV + onboarding PIN** | **Perlu diverifikasi** apakah `admin/users.jsp` sudah punya impor; bila belum, cepat | S |
| R14 | **Pencarian teks penuh (materi + bank soal)** | Saat ini hanya AI-RAG yang "tahu" isi materi; siswa belum bisa search | M |

## 4. Keamanan & platform

| # | Fitur | Catatan | Usaha |
|---|---|---|---|
| R15 | **2FA untuk akun pengajar/owner** | Login masih 1 faktor (email+sandi / PIN) | M |
| R16 | **Analisis pengecoh (distractor analysis) soal** | Menyempurnakan `difficulty_index` yang sudah ada di question-analytics | S |
| R17 | **LTI 1.3 / SCORM** agar bisa dipasang di LMS sekolah | Opsional, di luar cakupan capstone | L |
| R18 | **Auto-deploy (GitHub Actions)** | Sama dengan E4 — sekadar ditegaskan ulang | M |

---

## Catatan penting (bukan fitur baru, tapi menghambat rilis)

| ID | Temuan | Dampak |
|---|---|---|
| **F15** | Leaderboard menarik data dari **Google Sheets yang kini balas 401** (`LeaderboardServlet.DEFAULT_CSV_URL`) | Halaman leaderboard kosong/error saat demo. `UserPointsDAO.getLeaderboard()` sudah tersedia sebagai sumber lokal — **paling mendesak** |
| **F4** | CSV formula injection (`=`, `+`, `-`, `@`) di `CashInReportServlet` / `TranscriptServlet` | File ekspor berbahaya dibuka di Excel |
| **F6** | `selectedAnswer` tidak di-encode saat simpan jawaban (`take-exam.jsp`) | Jawaban esai berisi `&`, `+`, `=`, `%` rusak — tersimpan salah tanpa error |
| **F7** | Pesan exception mentah tampil ke pengguna (`PaymentSettingsServlet`) | Membocorkan detail internal |

Ketiganya (F4/F6/F7) masih berstatus **belum** di `docs/CODE_REVIEW.md`.

---

## Rekomendasi urutan pengerjaan

1. **F15** — leaderboard self-host (risiko demo langsung).
2. **R1 + R4** — dua celah paling menonjol di mata juri: penilaian esai & privasi anak.
3. **R2** — bila ingin memperkuat tema Cyber Security.
4. **R5 / R11 / R13** — nilai cepat setelah fondasi di atas beres.
5. Sisanya menyusul sesuai waktu.

---

**Dibuat:** 2 Desember 2026 — dari pembacaan kode `Exatuy-main` (commit `be90a21`, di belakang `origin/main` `d4de7a4`).
**Sifat:** usulan. Tidak ada kode yang diubah saat penyusunan dokumen ini.
