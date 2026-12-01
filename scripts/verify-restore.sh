#!/bin/bash
# =============================================================================
# verify-restore.sh — UJI RESTORE backup (bukti backup benar-benar bisa dipakai)
# -----------------------------------------------------------------------------
# Backup yang belum pernah di-restore dianggap belum ada. Skrip ini:
#   1. memilih backup terbaru (atau file yang diberikan sebagai argumen),
#   2. memulihkannya ke database sementara examora_restore_test,
#   3. membandingkan jumlah tabel & baris pada beberapa tabel inti,
#   4. menghapus database uji tersebut.
#
# Pemakaian:
#   ./scripts/verify-restore.sh                       # backup terbaru
#   ./scripts/verify-restore.sh backups/examora_db_XXX.sql.gz
# =============================================================================
set -euo pipefail

PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
ENV_FILE="${PROJECT_DIR}/.env"
BACKUP_DIR="${PROJECT_DIR}/backups"
MYSQL_CONTAINER="${MYSQL_CONTAINER:-examora-mysql}"
TEST_DB="${TEST_DB:-examora_restore_test}"
CORE_TABLES=(users quiz questions submissions information_board transactions quota_logs materials)

log() { printf '[%s] %s\n' "$(date '+%H:%M:%S')" "$*"; }
q()   { docker exec "$MYSQL_CONTAINER" sh -c "mysql -uroot -p\"$MYSQL_ROOT_PASSWORD\" -N -e \"$1\"" 2>/dev/null; }

[ -f "$ENV_FILE" ] || { log "FATAL: .env tidak ada"; exit 1; }
MYSQL_ROOT_PASSWORD="$(grep -E '^MYSQL_ROOT_PASSWORD=' "$ENV_FILE" | head -1 | cut -d= -f2- | tr -d '"'"'"' ')"
MYSQL_DATABASE="$(grep -E '^MYSQL_DATABASE=' "$ENV_FILE" | head -1 | cut -d= -f2- | tr -d '"'"'"' ')"
SOURCE_DB="${MYSQL_DATABASE:-examora_db}"

DUMP="${1:-}"
if [ -z "$DUMP" ]; then
  DUMP="$(ls -1t "$BACKUP_DIR"/${SOURCE_DB}_*.sql.gz 2>/dev/null | head -1 || true)"
fi
[ -n "$DUMP" ] && [ -f "$DUMP" ] || { log "FATAL: tidak ada file backup di $BACKUP_DIR"; exit 1; }
log "Menguji restore dari: $(basename "$DUMP") ($(du -h "$DUMP" | cut -f1))"

# Bersihkan sisa uji sebelumnya
q "DROP DATABASE IF EXISTS ${TEST_DB}; CREATE DATABASE ${TEST_DB};" >/dev/null
log "Database uji ${TEST_DB} dibuat"

log "Memulihkan (mungkin perlu 10-60 detik)…"
if ! zcat "$DUMP" | docker exec -i "$MYSQL_CONTAINER" sh -c \
      "mysql -uroot -p\"$MYSQL_ROOT_PASSWORD\" ${TEST_DB}" 2>/dev/null; then
  log "FATAL: restore gagal dijalankan"
  exit 1
fi
log "Restore selesai; membandingkan data dengan ${SOURCE_DB}"

STATUS=0
SRC_TABLES="$(q "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='${SOURCE_DB}';")"
DST_TABLES="$(q "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='${TEST_DB}';")"
printf '  %-22s asal=%-6s uji=%-6s\n' "tabel" "$SRC_TABLES" "$DST_TABLES"
[ "$SRC_TABLES" = "$DST_TABLES" ] || { log "  ! jumlah tabel berbeda"; STATUS=1; }

for t in "${CORE_TABLES[@]}"; do
  a="$(q "SELECT COUNT(*) FROM ${SOURCE_DB}.${t};" || echo '-')"
  b="$(q "SELECT COUNT(*) FROM ${TEST_DB}.${t};" || echo '-')"
  if [ "$a" = "$b" ]; then
    printf '  %-22s asal=%-8s uji=%-8s OK\n' "$t" "$a" "$b"
  else
    printf '  %-22s asal=%-8s uji=%-8s BEDA\n' "$t" "$a" "$b"
    STATUS=1
  fi
done

# Uji integritas nyata: query yang dipakai aplikasi harus jalan di DB hasil restore
if q "SELECT COUNT(*) FROM ${TEST_DB}.users WHERE role='admin';" >/dev/null 2>&1; then
  log "  query aplikasi pada DB hasil restore: OK"
else
  log "  ! query aplikasi gagal pada DB hasil restore"
  STATUS=1
fi

q "DROP DATABASE ${TEST_DB};" >/dev/null
log "Database uji dihapus"

if [ "$STATUS" -eq 0 ]; then
  log "HASIL: RESTORE TERVERIFIKASI ✔"
else
  log "HASIL: RESTORE BERMASALAH ✘ (periksa output di atas)"
fi
exit "$STATUS"
