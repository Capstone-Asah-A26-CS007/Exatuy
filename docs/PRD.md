# PRODUCT REQUIREMENTS DOCUMENT (PRD)

# 1. Project Overview

* **Project Name:** Exatuy (Platform Evaluasi Kuis & Exam Mandiri, Pembahasan AI, Manajemen Kuota GMeet/Exam, dan Rekapitulasi Nilai Siswa Berbasis Web untuk Bimbel Mentari)

* **Project Description:** Exatuy adalah aplikasi web interaktif (*Progressive Responsive Web App*) dengan arsitektur *multi-tier decoupled* yang dirancang untuk mendigitalisasi proses pelaksanaan Exam/kuis harian secara terstruktur, koreksi jawaban otomatis (*auto-grading*), pembahasan konsep ramah anak berbasis Generative AI, manajemen paket kuota/poin belajar (untuk akses sesi Google Meet dan Exam) terintegrasi pembayaran **Sumopod**, pelaporan kas masuk, pengiriman pengingat email massal otomatis via Gmail (*auto-BCC*) serta bot pengingat Telegram/WhatsApp, papan pengumuman terpusat, dan analitik performa belajar siswa pada UMKM **Bimbel Mentari**.

* **Project Background:** Proyek ini dikembangkan oleh Tim Capstone **A26-CS007** (Program Asah 2026 led by Dicoding supported by GoTo) berdasarkan hasil wawancara dan validasi *use case* bersama mitra UMKM **Bimbel Mentari** yang dikelola oleh Ibu Tri Maya. Bimbel Mentari telah beroperasi selama 11–12 tahun dengan melayani 50 siswa aktif lintas jenjang (Prasekolah, SD, dan SMP) yang dibimbing secara mandiri oleh satu orang pengajar tunggal. Selain beban koreksi manual lembar jawaban kertas dan kepadatan ruang belajar fisik, pengajar membutuhkan sistem evaluasi exam digital yang mencegah kebocoran soal antar siswa (tampil 1 soal per layar dengan urutan teracak per siswa serta *timer* ujian yang dapat diatur), kemudahan mengunggah soal berbentuk teks maupun gambar, papan pengumuman yang langsung tampil di *dashboard* siswa, kontrol kuota sesi GMeet/Exam bulanan, pembayaran paket via Sumopod, laporan kas masuk, serta pengingat email massal otomatis.

* **Project Objectives:**

  1. Mengotomatisasi pelaksanaan Exam/kuis mandiri dengan tampilan **1 soal per layar (*single-question reader*)**, urutan soal yang diacak unik untuk setiap sesi akses siswa guna mencegah kebocoran jawaban, navigasi *Next/Prev* fleksibel (dapat berpindah soal baik sudah maupun belum diisi), *countdown timer* yang dapat diatur durasinya oleh pengajar, serta penilaian otomatis ($100\%$ akurat dalam $< 2\text{ detik}$).

  2. Memudahkan pengajar (`teacher`/`admin`) membuat dan mengunggah soal Exam dalam format **teks maupun gambar (*image/text upload*)** yang langsung terbit ke *dashboard* siswa, serta memublikasikan **pengumuman resmi** langsung ke *dashboard* siswa.

  3. Mengelola hak akses sesi belajar (Google Meet & Exam) melalui sistem dompet kuota/poin (maksimal 12 kuota/poin aktif per siswa) yang terintegrasi dengan gerbang pembayaran **Sumopod** dan *auto-reset* setiap awal bulan tanggal 1 pukul `00:00 AM` WIB.

  4. Menyediakan **Laporan Kas Masuk** yang transparan berdasarkan status transaksi (`Berhasil`, `Pending`, `Gagal`) serta *Dashboard* Rekapitulasi Nilai *real-time* dan analitik prediktif Data Science.

  5. Mempermudah komunikasi pengajar kepada siswa melalui fitur **Auto-Bulk Email Reminder** yang membuka Gmail dengan pengisian otomatis alamat email di kolom **BCC** berdasarkan grup (`Tagihan`, `Poin Habis`, `Pengingat Exam`, dan `Modul Baru`), serta integrasi kanal notifikasi Telegram/WhatsApp.

  6. Menghadirkan asisten pembahasan konsep otomatis berbasis Generative AI (*Quiz Explainer*, *RAG Chatbot*, klasifikasi minimal 4 kelas *intent* dengan *routing*, serta analisis sentimen umpan balik siswa) yang kontekstual dengan Kurikulum Merdeka SD/SMP dan ramah anak.

* **Target Market:**

  * **Mitra Utama (B2B/UMKM):** Bimbel Mentari (usaha jasa pendidikan non-formal skala mikro/kecil) dengan 50 siswa aktif dan 1 pemilik/pengajar tunggal (`admin`/`teacher`).

  * **Potensi Ekspansi:** Lembaga bimbingan belajar rumahan, les privat, dan pusat belajar komunitas skala UMKM di Indonesia yang membutuhkan sistem ujian daring anti-bocor, manajemen kuota belajar, dan pencatatan kas terpadu.

* **Project Scope:**

  * **In-Scope (MVP & Pengembangan Terintegrasi):**

    1. **Exam Reader 1-per-1 Teracak, Timer Dinamis, & Auto-Grading:** Pengerjaan exam/kuis yang menampilkan **1 soal per layar**, mengacak urutan soal setiap kali siswa mengakses exam, mengizinkan navigasi *Next/Prev* meski soal belum atau sudah diisi, dilengkapi *timer* hitung mundur yang durasinya diatur pengajar, dan langsung menampilkan skor nilai setelah selesai.

    2. **Upload Soal Exam (Gambar & Teks) & Papan Pengumuman Pengajar:** Formulir bagi `teacher`/`admin` untuk mengunggah butir soal berupa teks maupun gambar ilustrasi (diagram/grafik) dan membuat pengumuman yang otomatis tampil di *dashboard* siswa.

    3. **Sistem Paket Kuota/Poin (Maks. 12 Poin) & Auto-Reset Bulanan:** Pembelian kuota/poin dengan batas maksimal 12 poin, pemotongan otomatis saat mengikuti sesi GMeet atau Exam, kewajiban *top-up* saat poin habis, serta *scheduled cron job* yang mereset sisa poin menjadi `0` setiap tanggal 1 awal bulan pukul `00:00 AM` WIB.

    4. **Integrasi Pembayaran Sumopod & Konfigurasi Admin:** Halaman pengaturan bagi peran `admin`/`teacher` untuk menginput API Key **Sumopod** (`https://sumopod.com`) dan mengatur harga paket/per poin (menggunakan harga *dummy* default yang dapat diubah sewaktu-waktu), lengkap dengan *webhook* pembaruan status otomatis.

    5. **Laporan Kas Masuk (Cash-In Report):** Dasbor keuangan bagi `admin`/`teacher` yang menampilkan rincian dan rekapitulasi nominal transaksi berstatus **Berhasil**, **Pending**, dan **Gagal**.

    6. **Auto-Bulk Email Reminder (Gmail Auto-BCC) & Kanal Telegram/WhatsApp:** Generator tautan komposisi Gmail otomatis untuk mengirim pengingat massal per grup (`Tagihan Belum Dibayar`, `Kuota/Poin Habis`, `Pengingat Mengerjakan Exam`, dan `Modul Baru`) dengan seluruh email target terisi otomatis di kolom **BCC**, dilengkapi webhook bot Telegram / WhatsApp Cloud API (nomor uji gratis).

    7. **Layanan Gen AI (FastAPI + Gemini + RAG + Intent Routing + Sentiment + Guardrails) & Analitik Data Science:** Pembahasan soal ramah anak, klasifikasi minimal 4 kelas *intent* beserta *routing*, penanganan *class imbalance* & *hyperparameter tuning*, model analisis sentimen ulasan siswa (`positif`/`negatif`), serta dasbor analitik prediktif Data Science dengan pencegahan *data leakage* dan evaluasi dampak *feature engineering*.

  * **Out-of-Scope (Tidak Dikerjakan pada Versi Ini):**

    1. Fitur panggilan video tatap muka *built-in* di dalam aplikasi (tautan sesi menggunakan eksternal Google Meet yang dikontrol aksesnya via kuota/poin).

    2. Pengembangan aplikasi *mobile native* khusus Android (`.APK`) atau iOS (fokus penuh pada *Progressive Responsive Web App*).

    3. Sistem pengawasan ujian berbasis biometrik wajah (*face recognition*) atau *lockdown browser*.

    4. Penilaian otomatis untuk tipe soal esai naratif bebas (*open-ended essay*).

# 2. Problem Statement

* **Problem Identification:** Tingginya beban kerja manual pengajar tunggal di Bimbel Mentari dalam menyusun, mencetak, dan mengoreksi lembar ujian kertas, risiko kebocoran urutan soal apabila siswa mengerjakan latihan secara berdekatan/bersamaan, ketiadaan batas waktu ujian terotomasi, penyebaran pengumuman yang tidak terpusat, pencatatan kuota pertemuan bulanan (GMeet/Exam) yang masih manual, serta keterbatasan rekapitulasi kas masuk dan pengiriman pengingat tagihan/exam.

* **Current Condition:**

  * Latihan soal dan exam dikerjakan di atas kertas fotokopi dengan urutan soal yang identik untuk semua siswa, tanpa *timer* otomatis, dan dikoreksi manual hingga larut malam.

  * Soal yang membutuhkan ilustrasi gambar (seperti bangun datar Matematika atau organ/rangkaian IPA) sulit didistribusikan secara digital tanpa platform unggah soal terpadu.

  * Pengumuman penting (jadwal GMeet, jadwal exam baru, atau info libur) sering tenggelam dalam percakapan pribadi.

  * Pencatatan jatah kuota sesi belajar bulanan (maks. 12 pertemuan/exam), verifikasi pembayaran paket, laporan kas masuk (`Berhasil`, `Pending`, `Gagal`), serta pengiriman pengingat massal masih dilakukan secara manual.

* **Business Problems:**

  1. **Inefisiensi Operasional & Risiko Kebocoran Soal:** Koreksi manual menyita waktu istirahat pengajar, sementara format soal statis yang tampil sekaligus memudahkan siswa menyalin urutan jawaban.

  2. **Kebocoran Pendapatan & Ketidakdisiplinan Siklus Bulanan:** Tanpa pembatasan kuota otomatis (maks. 12 poin) dan *reset* awal bulan, siswa dapat mengikuti sesi GMeet atau Exam melebihi jatah paket yang dibayar.

  3. **Fragmentasi Komunikasi & Minimnya Visibilitas Keuangan:** Pengumuman belum terpusat di *dashboard* siswa, rekap kas masuk belum terklasifikasi rapi, dan pengingat email masih dikirim satu per satu.

* **Proposed Solution:** Mengembangkan **Exatuy**, platform web terpadu dengan *Exam Reader* 1 soal per layar yang mengacak urutan soal setiap kali diakses siswa, dilengkapi *timer* yang dapat diatur pengajar, fitur unggah soal gambar/teks dan papan pengumuman langsung ke *dashboard* siswa, dompet kuota/poin (maks. 12 poin dengan *auto-reset* setiap tanggal 1 pukul `00:00 AM`), pembayaran digital **Sumopod** (input API Key & harga *dummy* oleh admin/teacher), **Laporan Kas Masuk** (`Berhasil`, `Pending`, `Gagal`), **Auto-Bulk Email via Gmail Auto-BCC**, serta layanan **Generative AI** dan **Data Science** yang komprehensif.

* **Expected Impact:**

  * Mereduksi waktu koreksi manual dan administrasi pengajar hingga $> 85\%$.

  * Mencegah kebocoran jawaban exam antar siswa melalui penyajian soal 1-per-1 yang diacak unik per pengguna dan dibatasi *timer* otomatis.

  * Menjamin $100\%$ kedisiplinan kuota sesi GMeet dan Exam bulanan melalui batas maksimal 12 poin dan *auto-reset* tepat pada tanggal 1 pukul `00:00 AM` WIB.

  * Memberikan visibilitas $100\%$ akurat pada laporan kas masuk (`Berhasil`, `Pending`, `Gagal`) serta mempercepat *broadcast* pengingat email massal menjadi 1 klik.

# 3. Business Goals & Success Metrics

* **Business Goals:**

  1. Mendigitalisasi alur pembuatan exam (teks & gambar), pelaksanaan exam 1-per-1 teracak dengan *timer*, akses sesi GMeet, pembelian kuota/poin, dan rekapitulasi nilai Bimbel Mentari secara menyeluruh.

  2. Memberikan kendali penuh kepada pemilik UMKM (`admin`/`teacher`) untuk mengatur durasi *timer* exam, mengunggah soal gambar/teks, memublikasikan pengumuman ke *dashboard* siswa, mengatur API Key Sumopod serta harga poin, memantau kas masuk, dan mengirim pengingat email grup.

  3. Meningkatkan kualitas pemahaman siswa melalui pembahasan konsep AI yang ramah anak dan memantau kepuasan belajar melalui analisis sentimen ulasan siswa.

* **Key Performance Indicators (KPI):**

  * **Efisiensi Waktu Koreksi & Administrasi:** Penurunan waktu koreksi harian dan rekap administrasi minimal $85\%$.

  * **Integritas & Kecepatan Exam:** $100\%$ sesi akses exam menghasilkan urutan soal teracak per siswa, menyajikan 1 soal per layar dengan *timer* akurat, dan menampilkan nilai otomatis dalam $< 2\text{ detik}$ setelah selesai.

  * **Akurasi Siklus Kuota & Pembayaran Sumopod:** Ketepatan eksekusi *auto-reset* kuota tanggal 1 pukul `00:00 AM` sebesar $100\%$ dan sinkronisasi status transaksi (`Berhasil`, `Pending`, `Gagal`) sebesar $100\%$.

  * **Efisiensi Broadcast Pengingat Email:** Persiapan pengingat massal per grup (`Tagihan`, `Poin`, `Exam`, `Modul Baru`) ke Gmail BCC $< 3\text{ detik}$ dalam 1 klik.

  * **Kualitas Model AI & Data Science:** Peningkatan metrik *Macro F1-Score* setelah *hyperparameter tuning* dan *feature engineering*, klasifikasi minimal 4 kelas *intent* yang akurat, serta keberhasilan menolak $100\%$ dari minimal 10 *prompt out-of-context*.

