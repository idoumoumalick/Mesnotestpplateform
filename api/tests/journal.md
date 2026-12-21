
---

# Journal de TP — Séance 2 : HTTP, cookies, jetons et REST

**Objectif** : Interroger l'API manuellement, tester sa robustesse et documenter chaque commande, le code de réponse reçu et les conclusions tirées.

---

## Étape 0 — Des serveurs faits pour les tests

### Commandes exécutées
```bash
# 1ère requête
curl -s https://httpbin.org/anything -H "X-Binome: 7" -d '{"valeur": 15}'

# 2ème requête
curl -i https://httpbin.org/status/418

# 3ème requête
curl https://expired.badssl.com ; echo "code de sortie : $?"
```

### Analyse des résultats
**Q1. Dans la réponse de `/anything`, retrouvez votre en-tête `X-Binome`, la méthode et le corps. Quelle méthode `curl` a-t-il choisie tout seul, et pourquoi ?**
* **En-tête** : `"X-Binome": "7"`
* **Méthode** : `"POST"`
* **Corps** : Les données apparaissent dans le champ `"form"` (et non `"json"`), car `curl` les a interprétées comme des données de formulaire.
* **Explication** : `curl` choisit automatiquement la méthode `POST` dès que l'option `-d` (data) est utilisée, car il y a un corps de requête à envoyer.

**Q2. Quel est le `Content-Type` et dans quel champ apparaît le corps ? Qu'aurait-il fallu ajouter pour envoyer du vrai JSON ?**
* **Content-Type reçu** : `application/x-www-form-urlencoded`
* **Champ d'apparition** : Le corps apparaît dans le champ `form`, tandis que le champ `json` vaut `null`.
* **Correction** : Il aurait fallu ajouter l'en-tête explicite `-H "Content-Type: application/json"` pour que le serveur interprète la charge utile comme du JSON.

**Q3. Quel texte accompagne le code 418 ?**
* Le serveur renvoie le texte : `I'm a teapot!` (référence à la blague du protocole HTTP RFC 2324).

**Q4. Pourquoi `curl` refuse-t-il `expired.badssl.com` ? Que vaut le code de sortie ?**
* **Raison** : `curl` refuse la connexion car le certificat SSL du serveur est expiré (`The received certificate has expired`), ce qui constitue un risque de sécurité.
* **Code de sortie** : `35` (erreur SSL/TLS).

---

## Étape 1 — Se connecter

### 1. Analyse d'une connexion réussie
**Commande** : `curl -i -X POST $B/api/auth/connexion -H "Content-Type: application/json" -d '{"email":"etudiant1@fst.mr","motDePasse":"Etu2026!"}'`

* **Ligne de statut** : `HTTP/1.1 200 OK`
* **En-têtes principaux** : `Content-Type: application/json; charset=utf-8`, `X-Powered-By: Express`.
* **Corps de la réponse** :
  * `jeton` : Un JWT structuré en `Header.Payload.Signature` :
    * *Header* : `eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9`
    * *Payload* : `eyJzdWIiOjMsInJvbGUiOiJldHVkaWFudCIsImV4cCI6MTc5NTgyNzgyOH0` (contient `sub: 3`, `role: "etudiant"`)
    * *Signature* : `-0wnPeOpdacUXFbMHDCofQUhP5IA6ErNZmoM4Ljpd8s`
  * `utilisateur` : `{ "id": 3, "nom": "Aminetou (étudiant 1)", "email": "etudiant1@fst.mr", "role": "etudiant" }`

