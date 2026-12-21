# REPONSES-A.md — Partie A

## Question 1 — Requêtes HTTP : page vs API

**Requête envoyée par le navigateur (formulaire HTML) :**
```
POST /mes-reclamations HTTP/1.1
Host: localhost:8080
Content-Type: application/x-www-form-urlencoded
Content-Length: 62

etudiant=3&noteId=1&motif=La+question+2+%C3%A9tait+hors+programme.
```

**Requête envoyée par curl vers l'API :**
```
POST /api/reclamations HTTP/1.1
Host: localhost:8080
Content-Type: application/json
Content-Length: 71

{"etudiantId":3,"noteId":1,"motif":"La question 2 était hors programme."}
```

**Pourquoi un formulaire HTML ne peut pas envoyer du JSON ?**
La spécification HTML définit uniquement deux encodages pour les formulaires : `application/x-www-form-urlencoded` et `multipart/form-data`. Le navigateur sérialise les champs en paires `clé=valeur`, pas en JSON. Pour envoyer du JSON, il faut obligatoirement JavaScript (`fetch` ou `XMLHttpRequest`).

---

## Question 2 — F5 sans redirection (Post/Redirect/Get)

Sans la redirection après un POST, le navigateur garde en mémoire la dernière requête POST. Si l'étudiant appuie sur F5, le navigateur propose de « renvoyer le formulaire » et, s'il accepte, la même réclamation est soumise une seconde fois. Cela provoquerait un 409 (contrainte UNIQUE), mais l'expérience utilisateur serait mauvaise. Le pattern Post/Redirect/Get évite ce problème : après le POST, on redirige vers un GET, et F5 ne fait que recharger la page.

---

## Question 3 — Contrainte UNIQUE vs SELECT COUNT(*)

Faire un `SELECT COUNT(*)` avant l'insertion crée une **race condition** : deux requêtes simultanées peuvent toutes deux lire 0 et insérer ensuite, violant l'unicité. La contrainte `UNIQUE` de la base de données est atomique et garantit l'unicité même en cas de concurrence. De plus, c'est plus simple et plus performant (un seul aller-retour base au lieu de deux).

---

## Question 4 — Sécurité de la page /mes-reclamations

**Comment l'API évitait ce problème ?**
L'API utilisait un jeton de session (Bearer token dans l'en-tête `Authorization`). Seul l'étudiant authentifié pouvait accéder à ses propres données, car le serveur vérifiait le jeton et en déduisait l'identité.

**Attributs du cookie de session :**
- `HttpOnly` : empêche JavaScript de lire le cookie (protection contre le vol de session par XSS).
- `Secure` : le cookie n'est transmis que sur HTTPS (protection contre l'interception réseau).
- `SameSite=Strict` (ou `Lax`) : le cookie n'est pas envoyé dans les requêtes cross-site.

**Exposition au CSRF :**
Avec un cookie de session, le navigateur l'envoie automatiquement sur toute requête vers le même domaine, y compris celles déclenchées depuis un site tiers. Un attaquant pourrait créer une page avec un formulaire pointant vers `/mes-reclamations` et le soumettre automatiquement. Sans jeton CSRF dans le formulaire, le serveur ne peut pas distinguer une requête légitime d'une requête forgée.

---

## Question 5 — Données, XSS et MVC

**Données venant d'une autre personne :**
- Le `motif` des réclamations existantes (saisi par d'autres étudiants).
- La `reponse` de l'enseignant.
- Le `commentaire` des notes (saisi par l'enseignant).

**Ce que ferait `${r.motif}` sans `<c:out>` :**
JSP injecterait la valeur brute dans le HTML. Si le motif contient `<script>alert('XSS')</script>`, ce code s'exécuterait dans le navigateur de l'étudiant qui consulte la page. `<c:out>` échappe les caractères spéciaux (`<`, `>`, `&`, `"`) en entités HTML, neutralisant l'attaque.

**Rôles MVC :**
- **Modèle** : `DepotDao` et `NoteDao` (accès aux données).
- **Vue** : `WEB-INF/mes-reclamations.jsp` (rendu HTML).
- **Contrôleur** : `MesReclamationsServlet` (reçoit la requête, appelle le modèle, choisit la vue).
