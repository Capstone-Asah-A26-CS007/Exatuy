# Breakdown Task — Fitur Tambahan (Desember 2026)

> **Sifat dokumen:** Rencana & pembagian tugas. **Belum ada kode fitur yang dibangun**
> untuk item di bawah ini (kecuali disebutkan eksplisit "sudah dikerjakan").
> Melengkapi `GAP-ANALYSIS-PRD.md`, `ROADMAP.md`, dan `ROADMAP-BARU.md` yang sudah ada.

**Disusun:** Desember 2026, hasil audit kode (frontend, backend, keamanan) + diskusi
pembagian tugas tim.

---

## Ringkasan Fitur & PIC

| # | Fitur | PIC Utama | PIC Pendukung |
|---|---|---|---|
| 1 | Penilaian Esai Otomatis Berbasis AI | Fahri (backend), Andrian (endpoint AI) | Evan (dataset), Rizal (UI), Martin (QA) |
| 2 | Sertifikat/Piagam PDF Penyelesaian | Fahri (servlet) | Rizal (tombol unduh), Martin (QA) |
| 3 | UI/UX Audit & Perbaikan + Logo Exatuy | Rizal | Martin (QA) |
| 4 | Halaman Achievement Siswa | Fahri (endpoint), Rizal (UI) | Martin (QA) |
| 5 | Daftar Tindak Lanjut Ulasan Negatif | Andrian (endpoint), Rizal (kartu dashboard) | Martin (QA) |
| 6 | Dataset Bank Soal/Materi + QA Fungsional Lintas Fitur | Evan | Martin (QA) |
| 7 | Seed 15 User Demo (SD–SMP) + Jawaban Quiz Lengkap | Evan | Martin (QA) |

**Dihapus dari scope** (atas keputusan tim): Portal Orang Tua, Notifikasi WhatsApp/Telegram Terjadwal.

---

## 1. Penilaian Esai Otomatis Berbasis AI

**Masalah saat ini:** Soal esai dinilai **exact-match** string
(`SubmissionService.java` → `selectedAnswer.equalsIgnoreCase(question.getCorrectAnswer())`).
Jawaban benar dengan kalimat berbeda dianggap salah.

**Requirements (EARS):**
- SAAT siswa submit jawaban esai, MAKA SISTEM HARUS membandingkan makna jawaban dengan
  kunci jawaban via AI, bukan exact-match string.
- SAAT AI gagal/timeout, MAKA SISTEM HARUS fallback ke exact-match lama (tidak boleh
  gagal submit).
- SAAT skor AI meragukan (confidence rendah), MAKA SISTEM HARUS menandai jawaban untuk
  review manual pengajar.

**Design:**
- Endpoint baru di `ai-service`: `POST /api/ai/grade-essay` (jawaban siswa + kunci
  jawaban → skor 0-100 + alasan). Pola sama dengan `/api/ai/explain` yang sudah ada.
- `SubmissionService.java` memanggil endpoint baru untuk soal bertipe esai, fallback ke
  `equalsIgnoreCase` existing bila AI unreachable.
- Kolom baru `submissions.ai_graded`, `submissions.needs_review` untuk flagging.

**Tasks:**
- [ ] **Evan** — siapkan dataset contoh jawaban esai + kunci untuk validasi prompt
- [ ] **Andrian** — bangun endpoint `/api/ai/grade-essay` di `ai-service` (prompt Gemini
      + fallback statis)
- [ ] **Fahri** — ubah `SubmissionService.java` untuk panggil endpoint baru, migrasi SQL
      kolom `ai_graded`/`needs_review`, UI admin flag "perlu review" di
      `quiz-submissions.jsp`
- [ ] **Rizal** — tampilkan alasan AI grading di `exam-result.jsp` siswa + badge
      "ditinjau AI" bila relevan
- [ ] **Martin (QA)** — uji 20 kasus esai (benar beda kalimat, salah total, ambigu) +
      verifikasi fallback saat AI service dimatikan

---

## 2. Sertifikat/Piagam PDF Penyelesaian

**Masalah saat ini:** Gamifikasi & transkrip ada; sertifikat penyelesaian paket belum ada.