* **Success Criteria:**

  1. Siswa melihat pengumuman terbaru dan paket exam (hasil unggahan gambar/teks pengajar) di *dashboard*, dapat membeli kuota via Sumopod, mengerjakan exam 1 soal per layar secara teracak dengan *timer* dan navigasi *Next/Prev* bebas, langsung melihat nilai dan pembahasan AI, serta memberikan ulasan belajar.

  2. Pengajar dapat mengunggah soal gambar/teks, mengatur *timer* exam, membuat pengumuman, menginput API Key Sumopod & harga *dummy*, memantau Laporan Kas Masuk, melihat hasil analitik DS + sentimen siswa, dan mengirim email BCC massal.

  3. Aplikasi ter-deploy di layanan *cloud* publik, responsif pada peramban ponsel maupun laptop, serta memenuhi $100\%$ *Main Quest* dan *Side Quest* Full-Stack, Generative AI, dan Data Science.

# 4. Target Users & User Roles

* **Primary Users:**

  1. **Siswa Bimbel Mentari (Jenjang SD Kelas 3–6 & SMP Kelas 7–9):** Pengguna aktif yang membaca pengumuman dari pengajar di *dashboard*, membeli paket kuota/poin (maks. 12 poin), mengakses sesi Google Meet dan mengerjakan paket Exam (1 soal per layar teracak dengan *timer*), melihat nilai instan setelah selesai, membaca pembahasan konsep dari AI, serta mengirimkan ulasan singkat setelah sesi belajar.

  2. **Admin / Pengajar / Pemilik UMKM (Ibu Tri Maya):** Pengelola tunggal dengan peran `teacher`/`admin` yang membuat paket exam, mengunggah soal berbasis teks dan gambar, mengatur durasi *timer* exam, membuat pengumuman untuk *dashboard* siswa, mengonfigurasi API Key Sumopod dan harga poin, memantau laporan kas masuk (`Berhasil`, `Pending`, `Gagal`), memantau rekap nilai, analitik DS & sentimen siswa, serta mengirim pengingat massal via Gmail BCC maupun bot Telegram/WhatsApp.

* **Secondary Users:**

  * **Orang Tua / Wali Murid:** Pengguna tidak langsung yang menerima email pengingat tagihan/kuota/exam dan membantu pembayaran paket kuota siswa melalui tautan Sumopod.

  * **Tim Pengembang & Asesor Capstone (A26-CS007):** Pengguna teknis yang melakukan pengujian sistem, pemeliharaan model AI/DS, dan evaluasi kualitas produk.

* **User Roles:**

  * `student` (Siswa)

  * `teacher` (Pengajar / Admin UMKM)

* **Permissions:**

  * **`student`:**

    * Melakukan login dan melihat papan pengumuman aktif dari pengajar serta daftar paket Exam yang telah diterbitkan pada *dashboard*.

    * Melihat sisa saldo kuota/poin aktif (maksimal 12 poin) dan informasi tanggal *reset* akhir bulan.

    * Melakukan pembelian/top-up paket kuota poin melalui gerbang pembayaran Sumopod.

    * Mengakses tautan kelas **Google Meet (GMeet)** dan memulai sesi **Exam** selama saldo kuota/poin $> 0$.

    * Mengerjakan Exam dalam tampilan **1 soal per layar** dengan urutan acak, berpindah antar soal (*Next* / *Prev*) baik soal sudah maupun belum diisi, memantau *countdown timer*, menekan tombol selesai (atau *auto-submit* saat waktu habis), langsung melihat nilai serta pembahasan AI, dan mengirimkan umpan balik/ulasan sesi.

    * *Tidak diizinkan* membuat/mengunggah soal, mengubah *timer*, membuat pengumuman, mengakses kunci jawaban sebelum selesai, melihat konfigurasi API Key Sumopod, maupun melihat laporan kas masuk.

  * **`teacher` (Admin & Pengajar):**

    * Melakukan login ke Dashboard Admin/Pengajar dengan kredensial khusus.

    * Membuat paket Exam baru, mengatur durasi **Timer Exam** (dalam menit), serta membuat/mengunggah butir soal dalam format **Teks** dan/atau **Gambar** (*image upload*) yang langsung tampil di *dashboard* siswa.

    * Membuat, menyunting, dan menonaktifkan **Pengumuman** yang langsung ditampilkan pada *dashboard* siswa.

    * Menginput dan memperbarui **API Key Sumopod** (`https://sumopod.com`), *Webhook Token*, serta mengatur harga paket/per poin (berangkat dari nilai *dummy* default).

    * Melihat **Laporan Kas Masuk** lengkap dengan filter status pembayaran (`Berhasil`, `Pending`, `Gagal`) dan mengekspor laporan keuangan ke CSV.

    * Melihat seluruh rekapitulasi nilai 50 siswa, Dasbor Analitik & Prediksi Data Science, ringkasan sentimen ulasan siswa (`positif`/`negatif`), serta menjalankan fitur **Auto-Bulk Email Reminder** via Gmail Auto-BCC.

* **User Needs:**

  * **Siswa membutuhkan:** Tampilan exam yang fokus (1 soal per layar) dan tidak membingungkan di ponsel, kebebasan melewati soal yang sulit terlebih dahulu (*Next* walau belum diisi) untuk kembali lagi nanti, *timer* yang jelas, tampilan nilai langsung setelah selesai, pengumuman yang mudah dibaca di *dashboard*, dan pembelian kuota yang praktis.

  * **Admin/Pengajar membutuhkan:** Kemudahan mengunggah soal bergambar (misal soal geometri/IPA) maupun teks, pengaturan *timer* ujian, sistem pengacakan soal otomatis agar siswa tidak saling menyontek, papan pengumuman terpusat, pengaturan API Key Sumopod tanpa mengubah kode, laporan kas masuk jelas, analitik prediksi ketuntasan siswa, dan tombol 1-klik Gmail BCC.

# 5. Functional Requirements

## 5.1 Core Features

### FR-001: Exam Reader 1-per-1 Teracak, Timer Dinamis, Navigasi Fleksibel, Akses GMeet, & Auto-Grading

* **Description:** Fitur inti pelaksanaan Exam/kuis mandiri dan akses sesi Google Meet yang terintegrasi dengan saldo kuota/poin siswa. Saat siswa mengerjakan Exam, sistem menyajikan **1 soal per layar (*single-question reader*)** dengan urutan soal yang diacak unik per pengguna/sesi akses untuk mencegah kebocoran jawaban, dilengkapi *countdown timer* yang durasinya diatur pengajar, tombol *Next/Prev* yang dapat diklik meskipun soal sudah maupun belum diisi, serta penilaian otomatis instan yang langsung menampilkan nilai setelah exam selesai dikerjakan.

* **Actor:** Siswa (`student`)

* **Input:**

  * Kredensial login siswa dan pemilihan sesi **Google Meet (GMeet)** atau paket **Exam** di *dashboard* siswa.

  * Jawaban pilihan ganda (`A`, `B`, `C`, atau `D`) per nomor soal pada tampilan 1 soal per layar.

  * Aksi navigasi (`Next` / `Prev` / pilih nomor soal) dan aksi penyelesaian (`Submit Exam` atau peristiwa *timeout* saat *timer* mencapai `00:00`).

* **Process:**

  1. **Validasi & Pemotongan Kuota:** Saat siswa memulai sesi Exam baru atau membuka link GMeet, backend memeriksa `quota_balance`. Jika $= 0$, akses ditolak dengan modal ajakan pembelian kuota. Jika $\ge 1$, saldo dipotong `1 kuota/poin` secara atomik.

  2. **Inisialisasi Sesi Exam Teracak & Timer:** Backend membuat rekaman sesi pengerjaan (`quiz_attempts`), mengambil daftar ID soal pada paket Exam tersebut, lalu mengacak urutannya menggunakan algoritma **Fisher-Yates Shuffle** unik untuk akses siswa tersebut (`shuffled_question_ids`). Server mencatat waktu mulai (`started_at`) dan batas waktu selesai (`expires_at = started_at + duration_minutes`).

  3. **Penyajian Soal 1-per-1 (Anti-Leak Reader):** Antarmuka siswa hanya merender **1 butir soal** pada satu waktu sesuai indeks aktif (`step 1` dari `N`). Butir soal berikutnya diambil secara bertahap per nomor tanpa mengirimkan kunci jawaban ke *browser* klien, sehingga seluruh naskah soal dan kunci tidak bocor sekaligus.

  4. **Navigasi Bebas (Sudah/Belum Diisi):** Siswa dapat menekan tombol **"Selanjutnya (Next)"** atau **"Sebelumnya (Prev)"** kapan saja, baik soal saat ini **sudah diisi** maupun **belum diisi (kosong)**. Indikator progres menandai nomor mana yang sudah terisi dan mana yang masih kosong.

  5. **Countdown Timer & Auto-Submit:** Penghitung waktu mundur berjalan *real-time* berdasarkan sisa durasi yang diatur oleh pengajar. Apabila waktu habis (`00:00`), sistem secara otomatis mengunci lembar jawaban dan mengirimkan seluruh jawaban yang telah tersimpan ke server (*auto-submit*).

  6. **Auto-Grading & Penampilan Nilai Langsung:** Backend memvalidasi jawaban melalui **Joi**, mencocokkan dengan kunci jawaban di database, menghitung skor ($\text{Skor} = \frac{\text{Jumlah Benar}}{\text{Total Soal}} \times 100$), dan langsung menampilkan kartu **Nilai Akhir**, jumlah benar/salah, tombol ulasan pembahasan AI, serta kotak umpan balik siswa.

* **Output:**

  * Tampilan 1 soal per layar (teks dan/atau gambar soal) dengan *timer* hitung mundur, serta tampilan **Nilai Exam (**$0 - 100$**)** secara instan begitu siswa menyelesaikan exam.

* **Business Rules:**

  * Setiap 1 sesi Exam baru atau 1 kali masuk sesi GMeet terjadwal memotong **1 kuota/poin**.

  * Urutan soal wajib berbeda/teracak setiap kali user mengakses exam baru (`randomized per attempt`) dan dirender **1 soal per layar**.

  * Tombol *Next* tidak boleh dikunci jika siswa belum memilih jawaban (siswa berhak melewati soal dan kembali lagi selama *timer* belum habis).

* **Error Handling:**

  * Jika saldo kuota habis (`0`), sistem memblokir sesi dan menampilkan pesan: *"Kuota/poin belajar kamu sudah habis. Silakan beli paket kuota (maks. 12 poin) untuk mengikuti Exam atau GMeet."*

  * Jika koneksi internet terputus sementara saat siswa berpindah soal, jawaban lokal tetap tersimpan di `localStorage` dan disinkronkan ulang saat terhubung.

* **Acceptance Criteria:**

  * Ketika User A dan User B membuka paket Exam yang sama, urutan soal yang muncul pada layar keduanya berbeda (teracak).

  * Layar pengerjaan hanya menampilkan **1 soal** dalam satu tampilan, dilengkapi *timer* hitung mundur sesuai durasi yang diatur pengajar.

  * Siswa dapat mengklik **Next** ke soal berikutnya baik saat soal aktif **sudah diisi** maupun **belum diisi**.

  * Setelah menekan **Selesai / Submit Exam** (atau saat *timer* habis), halaman langsung menampilkan **nilai/skor akhir** siswa dengan akurasi $100\%$.

### FR-002: Manajemen Paket Exam, Upload Soal (Gambar & Teks), & Pengaturan Timer oleh Pengajar

* **Description:** Fitur bagi pengajar/admin untuk membuat paket Exam, mengatur durasi **Timer Exam** (dalam menit), serta menambahkan atau mengunggah butir soal dalam format **Teks** maupun **Gambar** (`image/text`), yang setelah diterbitkan langsung muncul pada *dashboard* siswa.

* **Actor:** Pengajar / Admin (`teacher`)

* **Input:**

  * Metadata paket Exam: Judul Exam, Mata Pelajaran (`Matematika` / `IPA`), Jenjang Kelas (`SD-3` s.d. `SMP-9`), **Durasi Timer Exam (`duration_minutes`)**, opsi acak soal (`is_randomized = true`), dan status publikasi (`is_published`).

  * Data per butir soal: **Teks Pertanyaan (`question_text`)** dan/atau **File Gambar Soal (`question_image` format `.jpg`, `.jpeg`, `.png`, `.webp` maks. 2 MB)**, teks opsi pilihan ganda (`A`, `B`, `C`, `D`), kunci jawaban benar, serta pembahasan singkat.

* **Process:**

  1. Pengajar membuka menu **Kelola Exam & Bank Soal** di Dashboard Pengajar dan membuat paket Exam baru lengkap dengan pengaturan durasi *timer* (misal: `30 menit` atau `45 menit`).

  2. Pengajar menambahkan soal satu per satu dengan mengisi teks soal dan/atau mengunggah file gambar soal (misal: gambar bangun ruang, grafik, atau ilustrasi IPA).

  3. Backend memvalidasi tipe dan ukuran file gambar, mengunggahnya ke penyimpanan objek *cloud* (Supabase Storage / Cloudinary), dan menyimpan URL gambar beserta teks soal ke tabel `questions` di PostgreSQL.

  4. Ketika pengajar mengaktifkan status **Terbitkan (`Publish`)**, paket Exam tersebut langsung tampil pada daftar Exam di *dashboard* siswa sesuai jenjang kelasnya.

* **Output:**

  * Paket Exam beserta soal teks/gambar tersimpan di database dan langsung muncul pada *dashboard* siswa siap dikerjakan.

* **Business Rules:**

  * Minimal harus ada salah satu konten pada butir soal (`question_text` atau `question_image_url`) beserta 4 opsi jawaban (`A`–`D`) dan 1 kunci jawaban valid.

  * Ukuran unggahan gambar per soal dibatasi maksimal $2\text{ MB}$ dengan format gambar standar web (`JPG`, `PNG`, `WEBP`).

* **Error Handling:**

  * Jika pengajar mengunggah format file bukan gambar atau ukuran $> 2\text{ MB}$, sistem menampilkan pesan peringatan spesifik sebelum menyimpan.

* **Acceptance Criteria:**

  * Pengajar berhasil membuat paket Exam dengan pengaturan *timer* tertentu dan mengunggah soal berisi gambar dan/atau teks.

  * Paket Exam yang telah diterbitkan langsung muncul di *dashboard* siswa dan gambar soal tampil jernih pada tampilan *Exam Reader* 1-per-1.

### FR-003: Sistem Papan Pengumuman (Announcement Board) dari Pengajar ke Dashboard Siswa

