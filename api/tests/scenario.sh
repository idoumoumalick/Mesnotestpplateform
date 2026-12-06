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