# Kebijakan Keamanan (Security Policy)

## Versi yang Didukung

| Versi | Didukung | Catatan |
|---|---|---|
| `main` (rilis berjalan di `https://exatuy.my.id`) | ✅ | menerima perbaikan keamanan |
| `examora.war` build lama (< rilis Agustus 2026) | ❌ | harap deploy ulang dari `main` |
| Fork / salinan pribadi | ❌ | gunakan rilis dari repositori ini |

---

## Melaporkan Kerentanan

**Jangan membuka issue publik untuk masalah keamanan.** Gunakan salah satu jalur privat:

1. **GitHub Security Advisory** (disarankan) — tab **Security → Report a vulnerability**
   pada repositori ini. Laporan bersifat privat dan hanya terlihat oleh maintainer.
2. **Maintainer repositori** `Capstone-Asah-A26-CS007/Exatuy` melalui pesan privat GitHub
   bila fitur advisory tidak tersedia.

Sertakan sebanyak mungkin informasi berikut:

- Deskripsi kerentanan dan komponen terdampak (mis. `ExamServlet`, `PaymentSettingsServlet`, `ai-service`).
- Langkah reproduksi (request/response, payload, atau screenshot tanpa data pribadi).
- Dampak yang mungkin terjadi (data apa yang bisa diakses/diubah).
- Saran perbaikan bila ada.

**Waktu respons yang kami targetkan:** konfirmasi awal ≤ 3 hari kerja, rencana perbaikan
≤ 14 hari kerja untuk temuan *high/critical*. Kami akan mengabari status perbaikan dan
mencantumkan kredit pelapor bila diinginkan.

Mohon **jangan** melakukan pengujian yang dapat mengganggu layanan (mis. DoS, spam email,
mengubah data siswa asli) dan jangan mengakses data milik pengguna lain lebih dari yang
diperlukan untuk membuktikan temuan.

---

## Cakupan

**Termasuk cakupan:** aplikasi web `https://exatuy.my.id` (Java/JSP/Servlet), AI & DS
microservice (FastAPI), konfigurasi container di repositori ini, serta alur autentikasi,
otorisasi, kuota, dan pembayaran.

**Di luar cakupan:** infrastruktur Cloudflare, penyedia pembayaran pihak ketiga
(gateway), layanan Google (Meet/Drive), serangan berbasis social engineering, dan
kerentanan pada dependensi yang sudah memiliki CVE publik tanpa dampak nyata pada
aplikasi ini.

---

## Kontrol Keamanan yang Sudah Diterapkan

| Area | Kontrol |
|---|---|
| Kata sandi | BCrypt (jBCrypt `$2a$`), PIN siswa 6 digit juga di-hash; lockout 5 percobaan gagal / 15 menit per IP + per akun |
| Sesi | `JSESSIONID` dengan `Secure`, `HttpOnly`, `SameSite=Lax`; regenerasi sesi saat login; logout menginvalidasi sesi |
| Transport | HTTPS di edge (Cloudflare) + `Strict-Transport-Security: max-age=31536000; includeSubDomains` |
| CSRF | Filter global dengan daftar putih eksplisit dan pembanding constant-time |
| XSS / header | Content-Security-Policy, `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`, `Referrer-Policy` |
| Injeksi SQL | Seluruh query memakai `PreparedStatement` |
| Otorisasi | Cek role di servlet (`admin`/`owner` vs `peserta`); parameter `userId`/`studentId` dari klien diabaikan (selalu memakai identitas sesi) |
| Kuota & pembayaran | Pemotongan poin atomik (`SELECT … FOR UPDATE`), validasi saldo 0–12 (CHECK constraint), webhook pembayaran dengan verifikasi token + idempotensi |
| Kredensial | API key gateway dienkripsi AES-256-GCM; kunci enkripsi wajib dari environment (gagal cepat bila tidak diset) |
| Data siswa | Watermark quiz tidak memuat PII (nama/ID/IP); laporan pentest #49 |
| AI service | Guardrails penolakan out-of-context, rate limit 15 RPM, fallback statis saat LLM gagal |
| Unggah berkas | Batas 2 MB untuk gambar soal, whitelist MIME (JPG/PNG/GIF/WebP) |

---

## Riwayat Perbaikan Keamanan

| Tanggal | Temuan | Status |
|---|---|---|
| Nov 2026 | **#47** Cookie sesi tanpa `Secure`/`SameSite` (CWE-1004) | **Diperbaiki** — `web.xml` `secure=true`, `CookieProcessor sameSiteCookies=lax`, listener `SessionCookieConfig`, HSTS |
| Nov 2026 | **#49** PII (nama, user ID, IP) terekspos di watermark quiz (CWE-200) | **Diperbaiki** — watermark diganti token acak non-PII (`EXATUY-…`) |
| Nov 2026 | **F1** Kunci enkripsi kredensial punya nilai default di kode | **Diperbaiki** — wajib dari environment |
| Nov 2026 | **F2/F3** Saldo kuota dan kredit poin pembayaran tidak atomik | **Diperbaiki** — kredit di dalam transaksi DB + webhook idempoten |
| Nov 2026 | **F5** CSRF: tanpa whitelist eksplisit, pembanding non-constant-time | **Diperbaiki** |
| Nov 2026 | **F8** PIN 4 digit & lockout tanpa penghitung per akun | **Diperbaiki** — 6 digit + penghitung per akun |

Temuan lain yang masih terbuka (prioritas rendah) didokumentasikan di
[`docs/CODE_REVIEW.md`](docs/CODE_REVIEW.md).

---

## Praktik Aman untuk Kontributor

- Jangan pernah meng-commit `.env`, dump database, atau kredensial apa pun
  (`.gitignore` sudah mengecualikan `.env`, `backups/`, `uploads/`, `*.war`).
- Gunakan data sintetis (`dummy_data = true`) untuk pengujian — lihat
  `sql/seed_demo_data.sql`.
- Set `EXATUY_ENCRYPTION_KEY` di server sebelum menyimpan kredensial gateway.
- Jalankan `mvn -B test` dan `pytest` sebelum membuka PR; sertakan test regresi untuk
  setiap perbaikan keamanan.
