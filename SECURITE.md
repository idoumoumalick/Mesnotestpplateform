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