* **Description:** Fitur komunikasi satu arah terpusat yang memungkinkan pengajar membuat, menyunting, dan memublikasikan pengumuman penting yang langsung muncul pada *dashboard* utama siswa.

* **Actor:** Pengajar / Admin (`teacher`), Siswa (`student`)

* **Input:** Judul pengumuman (`title`), isi pesan pengumuman (`content`), kategori label (`Info Exam`, `Jadwal GMeet`, `Info Kuota & Tagihan`, `Umum`), target jenjang (`Semua Siswa` atau jenjang spesifik), serta status aktif (`is_active`).

* **Process:**

  1. Pengajar membuka menu **Kelola Pengumuman** pada Dashboard Pengajar dan mengisi formulir pengumuman baru.

  2. Backend memvalidasi input menggunakan **Joi** dan menyimpan data ke tabel `announcements` di PostgreSQL.

  3. Saat siswa membuka *dashboard* utama (`GET /api/v1/announcements`), sistem menampilkan kartu/banner pengumuman terbaru yang relevan dengan jenjang siswa secara menonjol di bagian atas *dashboard*.

* **Output:**

  * Kartu pengumuman terstruktur (menampilkan judul, kategori, tanggal terbit, dan isi pengumuman) yang langsung tampil pada *dashboard* siswa.

* **Business Rules:**

  * Pengumuman yang berstatus `is_active = true` diurutkan berdasarkan yang terbaru di bagian atas *dashboard* siswa.

  * Pengajar dapat menonaktifkan atau menghapus pengumuman yang sudah kedaluwarsa.

* **Error Handling:** Jika belum ada pengumuman aktif, bagian pengumuman pada *dashboard* siswa menampilkan status ringkas *"Belum ada pengumuman baru hari ini."*

* **Acceptance Criteria:**

  * Pengajar membuat pengumuman baru di Dashboard Pengajar, dan pengumuman tersebut langsung terlihat saat siswa membuka *dashboard*-nya.

### FR-004: Dashboard Rekapitulasi & Monitoring Nilai Pengajar

* **Description:** Pusat kendali berbasis web bagi pengajar tunggal (Ibu Tri Maya) untuk memantau hasil evaluasi seluruh siswa secara *real-time*, melakukan penyaringan data akademik berdasarkan jenjang kelas dan mata pelajaran, serta mengekspor laporan nilai.

* **Actor:** Pengajar / Admin (`teacher`)

* **Input:** Kredensial login, parameter filter (`grade_level`, `subject`, pencarian nama), dan pengurutan skor.

* **Process:** Mengambil data agregat dari PostgreSQL (`GET /api/v1/dashboard/scores`), menerapkan filter dinamis, dan menyediakan ekspor CSV/Excel.

* **Output:** Tabel rekapitulasi nilai *real-time*, kartu statistik KPI kelas, dan file laporan nilai.

* **Business Rules:** Hanya peran `teacher` yang memiliki akses penuh ke rekap seluruh siswa.

* **Error Handling:** Menampilkan *empty state* dengan tombol reset filter jika pencarian tidak ditemukan.

* **Acceptance Criteria:** Filter kelas dan mata pelajaran memperbarui tabel dan rata-rata statistik secara akurat dan *real-time*.

### FR-005: Generative AI Quiz Explainer, Intent Routing (4+ Kelas), Sentimen Siswa, & RAG Assistant

* **Description:** Layanan kecerdasan buatan yang menyajikan pembahasan konsep otomatis yang ramah anak pada butir soal Exam yang dijawab salah oleh siswa setelah nilai keluar, dilengkapi klasifikasi **minimal 4 kelas *intent* beserta *routing***, model klasifikasi sentimen umpan balik siswa (`positif`/`negatif`), *Retrieval-Augmented Generation (RAG)* materi kurikulum, dan *guardrails* pembatas konteks.

* **Actor:** Siswa (`student`), Pengajar (`teacher`), Sistem Backend

* **Input:** Teks pertanyaan soal, opsi pilihan ganda, jawaban siswa, kunci jawaban benar, jenjang kelas, pesan chat/pertanyaan siswa, serta teks ulasan/umpan balik siswa setelah ujian.

* **Process:**

  1. **Intent Classification & Routing:** Pesan masuk diklasifikasikan ke dalam salah satu dari 4 kategori *intent* (`tanya_materi`, `pembahasan_soal`, `info_kuota_pembayaran`, `jadwal_pengumuman`) atau `out_of_context`, lalu diarahkan (*routing*) ke modul/handler yang sesuai.

  2. **RAG & Gemini Generation:** Untuk *intent* akademik, RAG (ChromaDB/FAISS) mengambil konteks Kurikulum Merdeka SD/SMP dan Google Gemini API menghasilkan penjelasan langkah demi langkah ramah anak.

  3. **Sentiment Analysis Ulasan Siswa:** Komentar umpan balik siswa setelah mengerjakan exam diklasifikasikan otomatis ke label **`positif`** atau **`negatif`** dan dirangkum pada Dashboard Pengajar.

* **Output:** Penjelasan konsep langkah demi langkah ramah anak, respons *routing* berdasarkan *intent*, serta indikator sentimen ulasan siswa di *dashboard* pengajar.

* **Business Rules:** AI wajib menolak pertanyaan di luar konteks belajar bimbingan belajar secara santun.

* **Error Handling:** Jika Gemini API mencapai *rate limit* (15 RPM) atau *timeout*, sistem menampilkan penjelasan statis terverifikasi (*fallback explanation*) dari database.

* **Acceptance Criteria:** Penjelasan AI akurat dan ramah anak, berhasil melakukan *routing* untuk minimal 4 kelas *intent*, mengklasifikasikan sentimen `positif`/`negatif`, serta menolak $100\%$ dari minimal 10 uji coba pertanyaan *out-of-context*.

### FR-006: Dasbor Analitik & Prediksi Performa Data Science

