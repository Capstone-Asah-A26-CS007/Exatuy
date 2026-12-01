#!/bin/bash
# =============================================================================
# backup-db.sh — backup harian database Exatuy + retensi
# -----------------------------------------------------------------------------
# Kredensial dibaca dari .env (tidak pernah di-hardcode).
# Hasil: backups/examora_db_<YYYYmmdd_HHMMSS>.sql.gz  (+ file .md5)
# Retensi: hapus backup lebih tua dari RETENTION_DAYS (default 14 hari).
#
# Pemakaian:
#   ./scripts/backup-db.sh                 # backup
#   RETENTION_DAYS=30 ./scripts/backup-db.sh
#
# Cron harian 02:00 WIB (lihat scripts/install-cron.sh):
#   0 2 * * * /root/documents/tools/Exatuy/Exatuy-main/scripts/backup-db.sh >> /var/log/exatuy-backup.log 2>&1
# =============================================================================
set -euo pipefail

PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
ENV_FILE="${PROJECT_DIR}/.env"
BACKUP_DIR="${BACKUP_DIR:-${PROJECT_DIR}/backups}"
MYSQL_CONTAINER="${MYSQL_CONTAINER:-examora-mysql}"
RETENTION_DAYS="${RETENTION_DAYS:-14}"
DB_NAME="${MYSQL_DATABASE:-examora_db}"

log() { printf '[%s] %s\n' "$(date '+%Y-%m-%d %H:%M:%S %Z')" "$*"; }

if [ ! -f "$ENV_FILE" ]; then
  log "FATAL: .env tidak ditemukan di $ENV_FILE"
  exit 1
fi

# Ambil kredensial dari .env (hanya variabel yang dibutuhkan)
MYSQL_ROOT_PASSWORD="$(grep -E '^MYSQL_ROOT_PASSWORD=' "$ENV_FILE" | head -1 | cut -d= -f2- | tr -d '"'"'"' ')"
MYSQL_DATABASE="$(grep -E '^MYSQL_DATABASE=' "$ENV_FILE" | head -1 | cut -d= -f2- | tr -d '"'"'"' ')"
DB_NAME="${MYSQL_DATABASE:-$DB_NAME}"

if [ -z "${MYSQL_ROOT_PASSWORD:-}" ]; then
  log "FATAL: MYSQL_ROOT_PASSWORD kosong di .env"
  exit 1
fi

if ! docker ps --format '{{.Names}}' | grep -q "^${MYSQL_CONTAINER}$"; then
  log "FATAL: container ${MYSQL_CONTAINER} tidak berjalan"
  exit 1
fi

mkdir -p "$BACKUP_DIR"
STAMP="$(date '+%Y%m%d_%H%M%S')"
OUT="${BACKUP_DIR}/${DB_NAME}_${STAMP}.sql.gz"

log "Mulai backup ${DB_NAME} -> ${OUT}"
if docker exec "$MYSQL_CONTAINER" sh -c \
    "mysqldump -uroot -p\"${MYSQL_ROOT_PASSWORD}\" --no-tablespaces --single-transaction --routines --triggers ${DB_NAME}" \
    2>/dev/null | gzip -9 > "$OUT"; then
  md5sum "$OUT" > "${OUT}.md5"
  SIZE="$(du -h "$OUT" | cut -f1)"
  log "Backup selesai: ${SIZE} (md5 tersimpan)"
else
  log "FATAL: mysqldump gagal"
  rm -f "$OUT"
  exit 1
fi

# Verifikasi cepat: hasil dump harus memuat tabel.
# Catatan: jangan pakai `grep -q` di pipeline — dengan `set -o pipefail`, SIGPIPE
# dari grep yang berhenti lebih awal membuat pipeline dianggap gagal (false negative).
CREATES="$(zcat "$OUT" | grep -c 'CREATE TABLE' || true)"
if [ "${CREATES:-0}" -lt 1 ]; then
  log "FATAL: hasil dump tidak memuat CREATE TABLE — backup dicurigai korup"
  exit 1
fi
log "Verifikasi awal OK (${CREATES} tabel ditemukan, $(zcat "$OUT" | wc -l) baris)"

# Retensi
DELETED="$(find "$BACKUP_DIR" -maxdepth 1 -name "${DB_NAME}_*.sql.gz" -mtime "+${RETENTION_DAYS}" -print -delete | wc -l)"
log "Retensi ${RETENTION_DAYS} hari: ${DELETED} backup lama dihapus"

log "Selesai. Total: $(find "$BACKUP_DIR" -maxdepth 1 -name "${DB_NAME}_*.sql.gz" | wc -l) backup tersimpan"
