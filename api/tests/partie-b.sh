#!/bin/bash
# Partie B — Tests des décisions
D=http://localhost:8080/api/decisions
N=http://localhost:8080/api/notes

ok() { echo "[ATTENDU $1] [OBTENU $(echo $2 | grep -o 'HTTP/[^ ]* [0-9]*' | tail -1 | awk '{print $2}')]"; }

echo "=== B1 : Liste des réclamations ouvertes (attendu 200) ==="
r=$(curl -si "$D"); ok 200 "$r"; echo "$r" | tail -1

echo ""
echo "=== B2 : Identifiant non numérique (attendu 400) ==="
r=$(curl -si -X PUT "$D/abc" -H "Content-Type: application/json" \
    -d '{"statut":"acceptee","reponse":"ok"}')
ok 400 "$r"; echo "$r" | tail -1

echo ""
echo "=== B3 : Réclamation inconnue (attendu 404) ==="
r=$(curl -si -X PUT "$D/999" -H "Content-Type: application/json" \
    -d '{"statut":"acceptee","reponse":"Exercice recompté."}')
ok 404 "$r"; echo "$r" | tail -1

echo ""
echo "=== B4 : JSON mal formé (attendu 400) ==="
r=$(curl -si -X PUT "$D/1" -H "Content-Type: application/json" \
    -d '{statut:acceptee}')
ok 400 "$r"; echo "$r" | tail -1

echo ""
echo "=== B5 : Statut inconnu (attendu 400) ==="
r=$(curl -si -X PUT "$D/1" -H "Content-Type: application/json" \
    -d '{"statut":"invalide","reponse":"Exercice recompté."}')
ok 400 "$r"; echo "$r" | tail -1

echo ""
echo "=== B6 : Réponse vide (attendu 400) ==="
r=$(curl -si -X PUT "$D/1" -H "Content-Type: application/json" \
    -d '{"statut":"acceptee","reponse":""}')
ok 400 "$r"; echo "$r" | tail -1

echo ""
echo "=== B7 : Nouvelle valeur pour un refus (attendu 400) ==="
r=$(curl -si -X PUT "$D/1" -H "Content-Type: application/json" \
    -d '{"statut":"refusee","reponse":"Non justifié.","nouvelleValeur":12}')
ok 400 "$r"; echo "$r" | tail -1

echo ""
echo "=== B8 : Nouvelle valeur de 25 (hors plage, attendu 400) ==="
r=$(curl -si -X PUT "$D/1" -H "Content-Type: application/json" \
    -d '{"statut":"acceptee","reponse":"Exercice recompté.","nouvelleValeur":25}')
ok 400 "$r"; echo "$r" | tail -1

echo ""
echo "=== B9 : Acceptation avec nouvelle valeur 11 (attendu 200) ==="
r=$(curl -si -X PUT "$D/1" -H "Content-Type: application/json" \
    -d '{"statut":"acceptee","reponse":"Exercice 3 recompté.","nouvelleValeur":11}')
ok 200 "$r"; echo "$r" | tail -1

echo ""
echo "=== B10 : Seconde décision sur la même réclamation (attendu 409) ==="
r=$(curl -si -X PUT "$D/1" -H "Content-Type: application/json" \
    -d '{"statut":"refusee","reponse":"Déjà traitée."}')
ok 409 "$r"; echo "$r" | tail -1

echo ""
echo "=== B11 : Vérification de la note de l'étudiant 3 (valeur doit être 11) ==="
r=$(curl -si "$N?etudiant=3"); ok 200 "$r"; echo "$r" | tail -1
