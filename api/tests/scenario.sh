#!/bin/bash

# ============================================================
# Partie 2 — Notre API Java (port 8080)
# ============================================================
B2=http://localhost:8080

echo ""
echo "=== Notre API Java (8080) ==="

# Fonction d'aide : affiche "OK / KO" à côté du code attendu
verifier() {
  local attendu="$1"
  local obtenu="$2"
  local label="$3"
  if [ "$obtenu" = "$attendu" ]; then
    echo "  OK  $label : attendu=$attendu obtenu=$obtenu"
  else
    echo "  KO  $label : attendu=$attendu obtenu=$obtenu"
  fi
}

# GET /api/matieres → 200
code=$(curl -s -o /dev/null -w "%{http_code}" "$B2/api/matieres")
verifier 200 "$code" "GET /api/matieres"

# GET /api/notes?etudiant=3 → 200
code=$(curl -s -o /dev/null -w "%{http_code}" "$B2/api/notes?etudiant=3")
verifier 200 "$code" "GET /api/notes?etudiant=3"

# GET /api/notes?etudiant=abc → 400
code=$(curl -s -o /dev/null -w "%{http_code}" "$B2/api/notes?etudiant=abc")
verifier 400 "$code" "GET /api/notes?etudiant=abc"

# GET /api/notes?etudiant=3 OR 1=1 → 400
code=$(curl -s -o /dev/null -w "%{http_code}" "$B2/api/notes?etudiant=3%20OR%201=1")
verifier 400 "$code" "GET /api/notes?etudiant=3 OR 1=1 (injection)"

# GET /api/notes?etudiant=3 UNION … → 400
code=$(curl -s -o /dev/null -w "%{http_code}" "$B2/api/notes?etudiant=3%20UNION%20SELECT%201,1,1,1,1")
verifier 400 "$code" "GET /api/notes?etudiant=3 UNION SELECT (injection)"

# GET /releve?etudiant=3 → 200
code=$(curl -s -o /dev/null -w "%{http_code}" "$B2/releve?etudiant=3")
verifier 200 "$code" "GET /releve?etudiant=3"

# GET /WEB-INF/releve.jsp → 404
code=$(curl -s -o /dev/null -w "%{http_code}" "$B2/WEB-INF/releve.jsp")
verifier 404 "$code" "GET /WEB-INF/releve.jsp"

# POST /releve valeur=25 → 400
code=$(curl -s -o /dev/null -w "%{http_code}" \
  -d "etudiant=3&matiereId=1&valeur=25" "$B2/releve")
verifier 400 "$code" "POST /releve valeur=25"

# POST /releve note correcte → 302
code=$(curl -s -o /dev/null -w "%{http_code}" \
  -d "etudiant=3&matiereId=1&valeur=12&commentaire=test" "$B2/releve")
verifier 302 "$code" "POST /releve valeur=12 (redirection PRG)"





# ============================================================
# Scénario API Spring (TP 7) — port 8081 uniquement
# Pas de dépendance à Jetty (8080) ni à l'API auth (3000)
# ============================================================
B3=http://localhost:8081
J="Content-Type: application/json"

echo "=== API Spring (8081) ==="

verifier() {
  local attendu="$1"; local obtenu="$2"; local label="$3"
  if [ "$obtenu" = "$attendu" ]; then
    echo "  OK  $label : attendu=$attendu obtenu=$obtenu"
  else
    echo "  KO  $label : attendu=$attendu obtenu=$obtenu"
  fi
}

# --- Lectures (200) ---
code=$(curl -s -o /dev/null -w "%{http_code}" "$B3/api/matieres")
verifier 200 "$code" "GET /api/matieres"

code=$(curl -s -o /dev/null -w "%{http_code}" "$B3/api/notes?etudiant=3")
verifier 200 "$code" "GET /api/notes?etudiant=3"

code=$(curl -s -o /dev/null -w "%{http_code}" "$B3/api/notes/1")
verifier 200 "$code" "GET /api/notes/1"

code=$(curl -s -o /dev/null -w "%{http_code}" "$B3/api/etudiants/3/moyenne")
verifier 200 "$code" "GET /api/etudiants/3/moyenne"

# --- Paramètres refusés (400) ---
code=$(curl -s -o /dev/null -w "%{http_code}" "$B3/api/notes?etudiant=abc")
verifier 400 "$code" "GET /api/notes?etudiant=abc"

code=$(curl -s -o /dev/null -w "%{http_code}" --get "$B3/api/notes" --data-urlencode "etudiant=3 OR 1=1")
verifier 400 "$code" "GET /api/notes?etudiant=3 OR 1=1 (injection)"

# --- POST correct (201 + Location) ---
RESP=$(curl -s -D - -X POST "$B3/api/notes" -H "$J" \
  -d '{"etudiantId":4,"matiereId":2,"valeur":14.5,"commentaire":"Bien"}')
code=$(echo "$RESP" | head -1 | awk '{print $2}')
NEW_ID=$(echo "$RESP" | grep -i "^Location:" | tr -d '\r' | sed 's#.*/##')
verifier 201 "$code" "POST /api/notes"

# --- POST invalides (400) ---
code=$(curl -s -o /dev/null -w "%{http_code}" -X POST "$B3/api/notes" -H "$J" \
  -d '{"etudiantId":4,"matiereId":1,"valeur":25}')
verifier 400 "$code" "POST /api/notes valeur=25"

code=$(curl -s -o /dev/null -w "%{http_code}" -X POST "$B3/api/notes" -H "$J" \
  -d '{"etudiantId":4,"matiereId":1,"valeur":12')
verifier 400 "$code" "POST /api/notes JSON mal formé"

# --- PATCH (200) ---
code=$(curl -s -o /dev/null -w "%{http_code}" -X PATCH "$B3/api/notes/$NEW_ID" -H "$J" \
  -d '{"valeur":16}')
verifier 200 "$code" "PATCH /api/notes/$NEW_ID"

# --- DELETE (204 puis 404) ---
code=$(curl -s -o /dev/null -w "%{http_code}" -X DELETE "$B3/api/notes/$NEW_ID")
verifier 204 "$code" "DELETE /api/notes/$NEW_ID"

code=$(curl -s -o /dev/null -w "%{http_code}" -X DELETE "$B3/api/notes/$NEW_ID")
verifier 404 "$code" "DELETE /api/notes/$NEW_ID (2e fois)"