**Requirements (EARS):**
- SAAT siswa menyelesaikan seluruh quiz dalam satu paket kursus, MAKA SISTEM HARUS
  menyediakan tombol unduh sertifikat PDF.
- Sertifikat HARUS memuat nama siswa, nama kursus, tanggal selesai, dan tanda tangan
  digital pengajar (seperti transkrip yang sudah ada).
- SAAT siswa belum menyelesaikan semua quiz wajib, MAKA SISTEM HARUS menyembunyikan
  tombol unduh (bukan error).

**Design:**
- `CertificateServlet.java` baru, reuse iText 5 (sudah dipakai `ReceiptServlet`) +
  branding yang sudah ada di `TranscriptServlet` (`transcript_org_name`,
  `transcript_signature_path`).
- Logika "selesai paket" dari `Submission.isCompleted()` agregat per grup quiz.

**Tasks:**
- [ ] **Fahri** — bangun `CertificateServlet.java` (pola sama `ReceiptServlet`), logika
      cek kelengkapan paket quiz
- [ ] **Rizal** — tombol "Unduh Sertifikat" di `user/dashboard.jsp`/`exam-history.jsp`,
      hanya tampil saat eligible
- [ ] **Martin (QA)** — verifikasi: siswa belum selesai → tombol hilang; siswa lain →
      tidak bisa unduh sertifikat orang lain (403 sama seperti `ReceiptServlet`)

---

## 3. UI/UX Audit & Perbaikan + Logo Exatuy

**Masalah saat ini (temuan audit):**
- Ikon/teks tidak kontras di beberapa halaman (putih-di-putih, biru-di-biru).
- Tiga versi Bootstrap/Bootstrap Icons berbeda dipakai di berbagai halaman
  (`5.3.0`/`5.3.2`, ikon `1.10.0`/`1.11.1`).
- Tiga sistem CSS warna brand yang tidak selaras (`style.css`, `admin-style.css`,
  `handdrawn.css`).
- Logo Exatuy sebelumnya hanya ikon font generik `bi-mortarboard-fill`, bukan logo
  custom.

**Requirements (EARS):**
- SAAT pengguna membuka halaman mana pun, MAKA setiap ikon dan teks HARUS kontras
  terbaca terhadap latar belakangnya.
- SAAT palet warna dipakai di satu halaman, MAKA warna tersebut HARUS konsisten dengan
  tema brand Exatuy (biru `#3d7ebd` + oranye aksen).
- SAAT logo Exatuy ditampilkan di mana pun (navbar, sidebar, login, favicon), MAKA logo
  HARUS versi yang sama dan konsisten.

**Status:** Logo baru (`logo.svg`, `logo-icon.svg`, `favicon.svg`, dan varian PNG/ICO)
sudah didesain ulang (flat, biru brand, tanpa elemen hias berlebihan) dan dipasang di
navbar landing, sidebar admin, navbar siswa, dan halaman login — **belum di-commit**,
masih berupa perubahan lokal yang perlu direview tim sebelum merge.

**Tasks:**
- [ ] **Rizal** — audit visual seluruh halaman admin + user (screenshot tiap halaman,
      catat kontras rendah)
- [ ] **Rizal** — samakan versi Bootstrap/Bootstrap Icons di semua halaman (pilih satu
      versi)
- [ ] **Rizal** — hapus duplikasi sistem CSS, satukan sumber warna/font
- [ ] **Rizal** — review & finalisasi logo baru yang sudah dipasang (lokal, belum
      di-merge), sesuaikan bila ada revisi
- [ ] **Rizal** — verifikasi tidak ada rule CSS navbar/sidebar yang bentrok (background
      & teks warna sama)
- [ ] **Martin (QA)** — screenshot before/after tiap halaman untuk bukti verifikasi

---

## 4. Halaman Achievement Siswa

**Masalah saat ini:** Admin punya CRUD achievement penuh (`AchievementServlet`,
`admin/achievements.jsp`), tapi siswa tidak punya halaman untuk melihat achievement
miliknya sendiri. Dicatat resmi di README bagian "Belum tersedia".

