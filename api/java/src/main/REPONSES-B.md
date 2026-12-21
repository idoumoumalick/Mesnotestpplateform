# REPONSES-B.md — Partie B

## Question 1 — Requête HTTP pour accepter la réclamation 1

**Requête :**
```
PUT /api/decisions/1 HTTP/1.1
Host: localhost:8080
Content-Type: application/json
Content-Length: 60

{"statut":"acceptee","reponse":"Exercice 3 recompté.","nouvelleValeur":11}
```

**Réponse :**
```
HTTP/1.1 200 OK
Content-Type: application/json;charset=UTF-8

{"id":1,"statut":"acceptee","reponse":"Exercice 3 recompté.","noteId":2,"valeurNote":11.00}
```

---

## Question 2 — Pourquoi PUT ? Idempotence ?

**Pourquoi PUT ?**
PUT est sémantiquement correct pour remplacer l'état d'une ressource existante par un état connu. On ne crée pas une décision, on met à jour la réclamation avec une décision définitive.

**La route est-elle encore idempotente ?**
Non, au sens strict. L'idempotence signifie que répéter la même requête produit le même résultat. Ici, le premier PUT réussit (200) et les suivants retournent 409. L'état final de la ressource est bien le même (la réclamation reste traitée), mais le code de réponse change. La route est donc idempotente sur l'état de la ressource, mais pas sur le code HTTP retourné.

---

## Question 3 — Transaction, concurrence et jointures

**Sans transaction :**
Si la mise à jour de la réclamation réussit mais que la mise à jour de la note échoue (erreur réseau, contrainte), la réclamation serait marquée "acceptée" sans que la note ait changé. Les données seraient incohérentes.

**Deux enseignants simultanément :**
Sans `SELECT … FOR UPDATE`, les deux liraient le statut "ouverte", valideraient tous les deux, et deux décisions contradictoires pourraient être enregistrées. Le verrou `FOR UPDATE` force le second à attendre la fin de la transaction du premier ; il lira alors le statut mis à jour et recevra un 409.

**Pourquoi une seule requête avec jointures pour la liste ?**
Plusieurs requêtes séparées (N+1) multiplieraient les allers-retours réseau et les ouvertures de connexion. Une seule requête avec `JOIN` est atomique (données cohérentes à un instant T), plus performante, et plus lisible.

---

## Question 4 — Réclamation piégée et XSS

**La victime :** l'enseignant qui ouvre la page `decisions.html`.

**Ce qu'aurait pu faire l'auteur avec `innerHTML` :**
La seconde réclamation contient `<img src=x onerror="alert('XSS')">`. Si la vue utilisait `innerHTML` pour afficher le motif, le navigateur interpréterait la balise et exécuterait le gestionnaire `onerror`. L'attaquant aurait pu voler le cookie de session de l'enseignant, rediriger vers un faux site, ou effectuer des actions en son nom (CSRF depuis la page elle-même). En utilisant `textContent` (ou `document.createTextNode`), le contenu est traité comme du texte brut et aucun code ne s'exécute.

---

## Question 5 — Notification en temps réel : Polling, SSE ou WebSocket ?

**Choix recommandé : SSE (Server-Sent Events)**

- Le **polling** (interrogation périodique) est simple mais inefficace : il génère des requêtes inutiles même quand rien n'a changé.
- Le **WebSocket** est bidirectionnel, adapté aux chats ou jeux. Ici, seul le serveur envoie des événements à l'étudiant, la communication est unidirectionnelle.
- **SSE** est parfait : connexion HTTP persistante, le serveur pousse les événements quand une décision est prise, sans surcharge.

**Où choisir à qui envoyer chaque événement ?**
Le serveur doit maintenir une table des connexions SSE ouvertes, indexée par `etudiant_id`. Quand `DecisionDao.decider()` est appelé, il récupère le `etudiant_id` de la réclamation et envoie l'événement uniquement sur la connexion SSE de cet étudiant. Cela évite de diffuser les décisions de tous les étudiants à tout le monde.
