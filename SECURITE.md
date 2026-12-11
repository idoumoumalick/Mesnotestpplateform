# Registre des failles — Séance 1

## 1. Acteurs

**Acteurs légitimes :**
- Étudiant : consulte ses notes et les matières.
- Enseignant : gère les notes des étudiants.
- Administrateur : gère les utilisateurs et l'application.

**Acteurs potentiellement malveillants :**
- Un étudiant qui tente d'accéder aux notes d'un autre étudiant.
- Une personne extérieure qui cherche à accéder à l'application sans autorisation.
- Un utilisateur légitime qui tente d'abuser de ses permissions.

## 2. Biens à protéger

Classement du plus sensible au moins sensible :

1. Données personnelles et identifiants des utilisateurs.
2. Notes et résultats académiques des étudiants.
3. Jetons d'authentification et informations de connexion.
4. Intégrité des matières et des données de l'application.
5. Disponibilité du service et code source.

## 3. Points d'entrée

- Formulaires de connexion et d'authentification.
- Routes HTTP de l'API.
- Interfaces web de l'application.
- Paramètres transmis dans les requêtes HTTP.
- Dépendances externes installées avec npm.

## 4. Scénarios d'attaque

1. Un étudiant essaie de consulter les notes d'un autre étudiant en modifiant l'identifiant transmis dans une requête HTTP.
2. Un attaquant essaie de modifier les notes d'un étudiant en envoyant une requête non autorisée à l'API.
3. Une personne extérieure essaie d'accéder aux données de l'application en utilisant un jeton d'authentification volé.




# Séance 2 — Ce que l'API fournie refuse

## 5. Ce que l'API fournie refuse

Les tests d'attaque réalisés pendant la séance 2 ont donné les résultats suivants :

| Attaque testée | Code HTTP | Résultat |
|---|---:|---|
| Consultation des notes avec `?etudiant=4` en tant qu'étudiant | 200 | L'API retourne uniquement les notes de l'étudiant connecté. |
| Consultation de `/api/notes/10` | 404 | Note introuvable. |
| Ajout d'une note avec un compte étudiant | 403 | Opération réservée aux enseignants. |
| Consultation des notes sans jeton | 401 | Jeton absent. |
| Consultation des notes avec un jeton tronqué | 401 | Jeton invalide. |
| Modification du rôle dans le JWT sans recalculer la signature | 401 | Jeton rejeté par l'API. |

**Conclusion :** L'API vérifie la présence et la validité du jeton d'authentification et contrôle les permissions selon le rôle de l'utilisateur. Elle rejette également les jetons dont la signature n'est plus valide.



Remarque : le résultat 404 signifie seulement que la note 10 est introuvable ; nous ne pouvons pas conclure que le contrôle d'accès à cette note a été vérifié.

# Séances 3 et 4 — HTML5, CSS3, JavaScript et l'API

## Validation

La validation HTML côté client permet de vérifier les données avant
l'envoi du formulaire. Par exemple, les attributs min="0" et max="20"
limitent la note entre 0 et 20.

Cependant, cette validation peut être contournée en modifiant le HTML
avec les outils de développement ou en envoyant directement une
requête avec curl.

La validation côté serveur est donc indispensable. L'API doit refuser
toute note supérieure à 20, même si la requête ne passe pas par le
formulaire HTML.

### Expérience réalisée (séance 3)

1. Saisie de `25` dans le champ `valeur` avec `max="20"` : le navigateur bloque
   la soumission et affiche un message de validation natif.
2. Suppression de l'attribut `max` via l'inspecteur, puis nouvelle saisie de `25` :
   la validation côté client passe, le formulaire est envoyé.
3. Rejeu de la requête `curl` de la séance 2 avec `"valeur": 25` : **l'API répond
   400** avec un corps JSON détaillant le champ fautif.

### Conclusion

| Niveau | Rôle | Fait autorité ? |
|---|---|---|
| Navigateur (HTML5) | Confort, guidage de l'utilisateur | ❌ Non (contournable) |
| API (serveur) | Validation réelle des données | ✅ Oui |

La validation HTML5 est une **aide à la saisie**, jamais une sécurité. La
validation qui fait autorité est celle du **serveur**, qui doit revérifier chaque
champ (type, bornes, format, longueur) et répondre `400` avec le détail des
champs invalides.