**Requirements (EARS):**
- SAAT siswa membuka dashboard, MAKA SISTEM HARUS menampilkan daftar achievement yang
  sudah diraih beserta tanggal perolehannya.
- SAAT pengajar memberikan achievement baru ke siswa, MAKA siswa HARUS bisa melihatnya
  tanpa perlu admin memberi tahu manual.
- Halaman achievement siswa HARUS read-only.

**Design:**
- Endpoint baru `AchievementServlet?action=mine` (GET, role `peserta`) — reuse
  `AchievementDAO`, query filter `WHERE user_id = ?`.
- Halaman baru `user/achievements.jsp` (pola sama `user/transcript.jsp`).
- Tambah menu "Achievement" di `navbar.jspf` (array `_navMenu`).

**Tasks:**
- [ ] **Fahri** — tambah aksi `mine` di `AchievementServlet.java`, guard role `peserta`,
      pastikan tidak bisa akses achievement siswa lain
- [ ] **Rizal** — bangun `user/achievements.jsp` (reuse komponen visual dari
      `admin/achievements.jsp`)
- [ ] **Rizal** — tambah menu "Achievement" di `navbar.jspf`
- [ ] **Rizal** — widget ringkas (3-5 achievement terbaru) di `user/dashboard.jsp` +
      link "Lihat Semua"
- [ ] **Martin (QA)** — verifikasi isolasi data antar siswa + empty state yang jelas

---

## 5. Daftar Tindak Lanjut Ulasan Negatif

**Masalah saat ini:** Model sentimen sudah ada (macro F1 0.916), tapi ulasan negatif
hanya muncul sebagai statistik agregat, tidak ada daftar actionable untuk pengajar.

**Requirements (EARS):**
- SAAT ulasan siswa diberi label sentimen `negatif`, MAKA SISTEM HARUS menampilkannya
  di daftar terpisah untuk pengajar.
- SAAT pengajar membuka daftar ulasan negatif, MAKA SISTEM HARUS menampilkan nama
  siswa, isi ulasan, dan tanggal.
- Daftar ini HARUS otomatis terbarui tiap kali ada ulasan baru berlabel negatif.

**Design:**
- Endpoint baru di `ai-service`: `GET /api/ai/sentiment/negative-feedback` — filter
  dari tabel ulasan berdasarkan label sentimen, reuse model yang sudah dilatih.
- Tidak perlu tabel baru.

**Tasks:**
- [ ] **Andrian** — bangun endpoint `GET /api/ai/sentiment/negative-feedback` (filter
      ulasan negatif, urut terbaru, paginasi sederhana)
- [ ] **Rizal** — kartu/tabel "Perlu Ditindaklanjuti" di dashboard pengajar (reuse style
      `ai-sentiment-card.js`)
- [ ] **Martin (QA)** — verifikasi akses admin-only + urutan & dedup data benar

---

## 6. Dataset Bank Soal/Materi + QA Fungsional Lintas Fitur

**Masalah saat ini:** Korpus RAG masih 6 dokumen buatan developer. Perlu QA fungsional
nyata untuk 3 alur: upload materi, buat quiz bergambar, jawab quiz.

**Requirements (EARS):**
- SAAT dataset bank soal/materi diunggah, MAKA SISTEM HARUS memvalidasi skema sebelum
  disimpan ke korpus RAG.
- SAAT pengajar mengunggah materi belajar, MAKA SISTEM HARUS menyimpan file dan
  menampilkannya ke siswa tanpa error.
- SAAT pengajar membuat quiz bergambar, MAKA gambar HARUS tampil benar di admin dan
  saat siswa mengerjakan.
- SAAT siswa submit quiz, MAKA jawaban HARUS tersimpan dan skor HARUS muncul benar.

**Catatan penting (sudah diverifikasi, jangan bangun ulang):**
- `/AdminServlet?action=aiAnalytics` **bukan** halaman upload materi — itu untuk upload
  dataset analitik DS (CSV/JSON profil siswa, fitur `#24`).
- Modal upload materi **sudah ada dan berfungsi** di `admin/materi-admin.jsp` (backend
  `MateriServlet?action=create` terverifikasi). Fokus di sini adalah **QA fungsional**,
  bukan membangun ulang.