### 2. Robustesse des messages d'erreur
**Tests** : Connexion avec un mauvais mot de passe, puis avec un e-mail inexistant.
* **Résultat** : Dans les deux cas, le serveur renvoie exactement la même réponse : `{"erreur":"non_authentifie","message":"E-mail ou mot de passe incorrect."}`
* **Conclusion (Sécurité)** : C'est une bonne pratique de sécurité essentielle. Cela empêche l'**énumération des utilisateurs** (un attaquant ne peut pas deviner quels e-mails sont inscrits dans la base de données en observant les différences de messages d'erreur).

---

## Étape 2 — Parcourir l'API en tant qu'étudiant

**Commande type** : `curl -i $B/api/moi -H "Authorization: Bearer $E"` (appliquée à `/api/moi`, `/api/matieres`, `/api/notes`, `/api/notes/<id>`, `/api/etudiants/3/moyenne`).

* **Résultat global** : Toutes les requêtes ont retourné le code de statut `200 OK`.
* **Conclusion** : Les réponses contiennent uniquement les informations correspondant au compte authentifié (ID = 3). L'API respecte son contrat : elle filtre correctement les données et ne renvoie que les ressources appartenant à l'étudiant connecté.

---

## Étape 3 — Essayer de tricher (Tests d'intrusion)

| # | Action tentée | Résultat HTTP | Conclusion |
|---|---------------|---------------|------------|
| **1** | Lire les notes d'un autre via filtre : `GET /api/notes?etudiant=4` | `200 OK` | L'API a ignoré le paramètre de filtre malveillant et a renvoyé uniquement les notes de l'utilisateur authentifié (ID 3). La défense est efficace. |
| **2** | Lire la note d'un autre en changeant l'ID : `GET /api/notes/10` | `404 Not Found` | La ressource n'existe pas ou n'est pas accessible. L'API ne fuite pas d'information sur l'existence de notes appartenant à d'autres utilisateurs. |
| **3** | Tenter d'ajouter une note (valeur 20) en tant qu'étudiant | `403 Forbidden` | Message : « Réservé aux enseignants ». L'authentification est valide, mais l'**autorisation** échoue correctement selon le rôle. |
| **4** | Appeler une route protégée sans jeton, puis avec un jeton tronqué | `401 Unauthorized` | L'API rejette systématiquement les requêtes sans token valide ou malformé. |
| **5** | Falsifier le jeton (changer `role: "etudiant"` en `role: "enseignant"` dans le Payload tout en gardant la signature d'origine) | `401 Unauthorized` | **Pourquoi ?** : La signature est calculée cryptographiquement sur le Header et le Payload d'origine. Modifier le Payload invalide mathématiquement la signature. Le rôle de la 3ème partie (Signature) est justement de garantir l'**intégrité** et l'**authenticité** du jeton. |

---

## Étape 4 — Les écritures en enseignant

*(Connexion effectuée avec le compte enseignant, jeton stocké dans `$T`)*

1. **Publication d'une note (POST)**
   * **Résultat** : `201 Created`.
   * **Analyse** : La note est créée avec succès. L'en-tête `Location: /api/notes/82` indique l'URI de la nouvelle ressource.

2. **Modification (PATCH) et Suppression (DELETE)**
   * **PATCH** : Retourne `200 OK` (modification réussie).
   * **1er DELETE** : Retourne `204 No Content` (suppression réussie, pas de corps de réponse nécessaire).
   * **2nd DELETE (identique)** : Retourne `404 Not Found`. La ressource n'existe plus, ce qui est le comportement attendu.

3. **Tests de validation des données**
   * Note de `25` : `400 Bad Request`. Le champ `champs` indique que la valeur doit être comprise entre 0 et 20.
   * Note de `"quinze"` (string) : `400 Bad Request`. Le champ `champs` indique qu'un nombre est attendu.
   * JSON mal formé (accolade manquante) : `400 Bad Request`. Message d'erreur global "JSON mal formé", le champ `champs` est absent car le parseur a échoué avant la validation métier.

4. **Idempotence (Deux POST identiques)**
   * **Résultat** : Deux requêtes `POST` identiques retournent toutes les deux `201 Created`, générant deux notes distinctes (ID 83 et 84).
   * **Lien avec le TD** : Cela confirme que la méthode `POST` n'est **pas idempotente**. Chaque appel crée une nouvelle ressource, contrairement à `PUT` ou `DELETE`.

5. **Tentative de modification du propriétaire d'une note**
   * **Action** : `PATCH /api/notes/1` avec `{"valeur": 12, "etudiantId": 9}`.
   * **Résultat** : `200 OK`. La valeur est mise à jour (12), mais l'`etudiantId` reste à `3`.
   * **Conclusion** : L'API ignore volontairement le champ `etudiantId` fourni dans le corps de la requête lors d'un `PATCH`. C'est une excellente mesure de sécurité pour empêcher un enseignant de déplacer arbitrairement une note d'un étudiant à un autre via une modification de masse (Mass Assignment).

---



# Journal de TP — Séance 5 et 6 : temps réel, MVC et Java EE

**Objectif** : Ranger le front en MVC, recevoir les notes en direct (SSE), puis écrire une première API Java (Servlets, JDBC, JSP) et y trouver/corriger une injection SQL et une XSS.

---

## Étape 0 — Préparer le projet Java

### Commandes exécutées
```bash
mkdir -p api/java/src/main/java/mr/fst/mesnotes
mkdir -p api/java/src/main/webapp/WEB-INF
echo "target/" > api/java/.gitignore
# création de api/java/pom.xml (war, Java 17, Jetty 12, H2, Gson, JSTL)
cd api/java && mvn -q dependency:go-offline
```

### Analyse des résultats
**Q1. Pourquoi l'emballage est-il `war` ?**
* Le `war` (Web ARchive) est le format standard d'une application web Jakarta EE. Il contient `WEB-INF/`, les classes compilées, les JSP, les bibliothèques, et la structure attendue par le conteneur (Jetty, Tomcat). Un `jar` ne serait pas déployable comme application web.

**Q2. `jakarta.servlet-api` est en `provided`, pas les deux JSTL : qui fournit chacune de ces bibliothèques quand l'application tourne ?**
* **`jakarta.servlet-api`** : fournie par le **conteneur** (Jetty/Tomcat). Le scope `provided` évite de l'emballer dans le WAR (sinon conflit de classes avec celle du conteneur).
* **Les deux JSTL** (`jakarta.servlet.jsp.jstl-api` et `org.glassfish.web:jakarta.servlet.jsp.jstl`) : **emballées dans le WAR** (`WEB-INF/lib`), car le conteneur ne les fournit pas par défaut.

---

## Étape 1 — Ranger `mes-notes.html` en MVC

### Commandes exécutées
```bash
# Création des 3 fichiers : modele-notes.js, vue-notes.js, controleur-notes.js
git rm site/js/notes.js
grep -n "document" site/js/modele-notes.js   # vide
grep -n "appeler"  site/js/vue-notes.js      # vide
```

### Analyse des résultats
**Q. Où avez-vous placé la règle « une note sous 10 est insuffisante » ? Et le texte « (insuffisant) » ? Pourquoi pas au même endroit ?**
* **La règle** `note.valeur < 10` est dans **`modele-notes.js`** (`Modele.estInsuffisante`) : c'est une **règle métier**, indépendante de l'affichage.
* **Le texte** `" (insuffisant)"` est dans **`vue-notes.js`** (`Vue.afficherNotes`) : c'est de la **présentation** (on pourrait le traduire, le styler, l'enlever sur mobile).
* On les sépare pour pouvoir changer l'un **sans casser** l'autre : modifier le seuil ne touche pas la vue, modifier le libellé ne touche pas le modèle. C'est le principe du MVC : chaque fichier a un seul rôle.

---

## Étape 2 — Recevoir les notes en direct (SSE)

### Commandes exécutées
```javascript
// controleur-notes.js
function ecouterLeFlux() {
  const flux = new EventSource(`${API}/api/flux?jeton=${encodeURIComponent(jeton())}`);
  flux.addEventListener("note.publiee", (e) => {
    const note = JSON.parse(e.data);
    Modele.ajouter(note);
    rafraichir();
    Vue.annoncer(`Nouvelle note en ${Modele.nomMatiere(note.matiereId)} : ${note.valeur}/20`);
  });
  flux.onerror = () => Vue.erreur("Connexion au direct perdue, nouvelle tentative...");
  flux.onopen  = () => Vue.erreur("");
}
```

### Analyse des résultats
**Q1. Publiez une note pour un autre étudiant. La recevez-vous ? Qui fait le tri : votre front ou l'API ? Pourquoi est-ce important ?**
* **Non**, on ne la reçoit pas. C'est l'**API** qui filtre (le jeton identifie l'utilisateur). Si le front recevait toutes les notes et filtrait côté client, un étudiant pourrait voir les notes des autres en modifiant le JS. La confidentialité doit être **côté serveur**.

**Q2. Content-Type de `eventsource` ? Pourquoi la requête ne se termine-t-elle jamais ? Combien de requêtes aurait envoyé un polling toutes les 5 s pendant 1 h ?**
* **Content-Type** : `text/event-stream`.
* **Jamais de fin** : c'est un **flux persistant** (connexion maintenue ouverte). Le serveur pousse les événements au fil de l'eau, sans fin de réponse.
* **Polling 5 s / 1 h** : `3600 / 5 = 720` requêtes. En SSE : **1 seule**.

**Q3. Arrêtez l'API, attendez le message d'erreur, puis relancez-la. Que fait le navigateur tout seul ?**
* `EventSource` **retente automatiquement** la connexion (comportement natif). `onopen` efface le message d'erreur une fois reconnecté.

---

## Étape 3 — Le jeton dans l'URL

### Commandes exécutées
```bash
# Copier le jeton depuis les logs de l'API : GET /api/flux?jeton=…
curl -i http://localhost:3000/api/notes -H "Authorization: Bearer <jeton_copié>"
```

### Analyse des résultats
* `curl` répond **200** avec les notes de l'étudiant : quiconque lit les journaux du serveur peut se faire passer pour lui.
* **Risque** : le jeton apparaît dans les logs serveur, l'historique, les proxies, le `Referer`.
* **Deux solutions** :
  1. **Cookie `HttpOnly; Secure; SameSite=Strict`** : le navigateur l'envoie automatiquement, le JS ne peut pas le lire (pas de vol par XSS), il n'apparaît pas dans l'URL.
  2. **Ticket à usage unique** valable quelques secondes : même s'il fuit, il est déjà expiré.
* Détails dans `SECURITE.md`, rubrique « Temps réel ».

---

## Étape 4 — La base de données (`Base.java`)

### Commandes exécutées
```java
@WebListener
public class Base implements ServletContextListener {
    public static Connection connexion() throws SQLException {
        return DriverManager.getConnection(
            "jdbc:h2:mem:mesnotes;DB_CLOSE_DELAY=-1", "sa", "");
    }
    @Override
    public void contextInitialized(ServletContextEvent sce) {
        // CREATE TABLE matiere, note ; INSERT INTO …
        System.out.println("[Base] prête");
    }
}
```

```bash
cd api/java && mvn jetty:run
# → [Base] prête / Started ServerConnector … 8080
```

### Analyse des résultats
**Q1. Qui appelle `contextInitialized`, alors que personne n'écrit `new Base()` ?**
* Le **conteneur** (Jetty), via le mécanisme d'écouteurs de cycle de vie. C'est l'annotation **`@WebListener`** qui l'enregistre : Jetty instancie la classe et appelle `contextInitialized` au démarrage du contexte web.

**Q2. Que deviendrait la base sans `DB_CLOSE_DELAY=-1`, une fois la dernière connexion fermée ?**
* Elle serait **détruite**. `DB_CLOSE_DELAY=-1` maintient la base en mémoire tant que la **JVM** tourne, même si toutes les connexions JDBC sont fermées.

---

## Étape 5 — `MatieresServlet` : GET /api/matieres

### Commandes exécutées
```bash
curl -i http://localhost:8080/api/matieres
# HTTP/1.1 200 OK, Content-Type: application/json;charset=UTF-8
# [{"id":1,"intitule":"Développement web et mobile","coefficient":3}, …]
```

### Analyse des résultats
**Q1. Comparez avec `GET /api/matieres` de l'API fournie. Qu'est-ce qui manque encore à votre route pour respecter le contrat ?**
* L'**authentification** (Bearer token, 401 sans jeton) et les **CORS** pour le front. La route est ouverte à tous.

**Q2. À quel moment s'affiche la ligne de `init()` : au démarrage de Jetty, ou à la première requête ?**
* **Au démarrage** de Jetty (déploiement de la Servlet). `init()` est appelée une seule fois, avant la première requête.

**Q3. 100 requêtes simultanées : combien d'objets `MatieresServlet` existent ? Combien de threads ont modifié `compteur` en même temps ? `compteur++` est-il fiable ? Et si on y rangeait l'utilisateur connecté ?**
* **1 seul** objet `MatieresServlet` (les Servlets sont des **singletons**).
* **Plusieurs threads** (un par requête, pool de Jetty) modifient `compteur` en même temps.
* `compteur++` n'est **pas atomique** (lire + incrémenter + écrire) : deux threads peuvent lire la même valeur avant que l'autre écrive → **race condition**, le résultat n'est **pas fiable**. Observé `100` sur ce run local, mais non garanti.
* Si on y rangeait l'utilisateur connecté, **tous les utilisateurs verraient le dernier connecté**. Il faut utiliser la **session HTTP** ou passer l'info en paramètre.

**Q4. Arrêtez Jetty avec Ctrl+C : quelle méthode du cycle de vie s'affiche ?**
* **`destroy()`**.

---

## Étape 6 — L'injection SQL, puis la couche DAO

### Commandes exécutées
```bash
# AVANT correction (Statement + concaténation)
curl -i "http://localhost:8080/api/notes?etudiant=3"
# → 200, 2 notes

curl -i "http://localhost:8080/api/notes?etudiant=3%20OR%201=1"
# → 200, 5 notes (FUITE : toutes les notes de tous les étudiants)

# APRÈS correction (PreparedStatement + validation Integer.parseInt)
curl -i "http://localhost:8080/api/notes?etudiant=3"
# → 200, 2 notes

curl -i "http://localhost:8080/api/notes?etudiant=3%20OR%201=1"
# → 400 {"message":"etudiant doit être un entier"}

curl -i "http://localhost:8080/api/notes?etudiant=abc"
# → 400 {"message":"etudiant doit être un entier"}
```

```bash
grep -i "select\|insert\|update\|delete" api/java/src/main/java/mr/fst/mesnotes/NotesServlet.java
# → vide (plus de SQL dans la Servlet)
grep -i "select" api/java/src/main/java/mr/fst/mesnotes/NoteDao.java
# → SELECT … (SQL rangé dans la DAO)
```

### Analyse des résultats
* **Avant** : `WHERE etudiant_id = " + etudiant` → `?etudiant=3 OR 1=1` renvoyait **toutes** les notes de **tous** les étudiants (5 au lieu de 2). **Fuite de données.**
* **Après** : `PreparedStatement` + `ps.setInt(1, id)` + validation `Integer.parseInt`. `?etudiant=3 OR 1=1` → **400**. La donnée est traitée comme une **valeur**, jamais comme du SQL.
* **Pourquoi `PreparedStatement` bloque l'injection** : la requête est **précompilée** (plan figé), la valeur est passée **séparément** comme un paramètre. Le SGBD ne la parse jamais comme du SQL. `Integer.parseInt("3 OR 1=1")` échoue → 400.
* **DAO** : tout le SQL des notes est dans `NoteDao.parEtudiant`. `NotesServlet` ne contient plus de SQL (vérifié par `grep select` → vide).

---

## Étape 7 — JSP / MVC / XSS

### Commandes exécutées
```bash
curl -i "http://localhost:8080/releve?etudiant=3"
# → 200, HTML avec tableau : 2 notes (15.50 et 9.00), formulaire POST

curl -i "http://localhost:8080/WEB-INF/releve.jsp"
# → 404 Not Found
```

```jsp
<!-- AVANT correction : ${n.commentaire} n'échappe pas le HTML -->
<td>${n.commentaire}</td>

<!-- APRÈS correction : <c:out> échappe <, >, &, ", ' -->
<td><c:out value="${n.commentaire}"/></td>
```

### Analyse des résultats
**Q1. Après un ajout réussi, F5 : le navigateur propose-t-il de renvoyer le formulaire ? Que se passerait-il sans `sendRedirect` ? Ce schéma s'appelle…**
* **Avec `sendRedirect`** : après le POST, le navigateur est **redirigé** vers un GET `releve?etudiant=3`. F5 recharge le **GET** — pas de re-soumission, pas de doublon.
* **Sans `sendRedirect`** (forward direct vers la JSP après le POST) : l'URL reste `POST /releve`, F5 **re-poste** le formulaire → **doublon** en base. Le navigateur affiche « Confirmer le renvoi du formulaire ».
* **Nom du schéma** : **Post/Redirect/Get** (PRG).

**Q2. Ouvrez `http://localhost:8080/WEB-INF/releve.jsp`. Quel code ? Pourquoi place-t-on les vues dans `WEB-INF` ?**
* **404**. Les fichiers sous `WEB-INF/` ne sont **pas servis** directement par le conteneur : seules les Servlets y accèdent via `getRequestDispatcher(...).forward(...)`. C'est **volontaire** : la vue ne doit pas être appelée sans passer par le contrôleur (pas de données, pas de validation).

**Q3. Ajoutez par le formulaire une note dont le commentaire est `<img src=x onerror="alert('XSS')">`. Que se passe-t-il ? `${...}` échappe-t-il le HTML ?**
* **Non**, `${n.commentaire}` n'échappe **pas** le HTML : le navigateur **exécute** le `onerror` (fond rouge dans mon test). C'est une **XSS stockée**.
* **Correction** : `<c:out value="${n.commentaire}"/>` échappe `<`, `>`, `&`, `"`, `'`. Le commentaire s'affiche comme du texte, sans exécution. Voir `SECURITE.md`, rubrique « XSS côté serveur ».

**Q4. Avec JSF, quelle partie de ce travail ne serait plus à écrire à la main ?**
* Le **binding** formulaire↔objet (plus de `getParameter` + `parseDouble`), la **validation** (annotations `@Min`, `@Max`, `@Size`), l'**échappement HTML par défaut** (plus de `<c:out>`), et la **navigation/rendu** (Facelets `.xhtml` au lieu de JSP). Il ne resterait que le **modèle** (entités, DAO, services).

---

## Étape 8 — Le fichier WAR

### Commandes exécutées
**Q1. Pourquoi `jakarta.servlet-api` n'est-elle pas présente dans le WAR ?**
* Elle est en scope `provided` : fournie par le **conteneur** (Jetty/Tomcat) à l'exécution. L'emballer créerait un **conflit de classes** avec celle du conteneur (deux versions de `HttpServlet`).

**Q2. Sur un serveur Tomcat, où déposeriez-vous ce fichier pour le déployer ?**
* Dans `$CATALINA_HOME/webapps/`. Tomcat détecte le WAR au démarrage (ou à chaud si `autoDeploy=true`), le décompresse et le déploie sur `/mes-notes-api-1.0`. Alternative : admin console ou API `manager`.

---

## Étape 9 — Scénario de test et livrable

### Commandes exécutées
```bash
bash api/tests/scenario.sh
# → tous les tests OK (200, 400, 404, 302 attendus)
```

### Analyse des résultats
* Tous les tests du scénario passent : `GET /api/matieres` → 200, `GET /api/notes?etudiant=3` → 200, `?etudiant=abc` → 400, `?etudiant=3 OR 1=1` → 400, `?etudiant=3 UNION …` → 400, `GET /releve?etudiant=3` → 200, `GET /WEB-INF/releve.jsp` → 404, `POST /releve valeur=25` → 400, `POST /releve valeur=12` → 302.

### Livraison
```bash
git add .
git commit -m "Séance 6 : Servlets, JDBC et JSP, injection SQL corrigée"
git tag -a v6-servlet -m "Séance 6"
git push
git push --tags
```

* Tags `v5-site` et `v6-servlet` visibles sur le dépôt distant.
* `scenario.sh` : zéro erreur.



## Synthèse sécurité (séance 5-6)

| Faille | Où | Charge | Correction |
|---|---|---|---|
| **Jeton dans l'URL** | `EventSource` (`/api/flux?jeton=…`) | copie du jeton dans les logs serveur | cookie `HttpOnly` + `SameSite`, ou ticket à usage unique |
| **Injection SQL** | `GET /api/notes?etudiant=…` | `3 OR 1=1` → 5 notes au lieu de 2 | `PreparedStatement` + validation `Integer.parseInt` |
| **XSS stockée** | `/releve` (JSP) | `<img src=x onerror="document.body.style.background='red'">` | `<c:out value="${n.commentaire}"/>` |

**Reste à faire** : filtre `@WebFilter("/api/*")` qui renvoie **401** sans jeton `Authorization: Bearer …`. Aujourd'hui, notre API répond **200** à tout le monde, contrairement à l'API fournie (attaque 1 de l'étape 3, séance 2).




# TP 7 — Spring Boot et JPA

## 1. Réponses aux questions théoriques du TP

### Étape 0
1. **Où est le serveur ?** Tomcat est **embarqué** dans l'application via `spring-boot-starter-tomcat` (tiré par `spring-boot-starter-webmvc`). Il est démarré automatiquement par le `main()` de `MesNotesSpringApplication`. Contrairement au TP 6, plus besoin de lancer Jetty séparément.
2. **Que regroupe `@SpringBootApplication` ?**
   - `@SpringBootConfiguration` : classe de configuration Spring
   - `@EnableAutoConfiguration` : active l'auto-configuration (Tomcat, JPA, Jackson…)
   - `@ComponentScan` : scanne `mr.fst.mesnotes` et sous-paquets pour trouver `@Component`, `@Service`, `@RestController`…
3. **Chaque ligne de `application.properties` :**
   - `spring.application.name=mes-notes-spring` → nom de l'application (logs, monitoring)
   - `server.port=8081` → port HTTP (vs 8080 du TP 6)
   - `spring.datasource.url=jdbc:h2:mem:mesnotes` → URL JDBC de H2 en mémoire → **remplace la connexion de `Base`**
   - `spring.jpa.hibernate.ddl-auto=create-drop` → Hibernate crée les tables au démarrage et les supprime à l'arrêt → **remplace le `create table` manuel de `Base`**
   - `spring.jpa.show-sql=true` → affiche le SQL généré dans les logs
   - `spring.jpa.defer-datasource-initialization=true` → exécute `data.sql` **après** la création des tables

### Étape 1
1. **Pourquoi un constructeur `protected` sans argument ?** JPA/Hibernate instancie les entités par **réflexion** (`getDeclaredConstructor().newInstance()`), sans connaître les constructeurs métier. Le constructeur no-arg (au moins `protected`) est requis par la spec JPA. Sans lui → `JpaSystemException: No default constructor for entity` (rencontré en direct pendant le TP).
2. **D'où viennent `etudiant_id` et `matiere_id` ?** Stratégie de nommage Hibernate : `etudiantId` (camelCase) → `etudiant_id` (snake_case). `@ManyToOne matiere` → colonne `matiere_id` = nom de l'attribut + `_id` de la PK cible.
3. **Que produit `@ManyToOne` dans la base ?** Une **colonne de clé étrangère** `matiere_id` dans `note`, avec contrainte FK vers `matiere(id)`, et `NOT NULL` car `optional=false`.
4. **Que deviennent les données au redémarrage ?** Avec `ddl-auto=create-drop` : drop + create à chaque démarrage → **données perdues**, réinsérées par `data.sql`.

### Étape 2
1. **Qui implémente les interfaces de repository, et quand ?** Spring Data JPA génère un **proxy dynamique** au démarrage (via `JdkDynamicAopProxy` + `SimpleJpaRepository`). Personne n'écrit la classe.
2. **Que se passe-t-il avec `findByEtudiantIdd` (faute) ?** `PropertyReferenceException: No property 'etudiantIdd' found for type 'Note'` → **échec du démarrage**.
3. **Différence JPQL vs SQL ?** JPQL parle en **entités et attributs** (`n.matiere.coefficient`), pas en tables/colonnes. Hibernate traduit en SQL avec les jointures nécessaires.
4. **Le paramètre `:id` est-il exposé à l'injection SQL ?** **Non** : JPQL + `@Param` → requête préparée (binding de paramètre), équivalent de `PreparedStatement` du TP 6.

### Étape 3
1. **D'où vient l'objet passé au constructeur ?** Du **conteneur Spring** (IoC). C'est l'**injection de dépendances** par constructeur.
2. **Contrôleur déplacé dans `mr.fst.autre` → que répond la route ?** **404**, car `@ComponentScan` ne scanne que `mr.fst.mesnotes` et sous-paquets. Le contrôleur n'est pas détecté.
3. **`MatieresServlet` : qu'est-ce qu'on n'a plus eu besoin d'écrire ?** Plus besoin d'écrire : `doGet`, `response.setContentType`, la sérialisation JSON manuelle, la connexion JDBC, le `SELECT`, le mapping `ResultSet → objet`. Tout est pris en charge par Spring MVC + JPA + Jackson.

### Étape 4
1. **Si on renvoie l'entité `Note` au lieu de `NoteVue` : que devient le JSON ?** Jackson sérialise l'entité complète, y compris `matiere` (objet `Matiere` imbriqué) → JSON plus verbeux, avec des champs non prévus par le contrat, et risque de boucle infinie si relations bidirectionnelles.
2. **Deux raisons de ne pas renvoyer une entité :**
   - **Découplage contrat / modèle** : le contrat HTTP ne doit pas dépendre du schéma JPA (un changement d'entité casserait l'API).
   - **Sécurité / fuite d'information** : l'entité peut exposer des champs sensibles ou des relations internes (ex. `matiere` complète).
   - (bonus) **Performance** : chargement EAGER de relations inutiles.
3. **Couches des classes :**
   - `Matiere`, `Note` → **couche modèle / persistance** (entités JPA)
   - `MatiereRepository`, `NoteRepository` → **couche accès aux données** (repositories)
   - `NoteService` → **couche métier** (service)
   - `MatiereController`, `NoteController` → **couche présentation** (contrôleurs REST)
   - `NoteVue`, `NouvelleNote`, `Correction`, `Moyenne` → **couche présentation / DTO** (records)
   - `GestionErreurs` → **couche présentation** (gestion d'erreurs HTTP)
   - `DonneeInvalide` → **couche métier** (exception)

### Étape 5
1. **Le PATCH n'appelle jamais `save`. D'où vient l'update ?** De `@Transactional` : à la fin de la méthode, Spring **flush** l'`EntityManager`, qui détecte que `valeur` a changé (dirty checking) et génère l'`UPDATE`. Sans `save()`, la modif est persistée.
2. **Sans `@Transactional`, que constate-t-on ?** La note est modifiée **en mémoire** mais **pas en base** : le `GET` suivant renvoie l'**ancienne** valeur. L'`EntityManager` est fermé sans flush.
3. **`{"valeur":12,"etudiantId":9}` sur PATCH /api/notes/1 → l'étudiant change-t-il ?** **Non** : `Correction` ne contient que `Double valeur`, donc `etudiantId` est **ignoré** (Jackson l'accepte mais le record ne le mappe pas). Comme au TP 6 (Q5 étape 4 séance 2), seuls les champs du DTO sont modifiables.

### Étape 6
1. **Au TP 6, il fallait une requête préparée pour arrêter `3 OR 1=1` : qui l'arrête ici ?** Spring, **avant** d'atteindre la base : le paramètre est typé `Long`, la conversion `"3 OR 1=1" → Long` échoue → `MethodArgumentTypeMismatchException` → 400. La requête SQL n'est jamais exécutée.
2. **Et si le paramètre était déclaré en `String` ?** Spring l'accepterait tel quel et le passerait à JPA. Mais la requête `findByEtudiantIdOrderById` utilise un **paramètre lié** (`?`), donc **pas d'injection** possible — H2 recevrait la chaîne `"3 OR 1=1"` comme valeur littérale, pas comme SQL. En revanche, si on concaténait la chaîne dans du SQL natif, l'injection serait possible.

### Étape 7
1. **Combien de requêtes pour 30 notes dans 30 matières (sans `JOIN FETCH`) ?** **31** (1 pour les notes + 30 pour les matières) — c'est le N+1.
2. **EAGER vs LAZY ?**
   - **EAGER** : chargé immédiatement avec l'entité (jointure ou select séparé).
   - **LAZY** : chargé à la demande, au premier accès au getter (proxy).
3. **Valeurs par défaut :** `@ManyToOne` → **EAGER** ; `@OneToMany` → **LAZY**.




## 2. Tableau comparatif TP 6 (Servlet) vs TP 7 (Spring Boot)

| Tâche | TP 6 — qui s'en occupait ? | TP 7 — qui s'en occupe ? |
|---|---|---|
| **Choisir la méthode à appeler** | Nous, à la main : `doGet`/`doPost` dans chaque Servlet, `if (path.equals(...))` | Spring MVC : `@GetMapping`, `@PostMapping`, `@PatchMapping`, `@DeleteMapping` + `@RequestMapping` |
| **Convertir les paramètres** | Nous : `request.getParameter("etudiant")` + `Long.parseLong(...)` + gestion d'erreur manuelle | Spring : `@RequestParam`, `@PathVariable`, conversion automatique `String → Long`, `MethodArgumentTypeMismatchException` si invalide |
| **Gérer la connexion** | Nous : `DriverManager.getConnection(...)`, `try/finally close()`, pool maison | Spring Boot : `spring.datasource.url` + HikariCP auto-configuré, injection de `EntityManager`/repositories |
| **Écrire le SQL** | Nous : `PreparedStatement`, `SELECT ... FROM note WHERE etudiant_id = ?`, mapping `ResultSet → objet` à la main | Hibernate/JPA : génère le SQL depuis les entités (`@Entity`, `@ManyToOne`), `JpaRepository` fournit `findAll`, `findById`, `save`, `deleteById` ; `@Query` JPQL pour les requêtes métier |
| **Produire le JSON** | Nous : `response.setContentType("application/json")`, concaténation de Strings (risque d'oubli d'échappement) | Jackson : sérialisation automatique des records/objets, `Content-Type: application/json` posé par Spring |
| **Valider** | Nous : `if (valeur < 0 || valeur > 20) ...`, `if (etudiantId == null) ...` | Bean Validation : `@NotNull`, `@DecimalMin`, `@DecimalMax`, `@Digits`, `@Size` + `@Valid` sur `@RequestBody` |
| **Gérer la transaction** | Nous : `connection.setAutoCommit(false)`, `commit()`, `rollback()` dans un `try/catch` | Spring : `@Transactional` sur la méthode du service, commit/rollback automatiques |

## 3. Comptage des lignes

```bash
wc -l api/java/src/main/java/mr/fst/mesnotes/*.java api/spring/src/main/java/mr/fst/mesnotes/*.java
```

| API | Fichiers |lignes |
|---|---|---|
|  TP 6 —   `api/java/`| 5 | **327** |
|  TP 7 —   `api/spring/` | 14 | **386**|
|  **Total** | **19** |  **713** |

**Analyse :** le total est proche (327 vs 386), mais la répartition diffère radicalement. Le TP 6 concentre la logique dans **5 gros fichiers** (Base, MatieresServlet, NoteDao, NotesServlet, ReleveServlet) avec beaucoup de plomberie JDBC/JSON manuelle. Le TP 7 éclate la logique en **14 petits fichiers** (entités, repositories, service, contrôleurs, DTO, gestion d'erreurs), chacun très court et déclaratif. On gagne en lisibilité et en séparation des couches, au prix d'un plus grand nombre de fichiers.