> Règle : *ne jamais faire confiance aux données venant du client.*



## XSS (Cross-Site Scripting) — séance 4

### Type d'attaque

**XSS stocké (persistant)** : la charge malveillante est enregistrée côté serveur
(champ `commentaire` d'une note), puis servie à tous les utilisateurs qui
consultent la page, où elle s'exécute dans leur navigateur.

### Charge utilisée

Publiée par un compte **enseignant** pour l'étudiant 1 :

```html
<img src=x onerror="alert('Jeton volé : ' + sessionStorage.getItem('jeton'))">
```

### Déroulement

1. L'enseignant publie la note avec le commentaire ci-dessus via `saisie.html`.
2. L'API **accepte** le commentaire (donnée texte légitime) et le stocke.
3. Un utilisateur (étudiant) ouvre `mes-notes.html`.
4. `notes.js` construisait la carte avec `innerHTML`, ce qui fait **interpréter la
   chaîne comme du HTML** : la balise `<img>` est créée, son `src` est invalide,
   `onerror` se déclenche et exécute le script.
5. Le script lit `sessionStorage.getItem("jeton")` et l'affiche (démo) — un vrai
   attaquant l'enverrait à son propre serveur.

### Victime

**L'utilisateur qui lit la page** (l'étudiant consultant ses notes), pas
l'enseignant qui a écrit le commentaire. Toute personne affichant les notes est
touchée : c'est la caractéristique d'un XSS **stocké**.

### Donnée volée

