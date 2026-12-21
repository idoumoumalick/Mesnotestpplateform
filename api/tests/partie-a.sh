#!/bin/bash
# Partie A — Tests des réclamations (dépôt)
R=http://localhost:8080/api/reclamations
P=http://localhost:8080/mes-reclamations

ok()  { echo "[ATTENDU $1] [OBTENU $(echo $2 | grep -o 'HTTP/[^ ]* [0-9]*' | tail -1 | awk '{print $2}')]"; }

echo "=== A1 : Liste des réclamations de l'étudiant 3 (attendu 200) ==="
r=$(curl -si "$R?etudiant=3"); ok 200 "$r"; echo "$r" | tail -1

echo ""
echo "=== A2 : Paramètre etudiant manquant (attendu 400) ==="
r=$(curl -si "$R"); ok 400 "$r"; echo "$r" | tail -1

echo ""
echo "=== A3 : etudiant non entier (attendu 400) ==="
r=$(curl -si "$R?etudiant=abc"); ok 400 "$r"; echo "$r" | tail -1

echo ""
echo "=== A4 : Réclamation inconnue GET /api/reclamations/999 (attendu 404) ==="
r=$(curl -si "$R/999"); ok 404 "$r"; echo "$r" | tail -1

echo ""
echo "=== A5 : Motif trop court (attendu 400) ==="
r=$(curl -si -X POST "$R" -H "Content-Type: application/json" \
    -d '{"etudiantId":3,"noteId":1,"motif":"court"}')
ok 400 "$r"; echo "$r" | tail -1

echo ""
echo "=== A6 : etudiantId envoyé en texte (attendu 400) ==="
r=$(curl -si -X POST "$R" -H "Content-Type: application/json" \
    -d '{"etudiantId":"trois","noteId":1,"motif":"La question 2 était hors programme."}')
ok 400 "$r"; echo "$r" | tail -1

echo ""
echo "=== A7 : JSON mal formé (attendu 400) ==="
r=$(curl -si -X POST "$R" -H "Content-Type: application/json" \
    -d '{etudiantId:3,noteId:1}')
ok 400 "$r"; echo "$r" | tail -1

echo ""
echo "=== A8 : Note d'un autre étudiant (noteId=3 appartient à étudiant 4, attendu 404) ==="
r=$(curl -si -X POST "$R" -H "Content-Type: application/json" \
    -d '{"etudiantId":3,"noteId":3,"motif":"La question 2 était hors programme."}')
ok 404 "$r"; echo "$r" | tail -1

echo ""
echo "=== A9 : Dépôt correct (attendu 201) ==="
r=$(curl -si -X POST "$R" -H "Content-Type: application/json" \
    -d '{"etudiantId":3,"noteId":1,"motif":"La question 2 était hors programme."}')
ok 201 "$r"; echo "$r" | grep -i location; echo "$r" | tail -1

echo ""
echo "=== A10 : Second dépôt sur la même note (attendu 409) ==="
r=$(curl -si -X POST "$R" -H "Content-Type: application/json" \
    -d '{"etudiantId":3,"noteId":1,"motif":"La question 2 était hors programme."}')
ok 409 "$r"; echo "$r" | tail -1

echo ""
echo "=== A11 : Page mes-reclamations (attendu 200) ==="
r=$(curl -si "$P?etudiant=3"); ok 200 "$r"

echo ""
echo "=== A12 : Dépôt trop court par la page (attendu 400) ==="
r=$(curl -si -X POST "$P" \
    -d "etudiant=3&noteId=1&motif=court" \
    --data-urlencode "")
ok 400 "$r"

echo ""
echo "=== A13 : Accès direct à la JSP (attendu 404) ==="
r=$(curl -si "http://localhost:8080/WEB-INF/mes-reclamations.jsp"); ok 404 "$r"
