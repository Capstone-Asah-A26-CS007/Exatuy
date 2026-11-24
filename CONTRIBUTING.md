# Panduan Kontribusi (Contributing)

Terima kasih sudah ingin berkontribusi pada **Exatuy** — platform evaluasi kuis & exam
mandiri untuk Bimbel Mentari (Capstone A26-CS007). Dokumen ini menjelaskan cara
menyiapkan lingkungan, aturan kode, dan alur kontribusi agar perubahan mudah ditinjau.

---

## 1. Menyiapkan Lingkungan

### Prasyarat

| Kebutuhan | Versi |
|---|---|
| JDK | 11+ |
| Maven | 3.8+ |
| Docker & Docker Compose | 20.10+ / v2+ |
| Python (untuk AI/DS service) | 3.11+ |
| MySQL | 8.0 (disediakan Docker Compose) |

### Menjalankan aplikasi inti (Java + MySQL)

```bash
cp .env.example .env          # isi MYSQL_* dan (opsional) kredensial gateway pembayaran
docker compose up -d          # Tomcat + MySQL
# Akses: http://localhost:8888
```

### Menjalankan AI & DS service (opsional)

```bash
cd ai-service
python3 -m venv .venv && .venv/bin/pip install -r requirements.txt
.venv/bin/python -m scripts.train_intent     # latih model intent
.venv/bin/python -m scripts.build_index      # bangun index RAG
.venv/bin/uvicorn app.main:app --port 8000   # Swagger: /docs
```

Atau lewat Compose: `docker compose --profile ai up -d ai-service` (host port **8090**).

### Akun default (data demo)

| Peran | Email | Password |
|---|---|---|
| Owner | `owner@belajarku.id` | `Admin123!` |
| Pengajar | `pengajar@belajarku.id` | `Guru123!` |
| Siswa | `siswa@belajarku.id` | `Siswa123!` |

Data contoh diisi lewat `sql/seed_demo_data.sql`.

---

## 2. Migrasi Database

Semua perubahan skema **wajib** berupa file baru di `sql/` dan **idempoten**
(aman dijalankan berulang):

- Bungkus `ALTER` dengan pengecekan `information_schema` di dalam stored procedure.
- Taruh DDL **sebelum** `INSERT` yang menyebut kolom baru tersebut.
- Terapkan dengan: `docker exec -i examora-mysql sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" examora_db' < sql/<nama>.sql`.
- Tambahkan file baru itu ke daftar migrasi di `README.md` (bagian Deployment) dan `docs/PRD.md` Lampiran D.

---

## 3. Gaya Kode

**Java / JSP**
- Nama kelas & method mengikuti konvensi Java standar; komentar dan pesan pengguna
  dalam Bahasa Indonesia agar konsisten dengan aplikasi.
- Query database **wajib** `PreparedStatement` (tidak ada string concatenation).
- Aturan bisnis (kuota, pembayaran) diletakkan di `service/` — jangan diduplikasi di
  servlet atau JSP.
- JSP tidak mendefinisikan variabel bernama sama dengan yang dideklarasikan
  `sidebar.jsp`/fragmen yang di-include (static include menggabungkan source).

**Python (ai-service)**
- Setiap modul punya tanggung jawab tunggal; `router.py` hanya mengorkestrasi.
- Model/konfigurasi dibaca dari environment (`app/config.py`), tidak pernah hardcode kredensial.
- Guardrail, retrieval, dan klasifikasi **wajib** punya test di `tests/`.

**Commit & branch**
- Branch: `feat/<ringkas>`, `fix/<ringkas>`, `docs/<ringkas>`, `chore/<ringkas>`.
- Commit mengikuti Conventional Commits, contoh:
  `fix(quota): potong 1 poin hanya saat sesi baru dibuat`.
- Satu PR = satu tujuan; hindari mencampur refactor besar dengan perbaikan bug.

---

## 4. Sebelum Membuka Pull Request

Jalankan keduanya dan pastikan hijau:

```bash
# Java: 57+ unit test
docker run --rm -v "$PWD":/app -w /app -v /root/.m2:/root/.m2 \
  maven:3.9-eclipse-temurin-11 mvn -B test

# Python AI/DS: 70 test
cd ai-service && .venv/bin/python -m pytest -q
```

Checklist PR:

- [ ] `mvn -B package` sukses dan JSP yang diubah sudah dibuka manual (JSP dikompilasi saat pertama kali diminta — `BUILD SUCCESS` tidak menjamin JSP valid)
- [ ] Migrasi baru idempoten dan sudah diuji dua kali
- [ ] Tidak ada kredensial/`.env`/dump database yang ikut ter-commit
- [ ] Endpoint baru sudah ditambahkan ke daftar *public path* filter bila memang publik
  (`AuthFilter`) atau dilindungi role dengan benar
- [ ] Test regresi untuk bug yang diperbaiki (bukan hanya untuk fitur baru)
- [ ] Deskripsi PR menyebut item gap analysis yang ditutup (mis. `#17`) dan cara mengujinya

---

## 5. Proses Review

1. Buka PR ke `main` dengan deskripsi: masalah, pendekatan, bukti uji (log/screenshot), risiko.
2. Minimal **satu** reviewer (Lead QA) menyetujui. Reviewer memeriksa: kebenaran logika,
   keamanan (CSRF/otorisasi/SQL), dan apakah aturan bisnis tetap terpusat di service.
3. Perbaiki temuan review di commit terpisah agar mudah ditinjau.
4. Setelah merge, deployment ke `https://exatuy.my.id` dilakukan manual:
   `mvn package` → `cp target/examora.war examora.war` → `docker compose up -d --build tomcat`
   → verifikasi `GET /health`.

---

## 6. Melaporkan Bug & Usulan Fitur

- Gunakan **GitHub Issues**. Sertakan: langkah reproduksi, hasil yang diharapkan,
  hasil aktual, peran akun (owner/pengajar/siswa), dan tangkapan layar bila ada.
- Untuk masalah **keamanan**, jangan buka issue publik — ikuti [SECURITY.md](SECURITY.md).

---

## 7. Lisensi Kontribusi

Dengan berkontribusi, kamu menyetujui bahwa kontribusimu dilisensikan dengan
**MIT License** yang sama seperti proyek ini (lihat [LICENSE](LICENSE)).
