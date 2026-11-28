#!/usr/bin/env bash

B=http://localhost:3000

E=$(curl -s -X POST "$B/api/auth/connexion" \
-H "Content-Type: application/json" \
-d '{"email":"etudiant1@fst.mr","motDePasse":"Etu2026!"}' \
| node -pe "JSON.parse(require('fs').readFileSync(0)).jeton")

if [ -z "$E" ]; then
    echo "Erreur : connexion échouée, aucun token reçu."
    exit 1
fi

echo "Token récupéré : ${E:0:20}..."

echo "Test GET /api/moi"

CODE=$(curl -s -o /dev/null -w "%{http_code}" \
"$B/api/moi" \
-H "Authorization: Bearer $E")

echo "Attendu : 200 | Obtenu : $CODE"

echo "Test GET /api/matieres"

CODE=$(curl -s -o /dev/null -w "%{http_code}" \
"$B/api/matieres" \
-H "Authorization: Bearer $E")

echo "Attendu : 200 | Obtenu : $CODE"

echo "Test GET /api/notes"

CODE=$(curl -s -o /dev/null -w "%{http_code}" \
"$B/api/notes" \
-H "Authorization: Bearer $E")

echo "Attendu : 200 | Obtenu : $CODE"

echo "Test GET /api/notes/1"

CODE=$(curl -s -o /dev/null -w "%{http_code}" \
"$B/api/notes/1" \
-H "Authorization: Bearer $E")

echo "Attendu : 200 | Obtenu : $CODE"

echo "Test GET /api/etudiants/3/moyenne"

CODE=$(curl -s -o /dev/null -w "%{http_code}" \
"$B/api/etudiants/3/moyenne" \
-H "Authorization: Bearer $E")

echo "Attendu : 200 | Obtenu : $CODE"

echo "Test GET /api/notes sans token"

CODE=$(curl -s -o /dev/null -w "%{http_code}" \
"$B/api/notes")

echo "Attendu : 401 | Obtenu : $CODE"

echo "Test GET /api/notes avec token tronqué"

FAUX="${E:0:20}"

CODE=$(curl -s -o /dev/null -w "%{http_code}" \
"$B/api/notes" \
-H "Authorization: Bearer $FAUX")

echo "Attendu : 401 | Obtenu : $CODE"