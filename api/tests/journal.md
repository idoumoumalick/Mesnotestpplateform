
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

