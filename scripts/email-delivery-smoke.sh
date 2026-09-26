#!/bin/bash
# Smoke test de entrega de correos (auth-service).
#
# Uso:
#   EMAIL=user@example.test bash scripts/email-delivery-smoke.sh
#   BASE_URL=https://<host>/api/v1 EMAIL=user@example.test bash scripts/email-delivery-smoke.sh
#   HEALTH_URL=http://localhost:8081/actuator/health EMAIL=... bash scripts/email-delivery-smoke.sh
#   REGISTER=1 EMAIL=nuevo@test.com bash scripts/email-delivery-smoke.sh   # correo de verificacion
#
# Comprueba que las rutas que envian correo respondan 200 (o 503 si el SMTP no
# esta disponible) y nunca 500. La confirmacion final es manual: hay que revisar
# la bandeja de entrada de $EMAIL.

set -u

BASE_URL="${BASE_URL:-http://localhost:8080/api/v1}"
HEALTH_URL="${HEALTH_URL:-}"
EMAIL="${EMAIL:-}"
REGISTER="${REGISTER:-}"
BODY_FILE="$(mktemp)"
trap 'rm -f "$BODY_FILE"' EXIT

FAILED=0

pass() { echo "PASS  $1"; }
fail() { echo "FAIL  $1"; FAILED=1; }
warn() { echo "WARN  $1"; }

request() {
  local method="$1" path="$2" body="${3:-}"
  if [ -n "$body" ]; then
    curl -sS -o "$BODY_FILE" -w '%{http_code}' -X "$method" "$BASE_URL$path" \
      -H 'Content-Type: application/json' --data "$body" --max-time 30
  else
    curl -sS -o "$BODY_FILE" -w '%{http_code}' -X "$method" "$BASE_URL$path" --max-time 30
  fi
}

check_email_route() {
  local name="$1" path="$2" body="$3" expected="$4"
  local status
  status="$(request POST "$path" "$body")"
  local detail
  detail="$(tr -d '\n' < "$BODY_FILE" | head -c 300)"

  case "$status" in
    "$expected")
      pass "$name -> $status" ;;
    500)
      fail "$name -> 500 (fallo silencioso, revisar logs de auth-service): $detail" ;;
    503)
      fail "$name -> 503 (SMTP no disponible o mal configurado): $detail" ;;
    *)
      fail "$name -> $status (esperado $expected): $detail" ;;
  esac
}

if [ -z "$EMAIL" ]; then
  echo "Uso: EMAIL=<correo registrado> [BASE_URL=...] [HEALTH_URL=...] [REGISTER=1] $0"
  exit 2
fi

echo "BASE_URL=$BASE_URL"
echo "EMAIL=$EMAIL"
echo

if [ -n "$HEALTH_URL" ]; then
  health="$(curl -sS --max-time 15 "$HEALTH_URL" || true)"
  if echo "$health" | grep -q '"status":"UP"'; then
    pass "health -> UP"
  else
    fail "health -> sin UP en $HEALTH_URL: $(echo "$health" | head -c 200)"
  fi
fi

# 1. Recuperacion de contrasena: el correo debe salir hacia la direccion registrada.
check_email_route "forgot-password (cuenta registrada)" "/auth/forgot-password" \
  "{\"email\":\"$EMAIL\"}" 200

# 2. Direccion desconocida: responde igual (sin enumerar usuarios) y no envia nada.
unknown="no-existe-$(date +%s)@nowhere.invalid"
check_email_route "forgot-password (cuenta inexistente)" "/auth/forgot-password" \
  "{\"email\":\"$unknown\"}" 200

# 3. Verificacion de correo al registrarse (solo si REGISTER=1).
if [ "$REGISTER" = "1" ]; then
  suffix="$(date +%s)"
  check_email_route "register (correo de verificacion)" "/auth/register" \
    "{\"username\":\"smoke-$suffix\",\"email\":\"$EMAIL\",\"password\":\"SmokeTest123!\",\"name\":\"Smoke Test\"}" 201
fi

echo
if [ "$FAILED" -eq 0 ]; then
  echo "Las respuestas HTTP son correctes."
  echo "Paso final manual: revisar la bandeja de entrada de $EMAIL."
  echo "  - Recuperacion de contrasena: codigo de 6 digitos."
  if [ "$REGISTER" = "1" ]; then
    echo "  - Verificacion: link con token."
  fi
  echo "Si no llega el correo, revisar los logs de auth-service (SMTP_HOST/SMTP_FROM)."
else
  echo "Hay verificaciones fallidas (ver FAIL arriba)."
fi

exit "$FAILED"