* **Description:** Modul analitik berbasis data yang mengolah riwayat pengerjaan exam dan profil siswa (dengan pelabelan eksplisit data sintetis/*dummy* dan pencegahan *data leakage*) untuk memvisualisasikan tingkat kesulitan topik, pola durasi pengerjaan, dan memprediksi siswa berisiko membutuhkan remedial.

* **Actor:** Pengajar / Admin (`teacher`)

* **Input:** Dataset historis riwayat pengerjaan exam, dataset sintetis (*dummy*) 50 profil siswa, serta unggahan pembaruan data CSV/JSON.

* **Process:** Pipeline Data Science menjalankan *data wrangling*, *train/test split* sebelum transformasi fitur untuk mencegah *data leakage*, *feature engineering* (`topic_error_rate`, `avg_time_per_question`, `speed_accuracy_index`, `mastery_status`), serta inferensi model prediktif risiko ketuntasan.

* **Output:** Grafik distribusi nilai, peringkat topik tersulit, daftar siswa berisiko (*At-Risk Students*), dan rekomendasi tindakan belajar.

* **Business Rules:** Data siswa dianonimkan dan dataset sintetis diberi label eksplisit sebagai *dummy data* beserta dokumentasi keterbatasannya.

* **Error Handling:** Validasi skema kolom CSV memberikan pesan spesifik jika format unggahan tidak sesuai *Data Dictionary*.

* **Acceptance Criteria:** Visualisasi analitik, daftar topik tersulit, dan prediksi siswa berisiko remedial terintegrasi langsung di Dashboard Pengajar.

### FR-007: Manajemen Paket Kuota/Poin (Maks. 12 Poin), Pembayaran Sumopod, & Auto-Reset Bulanan

* **Description:** Sistem dompet kuota/poin siswa dengan kapasitas maksimal **12 kuota/poin**, pembelian/top-up melalui gerbang pembayaran **Sumopod Managed Payment** (`https://sumopod.com`), halaman pengaturan API Key & harga *dummy* bagi admin/teacher, serta mekanisme *auto-reset* saldo poin setiap awal bulan tanggal 1 pukul `00:00 AM`.

* **Actor:** Siswa (`student`), Pengajar / Admin (`teacher`), Sistem Scheduler (`cron`)

* **Input:**

  * **Oleh Admin/Teacher:** Input **API Key Sumopod** (`X-Api-Key`), *Webhook Token* (`X-Webhook-Token`), mode (`sandbox` / `live`), serta pengaturan harga *dummy* per poin / paket kuota.

  * **Oleh Siswa:** Pilihan paket pembelian kuota (contoh: Paket 4 Poin, Paket 8 Poin, Paket Maksimal 12 Poin, atau jumlah kustom sehingga total saldo akhir tidak melebihi **12 poin**) dan metode pembayaran Sumopod (QRIS / Virtual Account).

* **Process:**

  1. **Konfigurasi Admin:** Admin/Teacher menyimpan API Key Sumopod dan menentukan tarif *dummy* (misal default: `Rp 10.000 / poin`, Paket 4 Poin = `Rp 40.000`, Paket 8 Poin = `Rp 75.000`, Paket 12 Poin = `Rp 100.000`). API Key dienkripsi (`AES-256`) sebelum disimpan ke database.

  2. **Checkout Pembayaran:** Siswa memilih paket kuota. Sistem memvalidasi bahwa $\text{Saldo Saat Ini} + \text{Poin Dibeli} \le 12$. Backend membuat rekor transaksi berstatus `pending` dan memanggil API Sumopod (`POST /api/v1/payments`) menggunakan API Key milik admin.

  3. **Proses Bayar & Webhook:** Siswa menyelesaikan pembayaran via `payment_link_url` atau kode QRIS Sumopod. Sumopod mengirimkan HTTP POST *webhook* (`payment.completed`, `payment.failed`, atau `payment.expired`) ke backend Exatuy.

  4. **Penambahan Poin Otomatis:** Saat event `payment.completed` terverifikasi, backend mengubah status transaksi menjadi `completed` dan menambahkan poin ke `quota_balance` siswa (dibatasi maksimal `12`).

  5. **Auto-Reset Awal Bulan:** *Scheduled Cron Job* (`0 0 1 * *` zona waktu `Asia/Jakarta` / WIB) berjalan otomatis setiap **tanggal 1 pukul `00:00 AM`** untuk mereset seluruh `quota_balance` siswa menjadi `0` dan mencatat log riwayat hangus bulanan.

* **Output:** Tautan/kode pembayaran Sumopod, pembaruan saldo kuota/poin otomatis (maks. 12 poin), serta reset saldo menjadi `0` setiap tanggal 1 pukul `00:00 AM` WIB.

* **Business Rules:**

  * **Batas Maksimal 12 Poin:** Total saldo aktif siswa tidak boleh melebihi **12 kuota/poin** dalam satu periode bulan berjalan.

  * **Kedaluwarsa Bulanan Mutlak:** Seluruh sisa kuota/poin tidak diakumulasikan ke bulan berikutnya (*non-rollover*) dan otomatis hangus (`0`) setiap tanggal 1 jam `00:00 AM` WIB.

  * **Harga Dummy Dinamis:** Nilai tarif *dummy* bawaan dapat diubah kapan saja oleh `admin`/`teacher` melalui panel pengaturan.

* **Error Handling:**

  * Jika admin/teacher belum menginput API Key Sumopod, halaman pembelian siswa menampilkan pemberitahuan informatif bahwa sistem pembayaran sedang dalam konfigurasi pengajar.

  * Jika jumlah pembelian melebihi batas maksimal 12 poin, sistem menolak transaksi dengan pesan batas maksimal 12 poin.

* **Acceptance Criteria:**

  * Admin/teacher berhasil menyimpan API Key Sumopod dan mengubah harga *dummy* paket poin.

  * Siswa tidak dapat membeli poin melebihi total saldo 12 poin.

  * Eksekusi *cron job* tanggal 1 pukul `00:00 AM` mereset seluruh saldo kuota siswa menjadi `0`.

### FR-008: Laporan Kas Masuk (Cash-In Financial Report)

* **Description:** Fitur pelaporan keuangan pada Dashboard Admin/Teacher yang mencatat, mengelompokkan, dan memvisualisasikan seluruh transaksi pembayaran paket kuota siswa berdasarkan status **Berhasil**, **Pending**, dan **Gagal**.

* **Actor:** Pengajar / Admin (`teacher`)

* **Input:** Parameter filter periode tanggal/bulan, filter status pembayaran (`Semua`, `Berhasil`, `Pending`, `Gagal`), dan pencarian nama siswa/nomor invoice.

* **Process:** Agregasi data dari tabel `transactions` pada PostgreSQL untuk menghitung total nominal dan jumlah transaksi pada kategori `completed` (**Berhasil**), `pending` (**Pending**), dan `failed` (**Gagal**).

* **Output:** Tiga kartu ringkasan utama (**Total Kas Masuk Berhasil**, **Total Tagihan Pending**, **Total Transaksi Gagal**), tabel riwayat transaksi terperinci, dan tombol unduh CSV.

* **Business Rules:** Hanya transaksi berstatus `completed` (`Berhasil`) yang dihitung sebagai kas masuk riil.

* **Error Handling:** Menampilkan ringkasan `Rp 0` dan pesan tabel kosong yang informatif bila belum ada transaksi.

* **Acceptance Criteria:** Setiap perubahan status transaksi langsung memperbarui angka ringkasan dan daftar tabel pada Laporan Kas Masuk secara *real-time*.

### FR-009: Auto-Bulk Email Reminder & Pengingat Exam via Gmail Redirect (Auto-BCC per Grup)

* **Description:** Fitur otomatisasi komunikasi email massal yang mengelompokkan alamat email siswa secara dinamis ke dalam kategori pengingat dan membuka halaman komposisi **Gmail** dengan seluruh email siswa tujuan otomatis terisi di kolom **BCC** beserta templat subjek dan isi pesan.

* **Actor:** Pengajar / Admin (`teacher`)

* **Input:**

  * Pilihan **Grup Penerima Otomatis**:

    1. **Grup Tagihan Belum Dibayar (`unpaid_invoices`):** Siswa yang memiliki transaksi pembayaran berstatus `pending`.

    2. **Grup Kuota/Poin Habis atau Menipis (`quota_empty_or_low`):** Siswa dengan `quota_balance = 0` (atau menjelang tanggal 1 reset bulanan).

    3. **Grup Pengingat Mengerjakan Exam (`pending_exam`):** Siswa yang belum mengerjakan paket Exam aktif pada jenjang kelasnya.

    4. **Grup Pemberitahuan Modul / Paket Baru (`new_module`):** Seluruh siswa aktif pada jenjang kelas terkait saat modul/paket exam baru diterbitkan.

* **Process:** Mengkueri email siswa yang memenuhi kriteria grup, menampilkan pratinjau penerima, dan membuka tautan `https://mail.google.com/mail/?view=cm&fs=1&bcc={email1,email2,...}&su={encoded_subject}&body={encoded_body}` saat diklik.

* **Output:** Pembukaan tab Gmail Compose dengan kolom **BCC**, **Subject**, dan **Body** terisi otomatis sesuai grup.

* **Business Rules:** Seluruh alamat email siswa wajib dimasukkan ke parameter **`bcc`** untuk menjaga privasi antar siswa.

* **Error Handling:** Jika tidak ada siswa dalam grup yang dipilih, tombol kirim dinonaktifkan dengan pesan informatif.

* **Acceptance Criteria:** Pengajar dapat memilih masing-masing grup (`Tagihan`, `Poin Habis`, `Pengingat Exam`, `Modul Baru`), dan saat diklik langsung terbuka Gmail dengan kolom **BCC** terisi otomatis daftar email siswa yang tepat.

## 5.2 Supporting Features

1. **Autentikasi & Manajemen Sesi Sederhana:** Halaman login untuk Siswa (email/nama + PIN) dan Admin/Pengajar (username/email + password).

2. **Indikator Dompet Kuota & Countdown Reset Bulanan:** Lencana (*badge*) pada header siswa yang menampilkan sisa kuota (misal: `8 / 12 Poin`) dan informasi masa berlaku hingga akhir bulan.

3. **Panel Peta Nomor Soal (Question Navigator Drawer/Bar):** Indikator nomor soal `1..N` yang memperlihatkan soal mana yang **Sudah Diisi** (warna hijau/biru) dan **Belum Diisi** (warna netral/abu-abu) agar siswa mudah melompat ke soal yang terlewat sebelum *timer* berakhir.

4. **Integrasi Bot Telegram / WhatsApp Cloud API (Uji Gratis):** Endpoint webhook opsional yang memungkinkan siswa bertanya jadwal/kuota atau menerima pengingat exam via Telegram Bot atau WhatsApp Cloud API nomor uji gratis.

5. **Health-Check & Server Warm-Up Endpoint:** Endpoint ringan (`GET /api/v1/health`) untuk memantau status koneksi database dan penjadwal *cron*.

# 6. User Flow

* **User Journey:**

  1. **Alur Siswa (Baca Pengumuman, Beli Kuota Sumopod, Kerjakan Exam 1-per-1 Teracak + Timer, & Lihat Nilai):**
     `Login Web Exatuy` $\rightarrow$ `Lihat Papan Pengumuman & Daftar Exam di Dashboard` $\rightarrow$ `Cek Sisa Kuota/Poin di Header (Maks. 12 Poin)` $\rightarrow$ *(Jika 0)* `Beli Paket Kuota via Link/QRIS Sumopod` $\rightarrow$ `Pilih Paket Exam (Saldo Terpotong 1 Poin)` $\rightarrow$ `Sistem Mengacak Urutan Soal Unik & Menjalankan Timer` $\rightarrow$ `Kerjakan 1 Soal per Layar (Klik Next/Prev Bebas Meski Sudah/Belum Diisi)` $\rightarrow$ `Klik Submit Exam (atau Auto-Submit Saat Timer Habis)` $\rightarrow$ `Langsung Muncul Nilai Akhir, Pembahasan AI, & Form Ulasan`.

  2. **Alur Admin/Pengajar (Upload Soal Gambar/Teks, Atur Timer, Buat Pengumuman, Kelola Sumopod, & Gmail BCC):**
     `Login Dashboard Pengajar` $\rightarrow$ `Menu Buat Pengumuman: Posting Pengumuman ke Dashboard Siswa` $\rightarrow$ `Menu Kelola Exam: Buat Paket Exam, Atur Durasi Timer, & Upload Soal Gambar/Teks` $\rightarrow$ `Menu Pengaturan Pembayaran: Input API Key Sumopod & Harga Dummy Poin` $\rightarrow$ `Menu Laporan Kas Masuk: Pantau Transaksi Berhasil, Pending, & Gagal` $\rightarrow$ `Menu Rekap Nilai, Analitik DS & Sentimen Siswa` $\rightarrow$ `Menu Pengingat Email Massal: Pilih Grup & Klik Buka Gmail (Auto-BCC)`.

* **System Workflow:**

  1. Client (React/Vite) mengirimkan HTTP Request via Axios ke Backend API (Express.js).

  2. Backend Express mengelola pembuatan paket exam, unggah gambar soal ke *cloud storage*, pengacakan soal per sesi siswa (`Fisher-Yates`), penyajian soal 1-per-1 (*anti-leak reader*), validasi *timer* server, *Auto-Grading Engine*, CRUD pengumuman, pemotongan kuota, integrasi API **Sumopod**, dan agregasi **Laporan Kas Masuk** pada PostgreSQL.

  3. *Scheduler* (`node-cron`) di server backend mengeksekusi tugas pembersihan saldo kuota setiap tanggal 1 pukul `00:00 AM` WIB (`Asia/Jakarta`).

  4. Untuk pembahasan soal, *intent routing*, analisis sentimen, dan prediksi risiko siswa, Express memanggil Service AI/DS (FastAPI) yang menjalankan model ML terlatih, pencarian RAG, dan Google Gemini API dengan *guardrails*.

* **Business Process:**

  * **Siklus Konten & Exam:** Pengajar memublikasikan pengumuman dan mengunggah soal exam (gambar/teks + *timer*) $\rightarrow$ Siswa melihat di *dashboard*, memastikan kuota $\ge 1$, lalu mengerjakan exam 1-per-1 secara teracak $\rightarrow$ Nilai otomatis muncul dan terekam di Dashboard Pengajar.

# 7. UI/UX Requirements

* **Design Guidelines:**

  * **Exam Reader Mode (Fokus & Bebas Distraksi):** Layar pengerjaan exam dirancang bersih dengan **1 kartu soal tunggal di tengah layar**, bilah atas berisi **Countdown Timer** yang jelas (berubah warna menjadi oranye/merah saat waktu tersisa $< 2\text{ menit}$), penunjuk nomor soal saat ini (misal: `Soal 3 dari 10`), gambar soal beresolusi jelas (dengan fitur *zoom/preview* bila diklik), opsi jawaban besar ramah sentuhan, serta tombol **`Sebelumnya`** dan **`Selanjutnya (Next)`** yang selalu aktif baik soal sudah maupun belum diisi.

  * **Dashboard Siswa (Informatif & Ramah Anak):** Menampilkan banner **Pengumuman Pengajar** di bagian atas, diikuti kartu **Paket Exam Tersedia** dan tombol akses **Sesi Google Meet**.

  * **Dashboard Pengajar (Terstruktur):** Dilengkapi form unggah gambar soal dengan *image preview* instan, pengaturan menit *timer*, editor pengumuman, indikator keuangan (**Hijau** `Berhasil`, **Kuning** `Pending`, **Merah** `Gagal`), kartu sentimen ulasan siswa (`Positif` vs `Negatif`), prediksi siswa berisiko remedial, dan panel *Auto-Bulk Gmail BCC*.

* **Wireframe:**

  * Rancangan *App Mockup* di **Figma** mencakup: (1) Login Siswa & Pengajar, (2) Dashboard Siswa (Papan Pengumuman, Saldo Kuota 12 Poin, Daftar Exam, & Modal Top-Up Sumopod), (3) **Exam Reader 1-per-1** (Timer, Gambar/Teks Soal, Navigasi Next/Prev Bebas) & Layar Hasil Nilai + Pembahasan AI + Form Ulasan, (4) Dashboard Pengajar (Kelola Exam & Upload Soal Gambar/Teks, Kelola Pengumuman, Rekap Nilai, Analitik & Prediksi DS, Laporan Kas Masuk, Pengaturan Sumopod, dan Auto-Bulk Email Gmail BCC).

* **Responsive Design:**

  * Pendekatan **Mobile-First Design** menggunakan **Tailwind CSS** yang beradaptasi mulus pada *Smartphone* ($360\text{px} - 640\text{px}$), *Tablet* ($768\text{px} - 1024\text{px}$), dan *Desktop/Laptop* ($\ge 1280\text{px}$).

* **Loading, Success, & Error States:**

  * Indikator *loading* saat memuat soal berikutnya atau mengunggah gambar soal, notifikasi *toast* saat pengumuman/soal berhasil diterbitkan, serta dialog peringatan bila waktu ujian hampir habis.

# 8. System Architecture

* **Architecture Overview:**

  * Exatuy mengadopsi arsitektur **Multi-Tier Decoupled Architecture** yang memisahkan lapisan *Frontend* (React/Vite), *Backend Gateway & Scheduler* (Node.js/Express + `node-cron` + `multer`), *Gen AI & Data Science Microservice* (Python FastAPI), *Database Persisten & Object Storage* (PostgreSQL + Supabase Storage/Cloudinary), serta integrasi layanan eksternal **Sumopod Managed Payment API**, **Google Gemini API**, dan **Telegram/WhatsApp Webhook**.

* **Frontend Architecture:**

  * SPA berbasis **React.js** dan **Vite** dengan Axios HTTP Client, komponen *Single-Question Exam Reader* dengan *state* indeks soal & *countdown timer*, serta pembangun tautan *deep-link* Gmail Web Compose (`Auto-BCC`).

* **Backend Architecture:**

  * RESTful API Server berbasis **Node.js** dan **Express.js** dengan validasi skema **Joi**, unggah gambar soal (`multer`), algoritma pengacakan soal per sesi siswa, *step-by-step question endpoint* (mencegah bocornya seluruh naskah soal dan kunci jawaban sekaligus), *Auto-Grading Engine*, *Webhook Handler* Sumopod, dan *Cron Scheduler* bulanan.

* **Service Communication:**

  * `Frontend (React)` $\xleftrightarrow{\text{HTTPS / JSON & Multipart (Axios)}}$ `Backend Gateway (Express.js)`

  * `Backend Gateway (Express.js)` $\xleftrightarrow{\text{SQL / SSL & Storage API}}$ `PostgreSQL & Cloud Storage (Supabase / Neon)`

  * `Backend Gateway (Express.js)` $\xleftrightarrow{\text{HTTPS / X-Api-Key & Webhook}}$ `Sumopod Payment API`

  * `Backend Gateway (Express.js)` $\xleftrightarrow{\text{REST API / Internal HTTPS}}$ `AI & DS Service (FastAPI)` $\xleftrightarrow{\text{HTTPS / API Key}}$ `Google Gemini API`

# 9. Technical Stack

## 9.1 Full-Stack

* **Frontend:** React.js (v18+), JavaScript/TypeScript

* **Backend:** Node.js (v20 LTS)

* **Framework:** Vite (Frontend), Express.js (Backend REST API)

* **CSS/UI:** Tailwind CSS, Lucide React

* **HTTP Client:** Axios

* **Database, Storage, & Utilities:** PostgreSQL (Neon / Supabase), Supabase Storage / Cloudinary (penyimpanan gambar soal exam), `multer` (middleware upload gambar), Joi (Schema Validation), `node-cron` (Penjadwal reset kuota tanggal 1 jam `00:00 AM` WIB), `crypto` (Enkripsi AES-256 API Key Sumopod)

* **External Payment & Messaging Integration:** Sumopod Managed Payment REST API (`https://api-pay-sandbox.sumopod.com/api/v1` / Live API), Telegram Bot API / WhatsApp Cloud API (uji gratis)

## 9.2 Gen AI

* **Programming Language:** Python 3.10+

* **AI Framework:** Scikit-Learn, Imbalanced-Learn (`SMOTE` / `class_weight`), PyTorch / HuggingFace Transformers, LangChain

* **Foundation Model:** Google Gemini API (`gemini-1.5-flash` / `gemini-2.5-flash`)

* **Embedding Model:** `sentence-transformers` (`paraphrase-multilingual-MiniLM-L12-v2`)

* **Vector Database:** ChromaDB / FAISS

* **Model Serving:** FastAPI & Uvicorn (dengan OpenAPI/Swagger `/docs`)

## 9.3 Data Science

* **Programming Language:** Python 3.10+

* **Data Processing:** Pandas, NumPy, Faker

* **Machine Learning:** Scikit-Learn (`RandomForestClassifier`, `GradientBoostingClassifier`, `LogisticRegression`, `Pipeline`, `ColumnTransformer`)

* **Visualization:** Matplotlib, Seaborn, Recharts / Chart.js / Streamlit

* **Model Serving:** FastAPI endpoint / JSON analytical artifacts

## 9.4 Infrastructure

* **Hosting:** Vercel (Frontend), Render atau Koyeb (Backend Express + Cron & Service AI/DS FastAPI), Neon / Supabase (Database PostgreSQL & Image Storage)

* **Deployment:** Automated Git-based Cloud Deployment

* **Version Control:** Git & GitHub

* **Environment:** Google Colab / Jupyter Notebook, `.env` environment variables

# 10. Database & Data Requirements

* **Database Design:** Menggunakan database relasional **PostgreSQL** (normalisasi 3NF) yang mendukung penyimpanan paket exam beserta durasi timer, butir soal teks/gambar, sesi pengerjaan exam dengan urutan soal teracak per user, papan pengumuman, dompet kuota siswa (maks. 12 poin), konfigurasi Sumopod, laporan kas masuk, dan ulasan sentimen siswa.

* **Entity Relationship:**

  * `users` (`1`) $\rightarrow$ (`N`) `announcements`: Pengajar membuat pengumuman untuk *dashboard* siswa.

  * `quizzes` (`1`) $\rightarrow$ (`N`) `questions`: Satu paket Exam memiliki banyak butir soal (berisi teks dan/atau URL gambar).

  * `users` (`1`) $\rightarrow$ (`N`) `quiz_attempts`: Setiap akses exam menghasilkan 1 sesi pengerjaan dengan `shuffled_question_ids` yang unik untuk user tersebut.

  * `users` (`1`) $\rightarrow$ (`N`) `transactions` & `quota_logs`: Mencatat pembelian kuota Sumopod dan mutasi penggunaan/reset poin.

  * `quiz_attempts` (`1`) $\rightarrow$ (`1`) `student_feedbacks`: Mencatat ulasan siswa setelah exam beserta hasil klasifikasi sentimen (`positif` / `negatif`).

* **Data Dictionary (Tabel Utama & Pembaruan):**

| Nama Tabel | Nama Kolom | Tipe Data | Keterangan & Batasan | 
| ----- | ----- | ----- | ----- | 
| `users` | `id` | `UUID (PK)` | Identitas unik pengguna | 
| `users` | `full_name` | `VARCHAR(100)` | Nama lengkap siswa atau pengajar | 
| `users` | `email` | `VARCHAR(150)` | Alamat email siswa/wali murid (untuk *Auto-Bulk Gmail BCC*) | 
| `users` | `role` | `VARCHAR(20)` | Peran pengguna (`student` atau `teacher`) | 
| `users` | `grade_level` | `VARCHAR(20)` | Jenjang kelas (`SD-3` s.d. `SMP-9`, atau `NULL` untuk guru) | 
| `users` | `quota_balance` | `INT` | Saldo kuota/poin aktif siswa (`0` s.d. `12`, reset ke `0` tiap tgl 1 jam `00:00 AM`) | 
| `users` | `pin_hash` | `VARCHAR(255)` | Hash PIN/password autentikasi | 
| `announcements` | `id` | `UUID (PK)` | Identitas unik pengumuman | 
| `announcements` | `teacher_id` | `UUID (FK)` | Referensi pembuat pengumuman (`users`) | 
| `announcements` | `title` | `VARCHAR(150)` | Judul pengumuman | 
| `announcements` | `content` | `TEXT` | Isi pengumuman yang tampil di *dashboard* siswa | 
| `announcements` | `category` | `VARCHAR(50)` | Kategori (`Info Exam`, `Jadwal GMeet`, `Tagihan & Kuota`, `Umum`) | 
| `announcements` | `target_grade` | `VARCHAR(20)` | Target jenjang (`ALL`, `SD-3` s.d. `SMP-9`) | 
| `announcements` | `is_active` | `BOOLEAN` | Status tayang pengumuman di *dashboard* siswa | 
| `announcements` | `created_at` | `TIMESTAMP` | Waktu pembuatan pengumuman | 
| `quizzes` | `id` | `UUID (PK)` | Identitas unik paket Exam/kuis | 
| `quizzes` | `title` | `VARCHAR(150)` | Judul paket Exam/kuis | 
| `quizzes` | `subject` | `VARCHAR(50)` | Mata pelajaran (`Matematika` atau `IPA`) | 
| `quizzes` | `grade_level` | `VARCHAR(20)` | Target jenjang kelas | 
| `quizzes` | `duration_minutes` | `INT` | Durasi *timer* Exam dalam menit yang diatur pengajar (misal `30`, `45`, `60`) | 
| `quizzes` | `is_randomized` | `BOOLEAN` | Flag pengacakan urutan soal per user (default `true`) | 
| `quizzes` | `is_published` | `BOOLEAN` | Status publikasi agar tampil di *dashboard* siswa | 
| `questions` | `id` | `UUID (PK)` | Identitas unik butir soal | 
| `questions` | `quiz_id` | `UUID (FK)` | Referensi ke tabel `quizzes` | 
| `questions` | `question_text` | `TEXT` | Teks pertanyaan soal (nullable jika soal murni gambar) | 
| `questions` | `question_image_url` | `TEXT` | URL gambar soal hasil unggahan pengajar (nullable jika soal murni teks) | 
| `questions` | `options` | `JSONB` | Objek opsi pilihan `{"A": "...", "B": "...", "C": "...", "D": "..."}` | 
| `questions` | `correct_option` | `CHAR(1)` | Kunci jawaban benar (`A`, `B`, `C`, atau `D`) | 
| `quiz_attempts` | `id` | `UUID (PK)` | Identitas unik sesi pengerjaan Exam | 
| `quiz_attempts` | `student_id` | `UUID (FK)` | Referensi ke siswa | 
| `quiz_attempts` | `quiz_id` | `UUID (FK)` | Referensi ke paket Exam | 
| `quiz_attempts` | `shuffled_question_ids` | `JSONB` | Array urutan ID soal yang diacak khusus untuk sesi siswa ini | 
| `quiz_attempts` | `saved_answers` | `JSONB` | Peta jawaban sementara siswa `{"question_id": "A"}` | 
| `quiz_attempts` | `started_at` | `TIMESTAMP` | Waktu mulai exam (acuan server *timer*) | 
| `quiz_attempts` | `expires_at` | `TIMESTAMP` | Batas waktu akhir exam (`started_at + duration_minutes`) | 
| `quiz_attempts` | `status` | `VARCHAR(20)` | Status sesi (`in_progress` atau `submitted`) | 
| `quiz_attempts` | `score` | `NUMERIC(5,2)` | Skor otomatis ($0.00 - 100.00$) yang langsung tampil setelah selesai | 
| `quiz_attempts` | `submitted_at` | `TIMESTAMP` | Waktu selesai/submit exam | 
| `student_feedbacks` | `id` | `UUID (PK)` | Identitas unik ulasan siswa | 
| `student_feedbacks` | `attempt_id` | `UUID (FK)` | Referensi ke sesi pengerjaan Exam (`quiz_attempts`) | 
| `student_feedbacks` | `feedback_text` | `TEXT` | Teks ulasan/komentar siswa setelah selesai exam | 
| `student_feedbacks` | `sentiment_label` | `VARCHAR(20)` | Hasil klasifikasi model sentimen (`positif` atau `negatif`) | 
| `payment_settings` | `id` | `INT (PK)` | ID konfigurasi tunggal (`1`) | 
| `payment_settings` | `sumopod_api_key_enc` | `TEXT` | API Key Sumopod terenkripsi AES-256 yang diinput admin/teacher | 
| `payment_settings` | `sumopod_webhook_token` | `VARCHAR(255)` | Token verifikasi *webhook* Sumopod (`whtok_...`) | 
| `payment_settings` | `is_live_mode` | `BOOLEAN` | Mode Sumopod (`false` = Sandbox, `true` = Live) | 
| `payment_settings` | `dummy_price_per_point` | `NUMERIC(12,2)` | Harga *dummy* default per poin (misal `10000.00`, dapat diedit admin) | 
| `payment_settings` | `max_quota_per_month` | `INT` | Batas maksimal kuota aktif (`12`) | 
| `transactions` | `id` | `UUID (PK)` | Identitas unik transaksi internal | 
| `transactions` | `order_id` | `VARCHAR(50)` | Kode invoice unik | 
| `transactions` | `student_id` | `UUID (FK)` | Referensi ke tabel `users` | 
| `transactions` | `points_purchased` | `INT` | Jumlah kuota/poin yang dibeli (`1` s.d. `12`) | 
| `transactions` | `amount` | `NUMERIC(12,2)` | Nominal tagihan pembayaran (IDR) | 
| `transactions` | `status` | `VARCHAR(20)` | Status kas masuk: `completed` (Berhasil), `pending` (Pending), `failed` (Gagal) | 
| `transactions` | `sumopod_payment_id` | `VARCHAR(100)` | ID transaksi dari sistem Sumopod | 
| `transactions` | `payment_link_url` | `TEXT` | Tautan halaman pembayaran Sumopod | 
| `transactions` | `paid_at` | `TIMESTAMP` | Waktu pembayaran berhasil diverifikasi | 
| `transactions` | `created_at` | `TIMESTAMP` | Waktu pembuatan transaksi | 
| `quota_logs` | `id` | `UUID (PK)` | Log mutasi kuota siswa | 
| `quota_logs` | `student_id` | `UUID (FK)` | Referensi ke tabel `users` | 
| `quota_logs` | `change_amount` | `INT` | Jumlah perubahan (`+8` top-up, `-1` GMeet/Exam, `-4` reset bulanan) | 
| `quota_logs` | `activity_type` | `VARCHAR(30)` | Jenis aktivitas (`TOPUP`, `USE_EXAM`, `USE_GMEET`, `MONTHLY_RESET`) | 
| `quota_logs` | `created_at` | `TIMESTAMP` | Waktu kejadian mutasi kuota | 

* **Data Sources & Validation:** Dataset Kurikulum Merdeka SD/SMP, dataset sintetis (*dummy*) 50 profil siswa berlabel eksplisit, validasi skema **Joi**, serta *check constraints* di PostgreSQL.

# 11. Gen AI Requirements

* **AI Problem Definition:** Mendefinisikan dua permasalahan utama di `README.md`: (1) klasifikasi topik/intent pertanyaan siswa (minimal 4 kelas *intent* + deteksi *out-of-context*) dan analisis sentimen umpan balik siswa (`positif`/`negatif`); serta (2) generasi penjelasan konsep otomatis yang ramah anak pada butir soal Exam yang dijawab salah oleh siswa setelah nilai akhir muncul.

* **Dataset, Preprocessing, & Penanganan Class Imbalance:**

  * **Sumber & Dokumentasi Data:** Dataset butir soal dan ringkasan materi Kurikulum Merdeka SD (Kelas 3–6) dan SMP (Kelas 7–9), korpus *intent* pertanyaan siswa bimbel, serta dataset ulasan belajar berlabel sentimen (`positif`/`negatif`) didokumentasikan lengkap di `README.md`.

  * **Tahapan Preprocessing:** *Case folding*, pembersihan karakter/tanda baca (*noise removal*), normalisasi kata tidak baku bahasa Indonesia, tokenisasi, penghapusan *stopwords*, serta ekstraksi fitur TF-IDF dan *dense embeddings*.

  * **Pemeriksaan & Penanganan Class Imbalance:** Memeriksa distribusi jumlah sampel pada setiap kelas topik, *intent*, dan sentimen dari data yang disiapkan tim Data Science. Apabila ditemukan ketidakseimbangan kelas (*class imbalance*), tim menerapkan strategi **`class_weight='balanced'`** dan/atau *oversampling* (**SMOTE / RandomOverSampler**) pada data latih (*training set*) serta mendokumentasikan distribusi kelas sebelum dan sesudah penanganan di `README.md`.

* **Model Development, Hyperparameter Tuning, & Model Comparison:**

  * **Perbandingan Minimal 2 Model/Konfigurasi:** Melatih dan membandingkan minimal **2 arsitektur/konfigurasi klasifikasi teks** pada dataset dan pembagian *train/test split* yang identik menggunakan metrik evaluasi **Macro F1-Score** dan **Accuracy**, yaitu:
    1. *Baseline Model:* **TF-IDF (Unigram) + Multinomial Naive Bayes / Logistic Regression default**.
    2. *Tuned Model:* **TF-IDF (Unigram-Bigram) + Tuned LinearSVC / Logistic Regression (atau IndoBERT/DistilBERT ringan)**.

  * **Hyperparameter Tuning & Augmentasi Data:** Menerapkan *hyperparameter tuning* (`GridSearchCV` pada parameter regularisasi `C`, `ngram_range=(1,2)`, dan `sublinear_tf=True`) serta augmentasi data teks (substitusi sinonim dan parafrasa kalimat tanya siswa), lalu mencatat peningkatan metrik evaluasinya pada tabel perbandingan di `README.md`.

* **Klasifikasi Minimal 4 Kelas Intent & Routing + Model Tambahan Sentimen:**

  * **4+ Kelas Intent & Logika Routing:** Model mengklasifikasikan pertanyaan siswa ke dalam minimal **4 kategori *intent*** utama ditambah 1 kelas luar konteks:
    1. `tanya_materi` $\rightarrow$ diarahkan ke **RAG Curriculum Retriever + Gemini Tutor**.
    2. `pembahasan_soal` $\rightarrow$ diarahkan ke **Step-by-Step Quiz Explainer**.
    3. `info_kuota_pembayaran` $\rightarrow$ diarahkan ke **Handler Informasi Saldo Kuota 12 Poin & Panduan Top-Up Sumopod**.
    4. `jadwal_pengumuman` $\rightarrow$ diarahkan ke **Handler Papan Pengumuman & Jadwal GMeet Aktif**.
    5. `out_of_context` $\rightarrow$ diarahkan ke **Guardrail Refusal Response**.

  * **Model Pelengkap Analisis Sentimen:** Melatih model klasifikasi teks pelengkap untuk mengklasifikasikan ulasan siswa setelah selesai exam menjadi kelas **`positif`** atau **`negatif`**, lalu menampilkan agregasi sentimennya pada Dashboard Pengajar.

* **Generative AI Integration, RAG Pipeline, & Structured Prompt Engineering:**

  * Mengintegrasikan **Google Gemini API** melalui FastAPI dengan **RAG Pipeline** (ChromaDB/FAISS berisi ringkasan materi Kurikulum Merdeka SD/SMP) menggunakan *structured prompt* berformat JSON/Markdown dengan persona *"Kakak Tutor Mentari"* yang sabar, interaktif, dan mudah dipahami anak usia 8–15 tahun.

* **Guardrails & Integrasi Kanal Eksternal (Telegram / WhatsApp):**

  * **Guardrails:** Lapisan filter *intent* dan batasan *system prompt* yang secara konsisten menolak minimal 10 skenario pertanyaan *out-of-context* (politik, resep masakan, pemrograman, gosip selebriti, obrolan umum) dengan kalimat santun dan mengarahkan kembali ke materi pelajaran.

  * **Integrasi Telegram / WhatsApp (Opsional):** Menyediakan endpoint webhook (`POST /api/ai/webhook/messaging`) yang siap terhubung dengan **Telegram Bot API** atau **WhatsApp Cloud API (nomor uji gratis)** sehingga siswa dapat menanyakan ringkasan materi atau menerima pengingat jadwal langsung dari aplikasi pesan.

* **AI API Contract & Documentation:**

  * Tersedia endpoint online berbasis FastAPI lengkap dengan dokumentasi interaktif OpenAPI/Swagger (`/docs`) dan kontrak skema JSON pada `README.md`.

# 12. Data Science Requirements

* **Business Understanding & Business Questions:**

  * Mengidentifikasi peran data riwayat skor exam, durasi pengerjaan per soal, utilitas kuota bulanan, dan sentimen ulasan siswa untuk meningkatkan kualitas bimbingan belajar.

  * **Pertanyaan Bisnis Utama:**
    1. Topik dan mata pelajaran apa yang memiliki tingkat kesalahan (*error rate*) tertinggi di setiap jenjang kelas SD/SMP?
    2. Bagaimana korelasi antara durasi waktu pengerjaan exam (*speed*) dengan perolehan nilai akhir siswa (*accuracy*)?
    3. Siswa mana saja yang berisiko memperoleh nilai di bawah KKM ($< 70$) pada evaluasi berikutnya sehingga memerlukan sesi remedial prioritas?
    4. Bagaimana pola pemakaian kuota bulanan (maks. 12 poin) dan tingkat penyelesaian pembayaran siswa?

* **Data Collection, Pelabelan Eksplisit Data Dummy, & Keterbatasan Data:**

  * Mengumpulkan dataset kurikulum publik Kemendikbudristek dan menyusun dataset profil serta riwayat nilai 50 siswa.

  * **Pelabelan Eksplisit Data Dummy:** Seluruh data profil dan riwayat transaksi/nilai 50 siswa diberi label eksplisit sebagai **Dataset Sintetis (`dummy_data = true`)** di dalam file dataset, *Data Dictionary*, dan `README.md` demi menjaga kerahasiaan data pribadi siswa asli Bimbel Mentari. Tim mendokumentasikan metode pembangkitan data (menggunakan pustaka Python `Faker` dan simulasi distribusi statistik yang dikalibrasi bersama Ibu Tri Maya) serta menjelaskan keterbatasan data sintetis terhadap variasi perilaku siswa di dunia nyata.

* **Data Wrangling & Pencegahan Data Leakage:**

  * Melaksanakan siklus lengkap *gathering*, *assessing* (pengecekan *missing values*, duplikasi, tipe data, dan *outliers*), serta *cleaning* yang terdokumentasi di Jupyter Notebook dan *Data Dictionary*.

  * **Pencegahan Data Leakage:** Pembagian dataset menjadi data latih dan data uji (*train/test split* $80\% : 20\%$ dengan `stratify`) dilakukan **sebelum** seluruh tahapan transformasi statistik (*imputation*, *scaling* numerik, dan *encoding* kategorikal menggunakan `sklearn.pipeline.Pipeline` dan `ColumnTransformer`) agar informasi dari data uji tidak bocor ke proses pelatihan model.

* **Exploratory Data Analysis (EDA):**

  * Analisis statistik deskriptif dan visualisasi distribusi skor per jenjang, *heatmap* tingkat kesalahan per topik, serta *scatter plot* durasi pengerjaan terhadap skor exam.

* **Feature Engineering & Evaluasi Dampak (Before vs. After):**

  * Membentuk fitur-fitur domain baru yang relevan:
    * `topic_error_rate`: Persentase kesalahan siswa pada topik tertentu.
    * `avg_time_per_question`: Rata-rata waktu pengerjaan per butir soal (detik).
    * `speed_accuracy_index`: Rasio efisiensi ketepatan jawaban terhadap kecepatan waktu pengerjaan.
    * `quota_utilization_rate`: Proporsi kuota bulanan yang terpakai terhadap batas 12 poin.
    * `mastery_status`: Indikator ketuntasan belajar berdasarkan ambang KKM ($70$).

  * **Evaluasi Dampak Feature Engineering:** Melakukan eksperimen pengujian performa model prediksi **sebelum penambahan fitur baru (*raw features*)** dibandingkan dengan **sesudah penambahan fitur hasil *feature engineering***, dan mencatat selisih peningkatan metrik evaluasinya (*F1-Score* & *ROC-AUC*).

* **Model Development, Perbandingan Model Prediksi, & Keterbatasan Model:**

  * **Perbandingan Minimal 2 Model Prediksi DS:** Melatih dan membandingkan minimal 2 algoritma klasifikasi untuk memprediksi risiko siswa membutuhkan remedial (*At-Risk Student Prediction*), yaitu **Logistic Regression** vs. **Random Forest Classifier** (dan/atau *Gradient Boosting Classifier*), menggunakan metrik evaluasi yang konsisten (*F1-Score*, *Precision*, *Recall*, dan *ROC-AUC*).

  * **Dokumentasi Keterbatasan Model:** Menjelaskan secara transparan keterbatasan model yang dipilih (seperti ukuran sampel 50 siswa sintetis dan potensi *overfitting* pada kelas minoritas) serta langkah mitigasi kalibrasi ulang saat data asli terkumpul.

* **Interactive Dashboard, Web Integration, & Findings/Recommendations:**

  * Mengintegrasikan visualisasi analitik interaktif (filter jenjang kelas & mata pelajaran), indikator KPI bisnis, pembaruan data via unggah CSV/JSON, serta daftar prediksi siswa berisiko remedial langsung ke dalam **Dashboard Pengajar** pada aplikasi web Exatuy, disertai rekomendasi tindakan belajar yang praktis bagi UMKM.

# 13. API Specification

* **API Base URL:**

  * Production Backend: `https://api-exatuy.onrender.com/api/v1`

  * Production AI & DS Service: `https://ai-exatuy.onrender.com/api/ai`

* **Authentication:** Token sesi **JWT** (`Authorization: Bearer <token>`) untuk endpoint terproteksi, dan header `X-Webhook-Token` untuk endpoint *webhook* Sumopod.

* **Endpoint Utama:**

  1. **Autentikasi Pengguna**

     * `POST /auth/login` — Login siswa (`student`) atau admin/pengajar (`teacher`).

  2. **Manajemen Pengumuman (Teacher** $\rightarrow$ **Dashboard Siswa)**

     * `GET /announcements` — Mengambil daftar pengumuman aktif untuk *dashboard* siswa (dan semua pengumuman untuk pengajar).

     * `POST /announcements` — Membuat pengumuman baru oleh `teacher`.

     * `PUT /announcements/:id` & `DELETE /announcements/:id` — Mengubah status tayang atau menghapus pengumuman.

  3. **Manajemen Paket Exam, Timer, & Upload Soal Gambar/Teks (Khusus Teacher)**

     * `POST /quizzes` — Membuat paket Exam baru beserta pengaturan `duration_minutes` (durasi *timer*), `is_randomized`, dan `is_published`.

     * `POST /quizzes/:quizId/questions` (`Content-Type: multipart/form-data`) — Mengunggah butir soal baru berisi `question_text`, file `question_image` (opsional), opsi `A..D`, dan `correct_option`.

  4. **Pelaksanaan Exam 1-per-1 Teracak, Timer, & Auto-Grading (Siswa)**

     * `POST /quizzes/:quizId/start` — Memvalidasi & memotong `1 kuota/poin`, membuat sesi `quiz_attempts` dengan urutan soal diacak (`Fisher-Yates`), menetapkan `expires_at` sesuai `duration_minutes`, dan mengembalikan metadata sesi + soal indeks `0` (soal pertama saja).

     * `GET /quizzes/attempts/:attemptId/questions/:index` — Mengambil **1 soal** pada urutan `index` (`0 .. N-1`) untuk *Exam Reader 1-per-1* tanpa membocorkan soal lain atau kunci jawaban.

     * `PATCH /quizzes/attempts/:attemptId/answer` — Menyimpan/memperbarui pilihan jawaban untuk satu soal saat siswa menekan *Next* atau *Prev*.

     * `POST /quizzes/attempts/:attemptId/submit` — Mengakhiri sesi Exam (baik diklik manual maupun *auto-submit* saat *timer* habis), menghitung skor di server, dan langsung mengembalikan **nilai akhir** beserta rincian hasil.

  5. **Akses Sesi GMeet (Pemotongan Kuota Otomatis)**

     * `POST /sessions/gmeet/join` — Memvalidasi saldo kuota $\ge 1$, memotong `1 poin`, dan mengembalikan tautan GMeet aktif.

  6. **Konfigurasi Sumopod, Checkout Kuota (Maks. 12 Poin), & Webhook**

     * `GET /payments/settings` & `PUT /payments/settings` — Konfigurasi API Key Sumopod terenkripsi & harga *dummy* per poin oleh `teacher`.

     * `POST /payments/checkout` — Membuat transaksi pembelian paket kuota (validasi saldo akhir $\le 12$ poin) dan mengembalikan `payment_link_url` Sumopod.

     * `POST /payments/webhook/sumopod` — Menerima status `payment.completed`, `payment.failed`, atau `payment.expired`.

  7. **Laporan Kas Masuk (Cash-In Report)**

     * `GET /reports/cash-in?status=all|completed|pending|failed&month=2026-11` — Mengembalikan ringkasan nominal dan daftar transaksi `Berhasil`, `Pending`, dan `Gagal`.

  8. **Auto-Bulk Email Reminder Groups (Gmail Auto-BCC)**

     * `GET /notifications/bulk-email-groups?group=unpaid_invoices|quota_empty_or_low|pending_exam|new_module` — Menghasilkan daftar email grup dan URL `https://mail.google.com/mail/?view=cm&fs=1&bcc=...` yang otomatis mengisi kolom **BCC** Gmail.

  9. **Generative AI (Explainer, Intent Routing, Sentimen, & Messaging Webhook) + Data Science Analytics**

     * `POST /ai/explain` — Menghasilkan pembahasan konsep ramah anak berbasis RAG + Gemini API.

     * `POST /ai/chat` — Mengklasifikasikan pesan ke minimal 4 kelas *intent* (`tanya_materi`, `pembahasan_soal`, `info_kuota_pembayaran`, `jadwal_pengumuman`, atau `out_of_context`) dan mengarahkannya ke handler yang sesuai.

     * `POST /ai/sentiment` — Mengklasifikasikan ulasan siswa ke label `positif` atau `negatif` dan menyimpannya ke `student_feedbacks`.

     * `POST /ai/webhook/messaging` — Endpoint integrasi bot Telegram / WhatsApp Cloud API (uji gratis).

     * `GET /dashboard/scores` & `GET /dashboard/analytics` — Rekap nilai *real-time*, analitik EDA, dan prediksi siswa berisiko remedial.

* **Error Codes:** `400 Bad Request` (validasi Joi / saldo melebihi 12 poin / saldo kuota 0 / waktu exam sudah habis), `401 Unauthorized`, `403 Forbidden`, `404 Not Found`, `429 Too Many Requests`, `500 Internal Server Error`.

# 14. Security & Reliability

* **Anti-Leak Exam Reader & Server-Side Timer Enforcement:**

  * Untuk mencegah kebocoran soal dan kunci jawaban, API tidak pernah mengirimkan seluruh daftar soal dan kunci jawaban dalam satu respons awal. Soal dikirimkan **1-per-1** berdasarkan urutan `shuffled_question_ids` yang diacak unik per `attemptId`.

  * Validasi waktu ujian dilakukan di server dengan membandingkan waktu *submit* terhadap `expires_at` (`started_at + duration_minutes` dengan toleransi latensi jaringan $5\text{ detik}$).

* **Keamanan Unggah Gambar Soal:**

  * Middleware `multer` memvalidasi MIME type gambar (`image/jpeg`, `image/png`, `image/webp`) dan membatasi ukuran maksimal $2\text{ MB}$ untuk mencegah unggahan file berbahaya.

* **Keamanan API Key Sumopod & Webhook:**

  * API Key Sumopod dienkripsi menggunakan **AES-256-GCM** di server sebelum disimpan ke PostgreSQL. Endpoint *webhook* dilindungi `X-Webhook-Token` dan *idempotency check*.

* **Keandalan Cron Job Reset Bulanan (`00:00 AM` Tanggal 1):**

  * Penjadwal `node-cron` berjalan pada zona waktu **`Asia/Jakarta` (WIB)** dengan ekspresi `0 0 1 * *` disertai pemeriksaan *fail-safe lazy-reset* saat pengguna login agar saldo poin dipastikan hangus (`0`) tepat pada awal bulan.

* **Privasi Email Massal (Auto-BCC):**

  * Seluruh email siswa pada fitur pengingat massal wajib ditempatkan pada parameter **`bcc`** Gmail Compose.

# 15. Deployment & Infrastructure

* **Deployment Architecture:**

  * **Frontend Web App:** Di-deploy pada **Vercel** (Global Edge CDN).

  * **Backend Express API + Cron Scheduler & AI/DS FastAPI Service:** Di-deploy sebagai layanan terpisah (*decoupled*) pada **Render** atau **Koyeb**.

  * **Database & Image Storage:** Di-host pada **Neon / Supabase** (PostgreSQL + Storage Bucket untuk gambar soal exam).

* **Environment Variables (`.env.example`):**

  * Frontend: `VITE_API_BASE_URL`

  * Backend Express: `PORT`, `DATABASE_URL`, `STORAGE_BUCKET_URL`, `STORAGE_API_KEY`, `JWT_SECRET`, `ENCRYPTION_KEY`, `SUMOPOD_SANDBOX_URL`, `SUMOPOD_LIVE_URL`, `AI_SERVICE_URL`, `TZ=Asia/Jakarta`

  * AI & DS Service FastAPI: `GEMINI_API_KEY`, `MODEL_PATH`, `SENTIMENT_MODEL_PATH`, `DS_MODEL_PATH`, `VECTOR_DB_PATH`, `TELEGRAM_BOT_TOKEN`, `WHATSAPP_TEST_TOKEN`

* **CI/CD & Public Accessibility:** Automated deployment dari GitHub dengan sertifikat **SSL/HTTPS** aktif dan dukungan penuh peramban *mobile* maupun desktop.

# 16. Development Roadmap

* **Phase 1: Planning & Analysis (Minggu 1: 20 Nov – 26 Nov 2026)**

  * Penetapan kontrak API (*Exam Reader 1-per-1*, upload gambar/teks soal, papan pengumuman, Sumopod, kuota 12 poin, laporan kas masuk, Gmail Auto-BCC), skema PostgreSQL, dan *Data Dictionary* (dengan label eksplisit data *dummy*).

* **Phase 2: UI/UX Design (Minggu 1: 20 Nov – 26 Nov 2026)**

  * Desain *Mockup* di **Figma**: Dashboard Siswa (Pengumuman + Daftar Exam + Dompet Kuota), **Exam Reader 1-per-1** dengan *timer* & tombol *Next/Prev* bebas, Layar Nilai Akhir + Form Ulasan, serta Dashboard Pengajar (Uploader Soal Gambar/Teks, Editor Pengumuman, Laporan Kas Masuk, Pengaturan Sumopod, Analitik & Sentimen, dan Gmail BCC).

* **Phase 3: Backend & Database (Minggu 2: 27 Nov – 3 Des 2026)**

  * Implementasi tabel PostgreSQL (`users`, `announcements`, `quizzes`, `questions`, `quiz_attempts`, `student_feedbacks`, `payment_settings`, `transactions`, `quota_logs`).

  * Pembangunan RESTful API Express.js: unggah gambar soal, pengacakan urutan soal per user & endpoint 1-per-1, validasi *timer*, *Auto-Grading Engine*, CRUD pengumuman, integrasi Sumopod, *cron job* reset kuota tanggal 1 jam `00:00 AM` WIB, Laporan Kas Masuk, dan grup Gmail BCC.

* **Phase 4: Frontend Development (Minggu 2: 27 Nov – 3 Des 2026)**

  * Pembangunan UI React/Vite + Tailwind CSS untuk seluruh halaman siswa dan pengajar secara responsif (*mobile-first*).

* **Phase 5: AI & Data Science (Minggu 2: 27 Nov – 3 Des 2026)**

  * *Gen AI:* Penanganan *class imbalance*, *hyperparameter tuning*/augmentasi data, perbandingan $\ge 2$ model klasifikasi (*F1-score*), klasifikasi $\ge 4$ kelas *intent* + *routing*, model sentimen (`positif`/`negatif`), RAG + Gemini API + *Guardrails*, serta webhook Telegram/WA.

  * *Data Science:* *Data wrangling* + pencegahan *data leakage*, EDA, *feature engineering* + evaluasi dampak sebelum vs. sesudah, serta perbandingan $\ge 2$ model prediksi DS beserta dokumentasi keterbatasannya.

* **Phase 6: Integration (Minggu 3: 4 Des – 10 Des 2026)**

  * Integrasi *end-to-end* Frontend $\leftrightarrow$ Backend Express $\leftrightarrow$ Sumopod Sandbox $\leftrightarrow$ FastAPI AI & DS, serta sesi *mentoring* Advisor Teknikal.

* **Phase 7: Testing (Minggu 3 – Minggu 4: 8 Des – 16 Des 2026)**

  * Pengujian fungsional lengkap: pengacakan soal per user, tampilan 1 soal per layar, *Next* saat soal kosong maupun terisi, *timer* & *auto-submit*, tampilan nilai langsung, upload gambar soal & pengumuman ke *dashboard* siswa, batas kuota 12 poin, *reset* tanggal 1 pukul `00:00 AM`, *webhook* Sumopod, Gmail Auto-BCC, 4-class *intent routing*, sentimen, dan prediksi DS.

* **Phase 8: Deployment & Handover (Minggu 4: 17 Des – 31 Des 2026)**

  * Deployment final ke cloud publik, pengumpulan berkas akhir Capstone (tenggat 20 Desember 2026), dan sesi demo langsung bersama Ibu Tri Maya (24–31 Desember 2026).

# 17. Testing & Acceptance Criteria

* **Exam Reader 1-per-1, Randomization, Timer, & Navigation Testing:**

  * **Tampilan 1 Soal & Navigasi Bebas:** Siswa membuka Exam, memastikan hanya **1 soal** yang tampil di layar, lalu menekan tombol **Next** pada Soal 1 tanpa mengisi jawaban (kosong) dan pada Soal 2 setelah memilih jawaban; sistem wajib berpindah ke soal berikutnya dengan lancar pada kedua kondisi tersebut.

  * **Pengacakan Urutan Soal per User:** Dua akun siswa berbeda (User A dan User B) membuka paket Exam yang sama; urutan soal yang muncul wajib berbeda untuk mencegah kebocoran urutan jawaban.

  * **Timer Exam & Auto-Submit:** Pengajar mengatur durasi *timer* Exam (misal `2 menit` untuk pengujian). Saat siswa mengerjakan, *countdown timer* berjalan mundur dan ketika mencapai `00:00`, exam otomatis tersubmit dan langsung menampilkan **nilai akhir** siswa.

* **Teacher Question Upload (Image/Text) & Announcement Testing:**

  * Pengajar membuat paket Exam dan mengunggah soal berisi **gambar** serta soal berisi **teks**, lalu memublikasikannya; paket Exam beserta gambar soal wajib langsung muncul di *dashboard* siswa.

  * Pengajar membuat pengumuman baru pada menu pengumuman; pengumuman wajib langsung muncul pada bagian atas *dashboard* siswa.

* **Quota Lifecycle, Sumopod Payment, & Cash-In Report Testing:**

  * Validasi batas maksimal 12 poin, pemotongan 1 poin per GMeet/Exam, *auto-reset* tanggal 1 jam `00:00 AM` menjadi `0`, enkripsi API Key Sumopod, perubahan harga *dummy*, dan akurasi Laporan Kas Masuk (`Berhasil`, `Pending`, `Gagal`).

* **Auto-Bulk Email (Gmail Auto-BCC), Gen AI, & Data Science Testing:**

  * Klik pengingat per grup membuka Gmail Compose dengan email sasaran terisi otomatis pada kolom **BCC**.

  * Pengujian *intent routing* pada 4 kelas (`tanya_materi`, `pembahasan_soal`, `info_kuota_pembayaran`, `jadwal_pengumuman`), klasifikasi sentimen `positif`/`negatif`, pengujian webhook Telegram/WA uji gratis, serta penolakan $100\%$ dari minimal 10 pertanyaan *out-of-context*.

  * Verifikasi pencegahan *data leakage* pada pipeline DS, bukti peningkatan skor setelah *feature engineering*, dan kesesuaian label eksplisit data *dummy*.

# 18. Project Checklist (100% Aligned with `[Asah 2026] Checklist Tech Stack.xlsx`)

## 18.1 Full-Stack Development

### Main Quest (Mandatory)

* \[x\] **Solve a specific UMKM problem.** *(Menyelesaikan kendala koreksi kertas, pencegahan bocornya soal exam lewat reader 1-per-1 teracak & timer, distribusi pengumuman, kontrol kuota GMeet/Exam bulanan, pembayaran Sumopod, laporan kas masuk, dan pengingat email massal pada Bimbel Mentari).*

* \[x\] **Implement at least 2 core features.** *(Mengimplementasikan Exam Reader 1-per-1 Teracak + Timer & Auto-Grading, Upload Soal Gambar/Teks & Papan Pengumuman Pengajar, Sistem Kuota 12 Poin & Pembayaran Sumopod, Laporan Kas Masuk, serta Auto-Bulk Gmail BCC).*

* \[x\] **Ensure correct input-output behavior.** *(Validasi navigasi Next bebas isi/kosong, pengacakan soal per user, timer auto-submit, batas kuota maks. 12 poin, akurasi auto-grading 100%, dan sinkronisasi status transaksi).*

* \[x\] **Provide clear system feedback.** *(Countdown timer real-time, indikator soal terisi/kosong, tampilan nilai langsung setelah exam, banner pengumuman, status transaksi Berhasil/Pending/Gagal, dan pesan error informatif).*

* \[x\] **Deploy publicly and support mobile browsers.** *(Di-deploy ke Vercel & Render/Koyeb dengan desain Mobile-First Tailwind CSS).*

### Side Quest (Optional / Nilai Tambah)

* \[x\] **Decoupled frontend and backend.** *(Frontend React/Vite terpisah dari Backend Express.js via Axios).*

* \[x\] **REST API using Express.** *(Endpoint RESTful `/api/v1/...` menggunakan Express.js).*

* \[x\] **Schema validation.** *(Validasi input request menggunakan Joi).*

* \[x\] **Persistent database.** *(Database relasional PostgreSQL di Neon/Supabase).*

* \[x\] **Responsive UI.** *(Antarmuka responsif berbasis Tailwind CSS untuk ponsel, tablet, dan desktop).*

* \[x\] **Git/GitHub collaboration.** *(Kolaborasi terstruktur dengan Git branching, PR, dan GitHub Issues).*

## 18.2 Generative AI

### Main Quest (Mandatory)

* \[x\] **Define AI problem in README.** *(Mendefinisikan klasifikasi topik/intent, analisis sentimen, dan generasi penjelasan konsep ramah anak pada README).*

* \[x\] **Develop model using provided dataset.** *(Melatih model klasifikasi teks menggunakan dataset Kurikulum Merdeka SD/SMP dan korpus bimbel).*

* \[x\] **Perform preprocessing.** *(Case folding, noise cleaning, normalisasi, tokenisasi, stopword removal, dan vektorisasi).*

* \[x\] **Document data sources.** *(Mendokumentasikan seluruh sumber dataset di README dan Data Dictionary).*

* \[x\] **Compare at least 2 models/configurations.** *(Membandingkan minimal 2 model/konfigurasi klasifikasi teks menggunakan metrik Macro F1-Score pada tabel di README).*

* \[x\] **Provide online model serving API.** *(Menyajikan model AI melalui REST API FastAPI/Uvicorn secara online).*

### Side Quest (Optional / Nilai Tambah)

* \[x\] **Handle class imbalance & document in README.** *(Memeriksa distribusi kelas dari data DS, menerapkan `class_weight='balanced'` / SMOTE saat tidak seimbang, dan mendokumentasikan dampaknya di README).*

* \[x\] **Apply hyperparameter tuning / data augmentation & document impact.** *(Menerapkan `GridSearchCV` tuning dan augmentasi teks sinonim/parafrasa serta mencatat pengaruhnya terhadap F1-score di README).*

* \[x\] **Implement RAG.** *(Retrieval-Augmented Generation dengan ChromaDB/FAISS berisi ringkasan materi SD/SMP).*

* \[x\] **Implement intent classification ($\ge 4$ intent classes) & routing.** *(Klasifikasi ke 4 kelas intent utama: `tanya_materi`, `pembahasan_soal`, `info_kuota_pembayaran`, dan `jadwal_pengumuman` beserta logika routing otomatis).*

* \[x\] **Train supplementary model (Student Feedback Sentiment: `positif`/`negatif`).** *(Melatih model klasifikasi sentimen ulasan siswa setelah exam ke kelas `positif` dan `negatif` untuk ditampilkan pada Dashboard Pengajar).*

* \[x\] **Structured prompt engineering.** *(Template prompt terstruktur peran tutor ramah anak untuk Google Gemini API).*

* \[x\] **Implement chatbot guardrails.** *(Guardrail pembatas konteks yang menolak minimal 10 pertanyaan out-of-context secara santun).*

* \[x\] **Integrate with WhatsApp/Telegram (Free Test Account / Bot API).** *(Menyediakan endpoint webhook siap pakai untuk Telegram Bot API / WhatsApp Cloud API nomor uji gratis sebagai pelengkap Gmail Auto-BCC).*

* \[x\] **Provide API documentation.** *(Dokumentasi API interaktif Swagger/OpenAPI via FastAPI `/docs` dan README).*

## 18.3 Data Science

### Main Quest (Mandatory)

* \[x\] **Identify UMKM problem and data role.** *(Mengidentifikasi peran data nilai, durasi pengerjaan exam, dan utilitas kuota untuk evaluasi belajar).*

* \[x\] **Formulate business questions.** *(Merumuskan pertanyaan bisnis terkait topik tersulit, korelasi waktu pengerjaan terhadap nilai, dan prediksi ketuntasan).*

* \[x\] **Perform data wrangling.** *(Gathering, assessing, cleaning data kurikulum serta profil 50 siswa beserta Data Dictionary).*

* \[x\] **Analyze data and explain findings.** *(EDA statistik dan visual untuk menjelaskan pola kesulitan topik dan sebaran nilai).*

* \[x\] **Provide recommendations.** *(Rekomendasi strategis berbasis data bagi pengajar untuk sesi remedial prioritas).*

* \[x\] **Share usable analysis results.** *(Hasil analisis, grafik visualisasi, dan ekspor laporan CSV yang langsung digunakan pengajar).*

* \[x\] **Validate data accuracy.** *(Memvalidasi distribusi data dan akurasi agregasi bersama PIC UMKM).*

### Side Quest (Optional / Nilai Tambah)

* \[x\] **Explicitly label dummy/synthetic data & document generation/limitations.** *(Memberi label eksplisit bahwa dataset 50 siswa adalah data sintetis/dummy, mendokumentasikan proses pembuatannya dengan `Faker` + kalibrasi statistik UMKM, serta menjelaskan keterbatasannya).*

* \[x\] **Prevent data leakage in preprocessing & splitting.** *(Memisahkan `train/test split` terlebih dahulu sebelum transformasi *imputation*, *scaling*, dan *encoding* menggunakan `sklearn Pipeline`).*

* \[x\] **Build interactive dashboard.** *(Dasbor analitik interaktif terintegrasi pada Dashboard Pengajar).*

* \[x\] **Provide business indicators and filters.** *(Kartu KPI akademik dan keuangan dengan filter jenjang kelas, mapel, dan status transaksi).*

* \[x\] **Implement data upload/update.** *(Pembaruan data otomatis dari transaksi/exam terbaru dan unggah dataset CSV).*

* \[x\] **Perform feature engineering & evaluate before/after impact.** *(Membuat fitur turunan `topic_error_rate`, `avg_time_per_question`, `speed_accuracy_index`, `quota_utilization_rate`, dan membandingkan performa model sebelum vs. sesudah feature engineering).*

* \[x\] **Develop, compare ($\ge 2$ models), & document limitations of predictive models.** *(Membandingkan minimal 2 model prediksi risiko siswa tidak tuntas KKM seperti Logistic Regression vs. Random Forest dan mendokumentasikan keterbatasan model yang dipilih).*

* \[x\] **Integrate predictions into web application.** *(Menampilkan indikator siswa berisiko membutuhkan remedial langsung ke Dashboard Pengajar).*

# 19. Risks & Limitations

* **Technical Risks:**

  * *Cold Start pada Cloud Hosting Gratis & Ketepatan Eksekusi Cron:* Server hosting gratis dapat mengalami *sleep/cold start* yang berpotensi menunda eksekusi `node-cron` tepat pada tanggal 1 jam `00:00 AM` WIB.

  * *Batas Panjang URL Browser pada Gmail Redirect:* Jika daftar alamat email siswa dalam satu grup *BCC* sangat panjang, sebagian browser dapat memotong parameter URL.

  * *Keterlambatan Jaringan saat Memuat Gambar Soal 1-per-1:* Gambar soal dengan resolusi terlalu besar dapat memperlambat transisi antar soal pada jaringan seluler lambat.

* **Business & Data Risks:**

  * *Penentuan Tarif Resmi Poin & Keterbatasan Data Sintetis:* Harga per poin saat ini masih menggunakan angka *dummy*, dan dataset 50 siswa adalah data sintetis (*dummy*) yang memerlukan kalibrasi ulang secara bertahap seiring terkumpulnya data ujian riil siswa.

* **AI & External Service Limitations:**

  * *Rate Limit Gemini API (15 RPM)* dan ketergantungan pada ketersediaan layanan *webhook* eksternal Sumopod serta kuota pesan uji gratis WhatsApp/Telegram.

* **Mitigation Strategies:**

  1. **Fail-Safe Monthly Quota Reset:** Selain `node-cron` pada `0 0 1 * *` (`Asia/Jakarta`), sistem menerapkan pemeriksaan *lazy-reset* saat pengguna login atau mengakses endpoint kuota jika bulan berjalan berbeda dengan `last_reset_month` di database, sehingga jaminan hangus tanggal 1 jam `00:00 AM` tetap akurat $100\%$ meskipun server sempat *sleep*.

  2. **Kompresi & Validasi Gambar Soal:** Membatasi ukuran unggahan gambar maksimal $2\text{ MB}$ dengan format modern (`WEBP`/`JPEG`) dan menampilkan indikator *loading skeleton* ringan saat transisi soal 1-per-1.

  3. **Batching Otomatis Gmail BCC:** Membatasi maksimal 40 alamat email per tautan Gmail Compose dan memecahnya otomatis menjadi beberapa tombol *batch* jika penerima melebihi batas panjang URL.

  4. **Pengaturan Tarif Dinamis & Caching AI:** Menyediakan input harga yang mudah diubah kapan saja oleh admin/teacher, serta menerapkan *caching* pembahasan AI dan *fallback explanation* statis di database.

# 20. Appendix

* **References:**

  * Dokumen Project Plan Capstone Asah 2026 Tim **A26-CS007** (*Platform Evaluasi Kuis Mandiri dan Rekapitulasi Nilai Siswa Berbasis Web untuk Bimbel Mentari*).

  * Dokumentasi Teknis **Sumopod Managed Payment API** (`https://docs.sumopod.com/guides/managed-payment`).

  * Dokumen **`[Asah 2026] Checklist Tech Stack.xlsx`** (Main Quest & Side Quest Full-Stack, Generative AI, dan Data Science).

* **Dataset Sources:**

  * Capaian Pembelajaran & Modul Materi Kurikulum Merdeka Kemendikbudristek RI (Matematika & IPA SD Kelas 3–6 dan SMP Kelas 7–9).

  * Bank Soal Latihan Acuan Bimbel Mentari & Dataset Sintetis (*Dummy*) 50 Profil Siswa (disusun oleh Tim Data Science A26-CS007).

* **Additional Documentation:**

  * **Susunan Tim Pengembang Capstone A26-CS007:** Amin Sumartin (`AE340B6Y0165`), Ardiyan Dias Dwi Septiawan (`AE211B6Y0233`), Muhammad Rizal Anditama Nugraha (`FS335B6Y1938`), Yayan Hidayatulloh (`FS621B6Y1786`), Fahriaji Anjastrivinata (`FS013B6Y1874`), dan Evan Gavrila Andri (`DS001B6Y0523`).

---

# Lampiran D — Rekonsiliasi Implementasi & Status (Opsi A: Hybrid)

> **Disusun oleh:** Amin Sumartin / Martin (`AE340B6Y0165`) — Lead QA & koordinasi deployment.
> **Tujuan:** menyelaraskan isi PRD dengan kode yang benar-benar berjalan pada
> `Exatuy-main/`, sehingga tidak ada lagi perbedaan antara dokumen dan aplikasi.
> **Cara pakai:** bagian ini adalah **acuan yang berlaku** bila ada pertentangan
> dengan isi bab sebelumnya. Bab 9 (Technical Stack), bab 6 (System Workflow), dan
> bab 13 (API Specification) di dokumen ini masih memakai rancangan awal
> (React/Vite + Express + PostgreSQL) dan **wajib dibaca bersama Lampiran ini**.

## D.1 Keputusan arsitektur: Opsi A (Hybrid)

| Lapisan | Rancangan awal PRD | **Implementasi aktual (Opsi A)** | Alasan |
|---|---|---|---|
| Frontend | React/Vite + Axios | **JSP + Servlet + Bootstrap 5 + Chart.js** | sudah berjalan ±85%, tidak ditulis ulang |
| Backend inti | Node.js/Express | **Java 11 + Jakarta Servlet (`@WebServlet`)** | idem |
| Application server | — | **Apache Tomcat 10.1** | sudah dipakai |
| Database | PostgreSQL | **MySQL 8.0 (`examora_db`)** | sudah dipakai |
| Penjadwal | `node-cron` | **`ScheduledExecutorService`** di `AttendanceSchedulerListener` (tick 60 detik, idempoten) | tanpa proses Node terpisah |
| Gen AI & DS | Python FastAPI | **Python FastAPI + Uvicorn** (`ai-service/`) | tetap sesuai PRD |
| Vector store | ChromaDB/FAISS | **FAISS `IndexFlatIP` (default) & ChromaDB (opsi `RAG_BACKEND=chroma`)**, keduanya embedding TF-IDF milik proyek | offline, tanpa unduhan model ~80 MB |
| LLM | Google Gemini | **Gemini `gemini-2.0-flash`** + fallback statis & cache LRU | sesuai PRD |
| Storage gambar soal | Supabase/Cloudinary | **volume lokal `uploads/`** (di-mount ke container) | keputusan tim, cukup untuk UMKM |
| Hosting | Vercel + Render/Koyeb | **VPS + Docker Compose + Cloudflare** (`https://exatuy.my.id`) | satu tempat, hemat biaya |

## D.2 Skema database yang berjalan (`examora_db`)

Migrasi bersifat **idempoten** dan berada di `Exatuy-main/sql/`:

| Objek | Perubahan | File migrasi |
|---|---|---|
| `users` | `quota_balance` (0–12), `last_reset_month` `YYYY-MM`, `grade_level`, `pin_hash` | `add_quota_wallet.sql`, `add_student_pin.sql` |
| `quiz` | kolom `subject` (filter mata pelajaran) | `migration_payment_cashin_quota.sql` |
| `payment_settings` | `dummy_price_per_point`, `sumopod_webhook_token` (kolom lama `price_per_point` & `*_enc` tetap dibiarkan) | `reconcile_payment_settings.sql` |
| `transactions` | `payment_method` + baris idempotensi webhook | `migration_payment_cashin_quota.sql`, `reconcile_payment_settings.sql` |
| `information_board` | `category` (`Info Exam`/`Jadwal GMeet`/`Tagihan & Kuota`/`Umum`) + `target_grade` (`ALL`, `SD-1..SMP-9`) + index | `add_announcement_category_grade.sql` |
| `quota_logs` | tabel ledger mutasi poin (topup/exam/gmeet/monthly_reset) | `add_quota_wallet.sql` |
| `custom_pages` | `target_tag`, `admin_comment`, penonaktifan menu Tools & Labs | `add_custom_page_target_tag.sql`, `deactivate_tools_labs_menu.sql` |
| `student_feedbacks` | ⏳ belum diterapkan (milik Andrian, item `#5`) | — |
| `learning_materials` | ⏳ memakai tabel `materials` + `material_categories` yang sudah ada | — |

Catatan penting: kolom-kolom di atas **tidak otomatis ada** pada database hasil
dump lama. Sebelum demo, jalankan seluruh file migrasi di
`Exatuy-main/sql/` (urutan tidak ketat karena idempoten).

## D.3 Kontrak API aktual

**Core Web App (Java/Tomcat):**

| Endpoint | Fungsi | Item |
|---|---|---|
| `POST /LoginServlet` | Login email+password **atau email+PIN** (bcrypt, rate limit IP+email, lockout 15 menit) | `#23` |
| `GET /ExamServlet?action=dashboard\|list\|history` | Dashboard siswa, paket exam, riwayat | FR-001 |
| `GET /ExamServlet?action=start` | Mulai exam: validasi & **potong 1 poin** (`quota_logs`) | `#15` |
| `POST /GMeetServlet` | Buka sesi Google Meet/Drive: **potong 1 poin** (hanya POST) | `#14` |
| `GET/POST /PaymentSettingsServlet` | Pengaturan Sumopod (admin) & checkout kuota paket 4/8/12/poin kustom ≤ 12 | `#10`, `#13` |
| `GET /CashInReportServlet` | Laporan kas masuk per status + export CSV | `#16` |
| `GET /HealthServlet` → `/health` & `/api/v1/health` | Status DB, scheduler, dan keterjangkauan AI service | `#21` |
| `GET /AdminServlet?action=informationBoard` | CRUD pengumuman dengan kategori & target jenjang | `#17` |

**AI & DS microservice (FastAPI, `ai-service/`):** `POST /api/ai/chat` (`#2`),
`POST /api/ai/explain` (`#1`), `POST /api/ai/sentiment` (`#4`),
`POST /api/ai/webhook/messaging` (`#22`), `GET /api/ds/analytics` (`#7`),
`GET /health`, dokumentasi interaktif `GET /docs` (`#31`).

**Pemetaan role (`#28`)** — `com.examora.util.RoleMapper`: `peserta`/`orangtua`
→ `student`; `admin`/`teacher`/`owner` → `teacher`; role tak dikenal → `student`
(hak terendah).

**Klien Java → FastAPI (`#29`)** — `com.examora.service.AiServiceClient`
membaca `AI_SERVICE_BASE_URL`, timeout eksplisit, *fail-soft* (kegagalan AI tidak
membuat halaman 500).

## D.4 Status item gap analysis (per lampiran pembagian tugas terbaru)

| Item | Status | Bukti |
|---|---|---|
| `#1` Quiz Explainer Gemini | ✅ | `ai-service/app/llm.py`, endpoint `/api/ai/explain`, fallback statis |
| `#2` Intent ≥ 4 kelas + routing | ✅ | macro F1 **0.9492** (TF-IDF + LinearSVC) pada 60 baris data eval terpisah |
| `#3` RAG ChromaDB/FAISS | ✅ | 2 backend terbukti setara (`tests/test_rag_chroma.py`) |
| `#4` Sentimen positif/negatif | ✅ | macro F1 0.916, `POST /api/ai/sentiment` |
| `#5` Form bintang 1–5 + `student_feedbacks` | ⏳ Andrian | UI di `user/exam-result.jsp` belum ada |
| `#6` Guardrails ≥ 10 uji | ✅ | 14 out-of-context + 5 prompt-injection ditolak 100%, 8 kontrol lolos |
| `#7` Analitik & prediksi remedial | ✅ (mesin) | RF F1 0.825 / AUC 0.925, LR vs RF, FE before/after terdampak |
| `#8`, `#9` Sumopod & Gmail Auto-BCC | ⏳ Fahri | — |
| `#10` UI pengaturan pembayaran | ✅ (kode) | `admin/payment-settings.jsp`, checkout kuota |
| `#11`–`#13` Dompet 12 poin, reset, validasi | ✅ | `QuotaService`/`QuotaDAO` (`SELECT … FOR UPDATE`), reset bulanan terbukti jalan |
| `#14` GMeet potong 1 poin | ✅ terverifikasi | POST → 303 tautan, saldo 2→1, ledger `gmeet/-1` |
| `#15` Exam potong 1 poin | ✅ | `ExamServlet` → `QuotaService.consume("exam")` |
| `#16` Laporan kas masuk | ✅ | `CashInReportServlet` + CSV |
| `#17` Kategori & target jenjang | ✅ terverifikasi | siswa SD-4 hanya melihat pengumuman SD-4 |
| `#18` Badge kuota + hitung mundur | ✅ | `user/navbar.jspf` (badge `X / 12 Poin` + countdown, semua halaman) |
| `#19` Batas upload 2 MB | ✅ | `@MultipartConfig` + validasi server + teks/JS form |
| `#20` Empty state | ✅ (kode) | dashboard & `admin/transcript.jsp` |
| `#21` `GET /health` | ✅ terverifikasi | `status ok`, DB 1 ms, scheduler `started`, `ai_service.reachable` |
| `#22` Webhook Telegram/WA | ✅ (opsional) | `/api/ai/webhook/messaging`, verifikasi secret token |
| `#23` Login PIN siswa | ✅ | bcrypt (`$2a$`), 4–6 digit, rate limit ganda |
| `#24`, `#25`, `#27` Exam reader & rekap nilai | ✅ (kode) | zoom gambar, sinkronisasi `localStorage`, filter mapel |
| `#26` Cache + fallback statis | ✅ | LRU + rate limiter 15 RPM di `app/llm.py` |
| `#28` Mapping role | ✅ | `RoleMapper` + 4 unit test |
| `#29` Arsitektur hybrid | ✅ terverifikasi | `/health` melaporkan `ai_service.reachable: true` |
| `#30` Migrasi skema MySQL | ✅ | seluruh migrasi diterapkan & diverifikasi via `information_schema` |
| `#31` Dokumentasi, Swagger, `requirements.txt` | ✅ | `ai-service/README.md`, `docs/CODE_REVIEW.md`, `/docs`, `requirements.txt` (`-r ai-service/requirements.txt`) |

## D.5 Deployment publik

* **URL publik:** `https://exatuy.my.id` (Cloudflare → VPS ini, origin Tomcat `:8888`).
* **Prosedur deploy:** `mvn -B package` → salin `target/examora.war` ke `examora.war`
  → `docker compose up -d --build tomcat` (downtime ±10–20 detik).
* **AI service (opsional):** `docker compose --profile ai up -d ai-service`
  (di dalam jaringan Compose: `http://ai-service:8000`; dari host: port **8090**,
  dokumentasi `http://<host>:8090/docs`). Port host 8000/8001/8002 sudah terpakai
  layanan lain di VPS ini, karena itu dipetakan ke 8090.
* **Sebelum demo mitra (24–31 Desember 2026):** jalankan migrasi SQL terbaru,
  pastikan `examora.war` lebih baru dari commit terakhir, dan uji end-to-end di
  peramban ponsel (navbar responsif, tombol tidak bertumpuk).

## D.6 Risiko & tindak lanjut dokumen

1. Bab 9/13 PRD masih menyebut Express/PostgreSQL — **perbarui pada revisi PRD
   berikutnya** atau cukup rujuk Lampiran D ini saat presentasi.
2. `student_feedbacks` dan `learning_materials` belum ada tabelnya; jadwalkan
   migrasi bersamaan dengan pekerjaan Andrian (`#5`) dan Rizal/Fahri (FR-002).
3. Temuan kualitas kode dan status perbaikan dicatat terpisah di
   `Exatuy-main/docs/CODE_REVIEW.md` (dua putaran review).
