#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "$0")" && pwd)"
CAM_DIR="$ROOT_DIR/cam-simulation"
SCRIPT="$CAM_DIR/camera_client.py"

if [ ! -f "$SCRIPT" ]; then
  echo "[LOI] Khong tim thay file: $SCRIPT"
  exit 1
fi

export PYTHONUTF8=1
export HRM_FACE_API_URL="${HRM_FACE_API_URL:-http://localhost:8080/api/v1/attendance/scan-face}"

cd "$CAM_DIR"

if [ -x "$CAM_DIR/venv/bin/python3" ]; then
  PY_BIN="$CAM_DIR/venv/bin/python3"
elif [ -x "$CAM_DIR/.venv/bin/python3" ]; then
  PY_BIN="$CAM_DIR/.venv/bin/python3"
elif command -v python3 >/dev/null 2>&1; then
  PY_BIN="$(command -v python3)"
else
  PY_BIN="$(command -v python)"
fi

echo "[SCHOOL-HRM] Dang khoi chay Camera AI bang $PY_BIN..."
echo "[SCHOOL-HRM] API: $HRM_FACE_API_URL"
exec "$PY_BIN" "$SCRIPT" "$@"
