# Roadmap & Usulan Fitur (di luar 31 item Gap Analysis)

Dokumen ini mencatat usulan **fitur/alur tambahan** yang muncul saat pengujian
aplikasi sehari-hari (QA, pentest, dan uji tampilan ponsel). Item di sini **bukan**
bagian dari 31 item gap analysis yang sudah dibagi ke tim, tetapi melengkapi alur
yang masih "buntu" bagi pengguna akhir.

**Sumber usulan:** hasil QA & verifikasi produksi (login, ujian, kuota, pembayaran,
presensi, pengumuman, leaderboard, AI gateway) — bukan daftar teoritis.

Keterangan usaha: **S** = ≤ 1 hari, **M** = 1–3 hari, **L** = > 3 hari.

---

## A. Alur yang masih buntu (prioritas utama)

| # | Fitur | Masalah saat ini | Usaha | Aset yang sudah ada |
|---|---|---|---|---|
| A1 | **Lupa sandi/PIN self-service** ✅ *selesai* | `ForgotPinServlet` + tabel `pin_reset_tokens` (token SHA-256, sekali pakai, 30 menit) + tautan email; halaman `common/forgot-pin.jsp` & `reset-pin.jsp` | M | Email massal (BulkEmail), token CSRF, tabel `users` |
| A2 | **Lanjutkan ujian yang tertunda** ✅ *selesai* | Jawaban disimpan per soal, tapi sebelumnya tidak ada tombol lanjut setelah refresh/HP mati | S | `Submission.isInProgress()`, timer server, `shouldChargeQuota()` |
| A3 | **QR kode sesi presensi** ✅ *selesai* | Siswa mengetik kode 6 karakter manual (rawan salah, terutama anak SD) | S | `session_code`, `qrcode.min.js` (sudah di-vendor), `?code=` prefill |
| A4 | **Kwitansi pembayaran (PDF)** ✅ *selesai* | `ReceiptServlet` (iText 5) mengunduh kwitansi per `orderId`; hanya pemilik transaksi / admin (bukti: PDF 200, siswa lain → 403) | S |
| A5 | **Pengingat tagihan/kuota terjadwal** | Grup email BCC dipicu manual | M | `notification_templates`, `notification_queue`, scheduler Java |
| A6 | **Notifikasi dalam aplikasi (lonceng)** | Siswa hanya tahu pengumuman/tagihan/kuota kalau membuka dashboard | M | `information_board`, `quota_logs`, `invoices`,`notification_queue` |

## B. Pengalaman belajar

| # | Fitur | Masalah saat ini | Usaha |
|---|---|---|---|
| B1 | **Kalender kelas** | Jadwal tersebar di sesi presensi, link GMeet, dan deadline kuis | M |
| B2 | **Rapor PDF per periode** | Transkrip & ekspor CSV ada; rapor berkop bimbel belum | S (iText sudah dipakai) |
| B3 | **Progress baca materi** | `view_count` ada, tapi pengajar tidak tahu siapa yang belum membaca | M |
| B4 | **Tindak lanjut soal sering salah** ✅ *selesai* | Tombol **"Bahas AI"** per soal di `question-analytics.jsp` → modal `AiServlet?action=explain` (jawaban RAG nyata) | S |
| B5 | **Daftar siswa pasif** ✅ *selesai* | `AdminServlet?action=inactiveStudents` + `UserDAO.findInactiveStudents(days)` + halaman + menu sidebar + aksi "Ingatkan" | S |

## C. AI & Data Science lanjutan

| # | Fitur | Nilai | Usaha |
|---|---|---|---|
| C1 | Generator draf soal dari materi (RAG → soal + kunci) | Menghemat penyusunan bank soal | M |
| C2 | Rekomendasi belajar per siswa (topik terlemah → materi + latihan) | Menutup lingkaran analitik DS | M |
| C3 | Ulasan negatif → daftar tindak lanjut pengajar | Sentimen tidak berhenti sebagai statistik | S |
| C4 | Ringkasan mingguan untuk pengajar (risiko, kuota, tagihan, ulasan) | Pengajar tunggal perlu satu pandangan | M |

## D. Operasional, keamanan, dan kesiapan serah terima

| # | Item | Alasan | Usaha |
|---|---|---|---|
| D1 | **Backup DB terjadwal + retensi + uji restore** ✅ *selesai* | `scripts/backup-db.sh` + `scripts/verify-restore.sh` + cron harian; restore terverifikasi | S |
| D2 | **Reset data demo yang aman** ✅ *selesai* | `scripts/reset-demo-data.sh` (preview → backup → whitelist → `--confirm`) | S |
| D3 | **Pemisahan hak owner vs pengajar** ✅ *selesai* | `User.isOwner()` + gate server di `AdminServlet`/`PaymentSettingsServlet`; menu sensitif disembunyikan dari pengajar (bukti: pengajar → 403, owner → 200) | M |
| D4 | **Kebijakan PIN** | Larangan PIN berurutan (123456) & masa berlaku opsional | S |
| D5 | **Aksesibilitas** | Banyak tombol ikon tanpa `aria-label`; ukuran huruf/kontras untuk siswa SD | M |
| D6 | **Upload dari kamera ponsel** | Bila siswa perlu mengirim foto tugas | S |
| D7 | **Halaman status publik** | `/health` sudah ada; versi publik ringkas berguna saat demo | S |

## E. Utang teknis yang perlu dipantau

| # | Item | Catatan |
|---|---|---|
| E1 | F4/F6/F7 di `docs/CODE_REVIEW.md` | Belum diperbaiki (CSV injection, encode `selectedAnswer`, pesan error mentah) |
| E2 | F14 Leaderboard belum responsif | Overflow 311 px pada viewport 390 px; penyebab belum teridentifikasi (kemungkinan elemen absolute/pseudo) |
| E3 | `DBUtil` fallback `change_me` & `server.xml` `changeit` | Bukan rahasia aktif, tapi sebaiknya dibersihkan |
| E4 | Auto-deploy | Deploy masih manual (`mvn package` → `docker compose up -d --build tomcat`); kandidat GitHub Actions |
| E5 | Uji integrasi HTTP antar-kontainer | Bug F13 (body hilang karena HTTP/2 h2c) lolos dari unit test yang mem-mock klien |

---

## Rekomendasi urutan pengerjaan

1. **A2 + A3** — sudah dikerjakan (risiko terbesar saat demo: HP mati di tengah ujian, dan salah ketik kode absensi).
2. **D1 + D2** — melindungi data mitra sebelum serah terima.
3. **B4 + B5** — cepat, langsung terasa oleh pengajar tunggal.
4. **A4 + B2** — bukti bayar & rapor untuk orang tua.
5. **C1/C2** — setelah Rizal menyelesaikan UI AI/DS.
