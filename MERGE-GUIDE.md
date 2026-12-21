# MERGE-GUIDE.md — Guide d'assemblage Git du devoir

## Contexte

- Branche commune de départ : `devoir` (créée à partir du tag `v6-servlet`)
- Branche étudiant A : `partie-a`
- Branche étudiant B : `partie-b`
- Tag final : `devoir-rendu`

---

## Étape 0 — Étape commune (à faire ENSEMBLE au début)

```bash
# Partir du tag v6-servlet
git checkout v6-servlet
git switch -c devoir

# Ajouter la table reclamation dans Base.java (déjà fait)
# Vérifier que l'application démarre :
cd api/java
mvn jetty:run
# Ctrl+C pour arrêter

git add .
git commit -m "Étape commune : table reclamation"
git push origin devoir
```

---

## Étape 1 — Étudiant A crée sa branche

```bash
# Depuis la branche devoir
git switch devoir
git switch -c partie-a

# Copier les fichiers de la partie A dans le projet :
# - src/main/java/mr/fst/mesnotes/DepotDao.java
# - src/main/java/mr/fst/mesnotes/HttpException.java
# - src/main/java/mr/fst/mesnotes/ReclamationServlet.java
# - src/main/java/mr/fst/mesnotes/MesReclamationsServlet.java
# - src/main/webapp/WEB-INF/mes-reclamations.jsp
# - api/tests/partie-a.sh
# - src/main/REPONSES-A.md

git add .
git commit -m "Partie A : dépôt des réclamations"
git push origin partie-a
```

---

## Étape 2 — Étudiant B crée sa branche

```bash
# Depuis la branche devoir (PAS depuis partie-a)
git switch devoir
git switch -c partie-b

# Copier les fichiers de la partie B dans le projet :
# - src/main/java/mr/fst/mesnotes/DecisionDao.java
# - src/main/java/mr/fst/mesnotes/HttpException.java  ← même fichier, identique
# - src/main/java/mr/fst/mesnotes/DecisionServlet.java
# - src/main/webapp/decisions.html
# - src/main/webapp/css/style.css
# - src/main/webapp/js/modele-decisions.js
# - src/main/webapp/js/vue-decisions.js
# - src/main/webapp/js/controleur-decisions.js
# - api/tests/partie-b.sh
# - src/main/REPONSES-B.md

git add .
git commit -m "Partie B : décision des réclamations"
git push origin partie-b
```

---

## Étape 3 — Assemblage final (ENSEMBLE, ~15 minutes)

```bash
# Revenir sur devoir
git switch devoir

# Merger partie-a
git merge partie-a
# Aucun conflit attendu si chacun n'a touché que ses fichiers

# Merger partie-b
git merge partie-b
# Si conflit sur HttpException.java (les deux l'ont créé identique) :
#   git checkout --ours src/main/java/mr/fst/mesnotes/HttpException.java
#   git add src/main/java/mr/fst/mesnotes/HttpException.java
#   git commit -m "Résolution conflit HttpException"
```

---

## Étape 4 — Vérification croisée

```bash
cd api/java
mvn jetty:run
```

Tester manuellement :
1. Ouvrir http://localhost:8080/mes-reclamations?etudiant=3
2. Déposer une réclamation sur la note 1 (motif d'au moins 10 caractères)
3. Ouvrir http://localhost:8080/decisions.html
4. Vérifier que la réclamation apparaît dans la liste
5. Accepter la réclamation avec une nouvelle note (ex: 14)
6. Retourner sur http://localhost:8080/mes-reclamations?etudiant=3
7. Vérifier que le statut est "acceptee", la réponse visible, et la note mise à jour

Lancer les scripts de test :
```bash
bash api/tests/partie-a.sh
bash api/tests/partie-b.sh
```

---

## Étape 5 — Rédiger INTEGRATION.md

Créer le fichier `INTEGRATION.md` à la racine du projet et décrire :
- Ce que vous avez testé ensemble
- Ce que vous avez constaté (réclamation visible côté enseignant, note mise à jour côté étudiant, etc.)
- Éventuels problèmes rencontrés et comment ils ont été résolus

---

## Étape 6 — Commit final et tag

```bash
git add .
git commit -m "Vérification commune"

git tag -a devoir-rendu -m "Devoir"

git push origin devoir partie-a partie-b devoir-rendu
```

---

## Résumé des fichiers par partie

| Fichier | Partie |
|---|---|
| `Base.java` (table reclamation) | Commun |
| `HttpException.java` | Commun (A et B l'utilisent) |
| `DepotDao.java` | A |
| `ReclamationServlet.java` | A |
| `MesReclamationsServlet.java` | A |
| `WEB-INF/mes-reclamations.jsp` | A |
| `api/tests/partie-a.sh` | A |
| `REPONSES-A.md` | A |
| `DecisionDao.java` | B |
| `DecisionServlet.java` | B |
| `decisions.html` | B |
| `css/style.css` | B |
| `js/modele-decisions.js` | B |
| `js/vue-decisions.js` | B |
| `js/controleur-decisions.js` | B |
| `api/tests/partie-b.sh` | B |
| `REPONSES-B.md` | B |
| `INTEGRATION.md` | Commun (assemblage) |

> **Règle importante :** chaque étudiant ne commit que dans les fichiers de sa partie.
> Ne jamais modifier `Base.java` après l'étape commune.
