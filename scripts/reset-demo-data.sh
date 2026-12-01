#!/bin/bash
# =============================================================================
# reset-demo-data.sh — bersihkan DATA DEMO/UJI sebelum serah terima ke mitra
# -----------------------------------------------------------------------------
# Prinsip aman:
#   1. Backup otomatis tepat sebelum reset (via scripts/backup-db.sh)
#   2. Cetak PREVIEW jumlah baris yang akan dihapus/dipertahankan
#   3. Wajib memakai flag --confirm untuk benar-benar menghapus
#   4. Whitelist tegas: akun admin/guru, konfigurasi, template, dan master
#      pengaturan tidak pernah dihapus
#
# Yang dihapus: seluruh data transaksional (ujian, jawaban, kuis, soal, presensi,
# keuangan/pembayaran, kuota, materi, pengumuman, tautan Meet, file, testimoni,
# gamifikasi, chat) dan akun SISWA (role=peserta).
#
# Yang dipertahankan: users role=admin (owner & pengajar), app_settings,
# payment_settings, notification_templates, material_categories,
# question_categories, session_packages, custom_pages.
#
# Pemakaian:
#   ./scripts/reset-demo-data.sh                 # hanya preview (aman)
#   ./scripts/reset-demo-data.sh --confirm       # eksekusi
# =============================================================================
set -euo pipefail

PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
ENV_FILE="${PROJECT_DIR}/.env"
MYSQL_CONTAINER="${MYSQL_CONTAINER:-examora-mysql}"
MYSQL_DATABASE="$(grep -E '^MYSQL_DATABASE=' "$ENV_FILE" | head -1 | cut -d= -f2- | tr -d '"'"'"' ')"
DB="${MYSQL_DATABASE:-examora_db}"
CONFIRM="${1:-}"

log() { printf '[%s] %s\n' "$(date '+%H:%M:%S')" "$*"; }

[ -f "$ENV_FILE" ] || { log "FATAL: .env tidak ada"; exit 1; }
MYSQL_ROOT_PASSWORD="$(grep -E '^MYSQL_ROOT_PASSWORD=' "$ENV_FILE" | head -1 | cut -d= -f2- | tr -d '"'"'"' ')"
[ -n "$MYSQL_ROOT_PASSWORD" ] || { log "FATAL: MYSQL_ROOT_PASSWORD kosong"; exit 1; }

run_sql() { docker exec -i "$MYSQL_CONTAINER" sh -c "mysql -uroot -p\"$MYSQL_ROOT_PASSWORD\" $DB" 2>/dev/null; }
count()   { docker exec "$MYSQL_CONTAINER" sh -c "mysql -uroot -p\"$MYSQL_ROOT_PASSWORD\" -N -e \"SELECT COUNT(*) FROM $DB.$1;\"" 2>/dev/null; }

# Tabel yang isinya dibersihkan (urutan tidak penting: FK dimatikan saat eksekusi)
DELETE_TABLES=(
  answers arena_answers arena_participants arena_sessions submissions
  quiz_questions quiz_access_codes user_quiz_access quiz_exemptions quiz_sessions
  retake_codes quiz questions
  attendance_records attendance_sessions
  quota_logs transactions invoices student_packages
  user_achievements user_points point_transactions achievements
  chat_messages files file_folders file_downloads file_permissions
  materials material_downloads information_board meet_links testimonials
  notification_queue expenses audit_log error_log
)

KEEP_NOTE=("users(role=admin)" app_settings payment_settings notification_templates
           material_categories question_categories session_packages custom_pages)

log "=== PREVIEW data yang akan dihapus pada ${DB} ==="
TOTAL=0
for t in "${DELETE_TABLES[@]}"; do
  c="$(count "$t" || echo 0)"
  [ "${c:-0}" -gt 0 ] && printf '  %-24s %s baris\n' "$t" "$c"
  TOTAL=$((TOTAL + ${c:-0}))
done
STUDENTS="$(count "users WHERE role='peserta'" || echo 0)"
printf '  %-24s %s akun\n' "users(role=peserta)" "$STUDENTS"
TOTAL=$((TOTAL + ${STUDENTS:-0}))
log "Total baris akan dihapus: ${TOTAL}"

log "=== DIPERTAHANKAN ==="
for k in "${KEEP_NOTE[@]}"; do printf '  %s\n' "$k"; done
JML_ADMIN="$(count "users WHERE role='admin'" || echo 0)"
log "Akun admin/owner yang dipertahankan: ${JML_ADMIN}"

if [ "$CONFIRM" != "--confirm" ]; then
  log "PREVIEW selesai (tidak ada data yang dihapus). Jalankan ulang dengan --confirm untuk eksekusi."
  exit 0
fi

log "Membuat backup tepat sebelum reset…"
"${PROJECT_DIR}/scripts/backup-db.sh" | tail -3

log "Menghapus data transaksional…"
{
  echo "SET FOREIGN_KEY_CHECKS=0;"
  echo "START TRANSACTION;"
  for t in "${DELETE_TABLES[@]}"; do
    echo "DELETE FROM \`$t\`;"
  done
  echo "DELETE FROM users WHERE role='peserta';"
  echo "COMMIT;"
  echo "SET FOREIGN_KEY_CHECKS=1;"
} | run_sql

log "=== HASIL SESUDAH RESET ==="
for t in quiz questions submissions transactions quota_logs information_board materials testimonials; do
  printf '  %-22s %s baris\n' "$t" "$(count "$t" || echo '?')"
done
printf '  %-22s %s akun\n' "users(role=admin)" "$(count "users WHERE role='admin'" || echo '?')"
printf '  %-22s %s akun\n' "users(role=peserta)" "$(count "users WHERE role='peserta'" || echo '?')"

log "SELESAI. Data demo dibersihkan; akun guru & konfigurasi utuh."
log "Untuk mengisi ulang data contoh: jalankan sql/seed_demo_data.sql"