Le **jeton de session** stocké dans `sessionStorage["jeton"]`, qui permet à
l'attaquant d'**usurper la session** de la victime (requêtes authentifiées en son
nom auprès de l'API).

> `sessionStorage` (comme `localStorage`) est accessible à **tout script exécuté
> dans la page**. Un cookie `HttpOnly` ne serait pas lisible par le script, ce
> qui limite la casse, mais **ne corrige pas** la faille : la vraie correction
> est l'échappement.

### Correction appliquée

Dans `site/js/notes.js` (et dans **tous** les `innerHTML` du dossier) :

- remplacement de `innerHTML` par **`document.createElement` + `textContent`** ;
- les données provenant de l'API sont désormais traitées comme du **texte**,
  jamais comme du HTML.

Avant (vulnérable) :

```js
carte.innerHTML = `<h2>${nomMatiere(n.matiereId)}</h2>
<p>${n.valeur}/20</p>
<p>${n.commentaire}</p>`;
```

Après (corrigé) :

```js
const h2 = document.createElement("h2");
h2.textContent = nomMatiere(n.matiereId);

const pValeur = document.createElement("p");
pValeur.textContent = `${n.valeur}/20`;

const pComm = document.createElement("p");
pComm.textContent = n.commentaire; // le HTML est affiché comme du texte

carte.append(h2, pValeur, pComm);
```

Recherche des autres occurrences : `Ctrl+Maj+F` dans VS Code sur `innerHTML`
→ **0 occurrence restante** avec une donnée de l'API.

### Pourquoi l'API n'a-t-elle pas à refuser le commentaire ?

Le commentaire est une **donnée texte légitime** : on ne peut pas interdire les
caractères `<` et `>` (validation trop stricte et fragile). La protection se fait
**à l'affichage**, pas en filtrant l'entrée.

### Défense en profondeur (recommandée)

1. **Échappement à la sortie** (correction principale) : `textContent` selon le
   contexte (HTML, attribut, JS, URL).
2. **Content-Security-Policy (CSP)** côté serveur : interdire les scripts inline
   et les sources non approuvées, ce qui limiterait l'impact en cas d'oubli.
3. **Assainissement** (sanitize) uniquement si l'on souhaite autoriser un
   sous-ensemble de balises HTML — non nécessaire ici.

> Règle d'or : **ne jamais injecter de donnée non fiable via `innerHTML`.**

### Commit de correction

- Message : `Séances 3 et 4 : site responsive branché sur l'API, XSS corrigée`
- Hash : `<!-- À COMPLÉTER : git log --oneline -1 -->`
- Étiquette : `v4-front`


## Stockage du jeton d'authentification — séance 4

Dans la Console, `sessionStorage.getItem("jeton")` renvoie le jeton : **n'importe
quel script de la page peut en faire autant**, y compris un script injecté par
XSS.

Conséquences :

- `sessionStorage` / `localStorage` sont **lisibles par tout JavaScript** de la
  page → vecteur direct en cas de XSS.
- Alternatives plus sûres : cookie **`HttpOnly` + `Secure` + `SameSite`**
  (inaccessible au JS), ou stockage en **mémoire** + refresh token en cookie
  `HttpOnly`.
- La vraie défense reste de **corriger le XSS** (échappement) ; le choix du
  stockage est une mesure de **réduction d'impact**, pas une correction.




```markdown
# Séances 5 et 6 — Temps réel, MVC, Java EE

## Temps réel — le jeton dans l'URL

### Risque

`EventSource` ne sait pas envoyer d'en-tête `Authorization`. Le jeton passe donc
en clair dans l'URL : `GET /api/flux?jeton=…`. Dans les logs de l'API fournie,
on retrouve la ligne `GET /api/flux?jeton=…`. Avec ce jeton copié, un simple :

```bash
curl -i http://localhost:3000/api/notes -H "Authorization: Bearer <jeton_copié>"
```

répond **200** avec les notes de l'étudiant. **Quiconque lit les journaux du
serveur peut se faire passer pour lui.**

### Endroits où une adresse est enregistrée

- logs du serveur (accès, erreurs, reverse-proxy) ;
- historique du navigateur ;
- en-tête `Referer` envoyé aux sites tiers ;
- caches intermédiaires (proxy, CDN).

### Deux solutions

1. **Cookie `HttpOnly; Secure; SameSite=Strict`** : le navigateur l'envoie
   automatiquement, le JS ne peut pas le lire (pas de vol par XSS), et il
   n'apparaît pas dans l'URL.
2. **Ticket à usage unique** valable quelques secondes : le client demande un
   ticket court via `Authorization`, puis ouvre le flux avec ce ticket dans
   l'URL. Même si le ticket fuit, il est déjà expiré.

> Règle : *un secret ne passe jamais dans une URL.*

---

## Injection SQL — notre API Java

### Route concernée

`GET /api/notes?etudiant=…` (`NotesServlet`, avant correction).

### Charges utilisées

- `?etudiant=3 OR 1=1`
- variante possible : `?etudiant=3 UNION SELECT id,etudiant_id,matiere_id,valeur,commentaire FROM note`

### Ce qu'elles ont révélé

`?etudiant=3 OR 1=1` renvoyait **toutes** les notes de **tous** les étudiants
(5 notes au lieu de 2 pour l'étudiant 3). Un étudiant pouvait donc lire les
notes des autres en modifiant l'URL.

La cause : `NotesServlet` construisait la requête par **concaténation**

```java
String sql = "SELECT … FROM note WHERE etudiant_id = " + etudiant;
```

La donnée `3 OR 1=1` est alors **interprétée comme du SQL** par le SGBD.

### Correction apportée

1. **`PreparedStatement` + `ps.setInt(1, id)`** au lieu de `Statement` +
   concaténation : la requête est précompilée, la valeur est passée séparément
   comme **paramètre** — le SGBD ne la parse jamais comme du SQL.
2. **Validation de l'entrée** : `Integer.parseInt(...)` → **400** si l'entrée
   n'est pas un entier.
3. **SQL rangé dans `NoteDao.parEtudiant(...)`** : `NotesServlet` ne contient
   plus de SQL (`grep -i "select" NotesServlet.java` → vide).

### Résultats après correction

| Requête | Avant | Après |
|---|---|---|
| `?etudiant=3` | 200, 2 notes | 200, 2 notes |
| `?etudiant=3 OR 1=1` | 200, **5 notes** | **400** `{"message":"etudiant doit être un entier"}` |
| `?etudiant=abc` | 500 | **400** (idem) |

### Commit de correction

- Message : `Séance 6 : Servlets, JDBC et JSP, injection SQL corrigée`
- Hash : `<!-- À COMPLÉTER : git log --oneline -1 -->`
- Étiquette : `v6-servlet`

---

## XSS côté serveur — JSP

### Type d'attaque

**XSS stocké (persistant)** : la charge est enregistrée côté serveur (champ
`commentaire` d'une note), puis servie à tous les utilisateurs qui consultent
la page, où elle s'exécute dans leur navigateur.

C'est la **même faille** que celle corrigée à la séance 4 côté front, mais
cette fois dans la **JSP** de notre API Java.

### Charge utilisée

Publiée via le formulaire `/releve` (POST) :

```html
<img src=x onerror="document.body.style.background='red'">
```

### Déroulement

1. Le commentaire est posté via `POST /releve` (formulaire `releve.jsp`).
2. `ReleveServlet.doPost` le valide (longueur ≤ 500) et `NoteDao.ajouter` le
   stocke tel quel en base.
3. Un utilisateur ouvre `/releve?etudiant=3`.
4. La JSP affiche `${n.commentaire}` **sans échappement** : le navigateur
   interprète la chaîne comme du **HTML**, la balise `<img>` est créée, son
   `src` est invalide, `onerror` se déclenche → le fond devient rouge.

### Victime

**Tout utilisateur qui consulte le relevé** — pas seulement celui qui a écrit
le commentaire. C'est la caractéristique d'un XSS **stocké**.

### Donnée volée

Le cookie de session `JSESSIONID` (l'attaquant peut agir à la place de la
victime) ou, dans un contexte réel, n'importe quel jeton accessible au JS.

### Correction appliquée

Dans `releve.jsp`, remplacer :

```jsp
<td>${n.commentaire}</td>
```

par :

```jsp
<td><c:out value="${n.commentaire}"/></td>
```

`<c:out>` **échappe** `<`, `>`, `&`, `"`, `'`. Le commentaire s'affiche comme
du **texte**, sans exécution. Rechargement de `/releve?etudiant=3` : plus de
fond rouge, le commentaire apparaît littéralement.

### Pourquoi l'API n'a-t-elle pas à refuser le commentaire ?

Le commentaire est une **donnée texte légitime** : on ne peut pas interdire
`<` et `>` (validation trop stricte et fragile). La protection se fait **à
l'affichage**, pas en filtrant l'entrée.

### Défense en profondeur (recommandée)

1. **Échappement à la sortie** (correction principale) : `<c:out>` ou
   `${fn:escapeXml(...)}` selon le contexte (HTML, attribut, JS, URL).
2. **Content-Security-Policy (CSP)** côté serveur : interdire les scripts
   inline et les sources non approuvées.
3. **Assainissement** (sanitize) uniquement si l'on souhaite autoriser un
   sous-ensemble de balises HTML — non nécessaire ici.

> Règle d'or : **ne jamais injecter de donnée non fiable directement dans une
> JSP via `${...}` sans échappement.**

### Commit de correction

- Message : `Séance 6 : Servlets, JDBC et JSP, injection SQL corrigée`
- Hash : `<!-- À COMPLÉTER : git log --oneline -1 -->`
- Étiquette : `v6-servlet`

---

## Notre API — reste à faire

### Que fait notre API lorsqu'elle reçoit un appel sans jeton ?

Rien : elle **répond normalement** (200). Les routes `/api/matieres`,
`/api/notes`, `/releve` ne vérifient **aucun** jeton. N'importe qui peut lire
les notes de n'importe quel étudiant.

```bash
curl -i http://localhost:8080/api/notes?etudiant=3
# → 200, 2 notes, SANS aucun en-tête Authorization
```

### Comparaison avec l'attaque 1 de l'étape 3 (séance 2)

L'API fournie répond **401** sans jeton :

| Appel | API fournie (séance 2) | Notre API (séance 6) |
|---|---|---|
| `GET /api/notes` sans jeton | **401** | **200** ❌ |
| `GET /api/notes?etudiant=4` avec jeton étudiant 3 | 200, **notes de 3 uniquement** | 200, **notes de 4** ❌ |

### Ce qu'il faudrait faire

Un filtre `@WebFilter("/api/*")` qui :

1. lit l'en-tête `Authorization: Bearer <jeton>` ;
2. vérifie la signature du JWT (HMAC-SHA256, même clé que l'API fournie) ;
3. vérifie que `role` autorise la route (`/api/notes` en GET : étudiant OK,
   mais **seulement ses propres notes** ; POST : enseignant seulement) ;
4. renvoie **401** si absent/malformé/invalide, **403** si rôle insuffisant.

C'est le travail restant pour aligner notre API sur le contrat de l'API
fournie.

---

## Synthèse sécurité (séance 5-6)

| Faille | Où | Charge | Correction |
|---|---|---|---|
| **Jeton dans l'URL** | `EventSource` (`/api/flux?jeton=…`) | copie du jeton dans les logs serveur | cookie `HttpOnly` + `SameSite`, ou ticket à usage unique |
| **Injection SQL** | `GET /api/notes?etudiant=…` | `3 OR 1=1` → 5 notes au lieu de 2 | `PreparedStatement` + validation `Integer.parseInt` |
| **XSS stockée** | `/releve` (JSP) | `<img src=x onerror="document.body.style.background='red'">` | `<c:out value="${n.commentaire}"/>` |

**Défense en profondeur** : CSP côté serveur, cookie `HttpOnly`, filtre
`@WebFilter("/api/*")` pour l'authentification/autorisation.





## API Spring (TP 7)

### Ce que le framework protège désormais à notre place

| Menace | Protection apportée par Spring Boot / JPA |
|---|---|
| **Injection SQL** | Les paramètres sont **typés** (`Long etudiantId`) → Spring refuse `"3 OR 1=1"` avant d'atteindre la base (`MethodArgumentTypeMismatchException` → 400). Les requêtes JPA utilisent des **paramètres liés** (`:id`, `?`), jamais de concaténation → équivalent de `PreparedStatement`. |
| **Données invalides** | Bean Validation (`@NotNull`, `@DecimalMin`, `@DecimalMax`, `@Digits`, `@Size`) + `@Valid` sur `@RequestBody` → une note de 25 ou un JSON incomplet est rejeté en **400** avant d'atteindre le service. |
| **Fuite de stack trace** | `@RestControllerAdvice` (`GestionErreurs`) intercepte toutes les exceptions et renvoie le JSON du contrat `{erreur, message, champs}` **sans trace Java**. |
| **Accès aux ressources inexistantes** | `NoSuchElementException` → **404** propre (pas de 500). |
| **JSON mal formé** | `HttpMessageNotReadableException` → **400** propre. |
| **Paramètre manquant** | `MissingServletRequestParameterException` → **400** propre. |
| **Matière inconnue** | Exception métier `DonneeInvalide` → **400** propre. |
| **Transactions** | `@Transactional` sur `corriger()` → commit/rollback automatiques, pas de `setAutoCommit` manuel. |

### Ce qui manque toujours

| Faille | Détail |
|---|---|
| **Aucune authentification** | Toutes les routes sont **publiques**. `POST /api/notes` accepte n'importe quelle requête, sans jeton. |
| **Aucune autorisation** | Pas de distinction étudiant / enseignant / admin. N'importe qui peut publier, corriger ou supprimer une note. |
| **Pas de HTTPS** | L'API tourne en HTTP clair sur 8081. |
| **Pas de limitation de débit** | Un attaquant peut spammer `POST /api/notes`. |
| **Pas de journalisation d'audit** | Aucune trace des créations/modifications/suppressions. |
| **Pas de CORS configuré** | Si un front web appelle l'API depuis un autre domaine, il sera bloqué (ou pire, on ouvrira `*`). |
| **Données H2 en mémoire** | Pas de persistance réelle, pas de chiffrement au repos. |

### Preuve : `POST /api/notes` sans jeton

```bash
curl -i -X POST http://localhost:8081/api/notes \
  -H "Content-Type: application/json" \
  -d '{"etudiantId":4,"matiereId":2,"valeur":14.5,"commentaire":"Sans jeton"}'
```

**Résultat observé :**
```
HTTP/1.1 201
Location: /api/notes/6
Content-Type: application/json

{"id":6,"etudiantId":4,"matiereId":2,"valeur":14.5,"commentaire":"Sans jeton"}
```

→ **201 Created sans aucun jeton** : l'API Spring **n'est pas protégée** par authentification. C'est le principal manque par rapport à un vrai système sécurisé.



