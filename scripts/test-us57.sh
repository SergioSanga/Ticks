#!/bin/bash
# Script de test para US-57 Soft Delete User
# Uso: bash scripts/test-us57.sh
# Requiere: auth-service corriendo en localhost:8081

BASE="http://localhost:8081"
USERNAME="test-$(date +%s)"
EMAIL="${USERNAME}@test.com"
PASS="password123"

echo "=== US-57: Soft Delete User ==="
echo ""

# 1. CREAR USUARIO
echo "1. CREAR USUARIO (POST /users)"
ID=$(curl -s -X POST "$BASE/users" \
  -H "Content-Type: application/json" \
  -d "{\"username\":\"$USERNAME\",\"email\":\"$EMAIL\",\"password\":\"$PASS\",\"name\":\"Test User\"}" | python3 -c "import sys,json; print(json.load(sys.stdin)['id'])" 2>/dev/null)
echo "   Creado: $ID"
echo ""

# 2. LOGIN
echo "2. LOGIN (POST /auth/login)"
LOGIN=$(curl -s -X POST "$BASE/auth/login" \
  -H "Content-Type: application/json" \
  -d "{\"email\":\"$EMAIL\",\"password\":\"$PASS\"}")
REFRESH=$(echo "$LOGIN" | python3 -c "import sys,json; print(json.load(sys.stdin)['refreshToken'])" 2>/dev/null)
echo "   AccessToken: $(echo $LOGIN | python3 -c "import sys,json; print(json.load(sys.stdin)['accessToken'][:50]+'...')" 2>/dev/null)"
echo ""

# 3. SOFT DELETE
echo "3. SOFT DELETE (DELETE /users/{id})"
HTTP=$(curl -s -o /dev/null -w "%{http_code}" -X DELETE "$BASE/users/$ID" -H "X-User-Id: $ID")
[ "$HTTP" = "204" ] && echo "   ✅ 204 No Content" || echo "   ❌ $HTTP (esperado 204)"
echo ""

# 4. DUPLICADO (409)
echo "4. DELETE DUPLICADO (esperado 409)"
HTTP=$(curl -s -o /dev/null -w "%{http_code}" -X DELETE "$BASE/users/$ID" -H "X-User-Id: $ID")
[ "$HTTP" = "409" ] && echo "   ✅ 409 Conflict" || echo "   ❌ $HTTP (esperado 409)"
echo ""

# 5. UUID INEXISTENTE (400)
echo "5. DELETE UUID INEXISTENTE (esperado 400)"
HTTP=$(curl -s -o /dev/null -w "%{http_code}" -X DELETE "$BASE/users/00000000-0000-0000-0000-000000000000" -H "X-User-Id: $ID")
[ "$HTTP" = "400" ] && echo "   ✅ 400 Bad Request" || echo "   ❌ $HTTP (esperado 400)"
echo ""

# 6. LOGIN DEL BORRADO (401, antes daba 500)
echo "6. LOGIN USUARIO BORRADO (esperado 401)"
HTTP=$(curl -s -o /dev/null -w "%{http_code}" -X POST "$BASE/auth/login" \
  -H "Content-Type: application/json" \
  -d "{\"email\":\"$EMAIL\",\"password\":\"$PASS\"}")
[ "$HTTP" = "401" ] && echo "   ✅ 401 Unauthorized (fix aplicado)" || echo "   ❌ $HTTP (esperado 401)"
echo ""

# 7. REFRESH DEL BORRADO (401)
echo "7. REFRESH USUARIO BORRADO (esperado 401)"
HTTP=$(curl -s -o /dev/null -w "%{http_code}" -X POST "$BASE/auth/refresh" \
  -H "Content-Type: application/json" \
  -d "{\"refreshToken\":\"$REFRESH\"}")
[ "$HTTP" = "401" ] && echo "   ✅ 401 Unauthorized" || echo "   ❌ $HTTP (esperado 401)"
echo ""

echo "=== FIN ==="