**Tasks:**
- [ ] **Evan** — Dataset Bank Soal & Materi Kurikulum Merdeka (Matematika & IPA, SD 3–6,
      SMP 7–9) dalam CSV/JSON
- [ ] **Evan** — kurasi FR-002 materi + bank soal untuk tim Rizal/Fahri
- [ ] **Evan** — verifikasi ulang validator `POST /api/ds/upload` dengan file nyata
- [ ] **Evan** — jalankan `python -m scripts.build_index` setelah dataset siap
- [ ] **Evan** — QA fungsional: upload materi (PDF/DOC/DOCX/JPG/PNG), verifikasi
      tampil ke siswa sesuai tag
- [ ] **Evan** — QA fungsional: quiz bergambar, verifikasi tampil di admin & saat siswa
      mengerjakan, cek batas ukuran file (ada 2 nilai berbeda di kode: `QuestionServlet`
      5MB vs `FileUploadUtil` 2MB — laporkan)
- [ ] **Evan** — QA fungsional: alur jawab quiz end-to-end (pilihan ganda + esai,
      termasuk karakter khusus `& = %`)
- [ ] **Evan** — laporkan semua temuan ke **Martin** untuk prioritisasi

---

## 7. Seed 15 User Demo (SD–SMP) + Jawaban Quiz Lengkap

**Tujuan:** Data nyata untuk uji leaderboard, transkrip, analitik AI/DS, dan
achievement — bukan baris kosong di database.

**Requirements (EARS):**
- SISTEM HARUS memiliki 15 akun siswa demo, tersebar di jenjang `SD-1` sampai `SMP-9`.
- SAAT setiap user demo dibuat, MAKA setiap user HARUS mengerjakan seluruh quiz yang
  tersedia untuk jenjangnya (submission `completed`, bukan `in_progress`).
- Skor HARUS bervariasi (40–95, tidak seragam) agar analitik AI (siswa berisiko
  remedial, topik tersulit) punya pola nyata.
- Password demo HARUS bcrypt, bukan plaintext.

**Design:**
- Pola idempoten sama seperti `sql/seed_demo_data.sql` (`INSERT ... ON DUPLICATE KEY
  UPDATE`).
- 15 user dibagi merata ke 9 jenjang (`SD-1`..`SMP-9`).
- Insert `submissions` (status `completed`) + `answers` per soal (variasi benar/salah)
  sesuai quiz yang relevan untuk jenjangnya.

**Tasks:**
- [ ] **Evan** — buat `sql/seed_15_students_by_grade.sql` idempoten: 15 user
      `role='peserta'`, `grade_level` tersebar `SD-1`..`SMP-9`, password bcrypt
- [ ] **Evan** — insert `submissions` status `completed` untuk semua quiz sesuai
      jenjang tiap user
- [ ] **Evan** — insert `answers` dengan variasi skor realistis (bukan seragam)
- [ ] **Evan** — verifikasi `GET /api/ds/analytics` menghasilkan data masuk akal
      setelah seed (ada siswa flagged, ada topik error rate tinggi)
- [ ] **Evan** — tandai jelas sebagai data simulasi (pola sama dataset DS lain yang
      sudah berlabel `dummy_data = true`)
- [ ] **Martin (QA)** — verifikasi leaderboard, transkrip, dan semua halaman terkait
      tampil benar tanpa error setelah seed dijalankan

---

## Urutan Pengerjaan Disarankan

1. **#7 Seed 15 user** — paling cepat, menyediakan data dasar untuk menguji semua fitur
   lain (termasuk fitur lama yang sudah ada).
2. **#2 Sertifikat PDF** — effort kecil, reuse infrastruktur iText matang.
3. **#4 Achievement Siswa** — menutup gap yang sudah lama tercatat di README.
4. **#1 Penilaian Esai AI** — nilai tertinggi untuk kualitas platform.
5. **#5 Tindak Lanjut Ulasan Negatif** — effort kecil, reuse model sentimen.
6. **#3 UI/UX Audit** dan **#6 Dataset + QA Fungsional** — berjalan paralel, tidak
   saling bergantung dengan item lain.
