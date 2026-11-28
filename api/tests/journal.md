
# Nottons le résultat de chaque commande

### 1ére requête :
curl -s [https://httpbin.org/anything](https://httpbin.org/anything) -H "X-Binome: 7" -d '{"valeur": 15}' <br>
### 2ére requête :
curl -i [https://httpbin.org/status/418](https://httpbin.org/status/418)
### 3ére requête :
curl [https://expired.badssl.com](https://expired.badssl.com) ; echo "code de sortie : $?"<br>

#### Réponses au questions d'étape 0 — Des serveurs faits pour les tests :
Q1.Dans la réponse de /anything, retrouvez votre en-tête X-Binome, la méthode et le corps. Quelle
méthode curl a-t-il choisie tout seul, et pourquoi ?.<br>

- X-Binome: "7"<br>
- method: "POST"<br>
- Corps est dans le champs form  :"form": {         
    "'{valeur:": "" 
  },                
  "json": null      
}<br>

POST, parce que l'option -d permet d'envoyer des données dans le corps de la requête et curl choisit automatiquement POST.<br>

Q2. Quel est le Content-Type et dans quel champ apparaît le corps ? Qu'aurait-il fallu ajouter pour envoyer du vrai JSON ?<br>
- Content-Type : application/x-www-form-urlencoded<br>
- Le corps apparaît dans le champ form.<br>
- Le champ json vaut null.<br>
Il fallait ajouter :<br>
-H "Content-Type: application/json"

Q3. Quel texte accompagne le code 418
- I'm a teapot!

Q4.Pourquoi curl refuse-t-il expired.badssl.com ? Que vaut le code de sortie ?<br>
- Parce que  le certificat est expiré il m'avait écrit The received certificate has expired.
- le code de sortie est 35

#### Réponses au questions d'étape 1 — Se connecter :
1.Repérez la ligne de statut, les en-têtes et le corps<br>
  la ligne de statut  : HTTP/1.1 200 OK

  Les en-têtes : 
  - X-Powered-By: Express
  - Content-Type: application/json; charset=utf-8
  - Content-Length: 251
  - ETag: W/"fb-E/G0SD+3WwJEvgfGkJd6+6bnBbQ"
  - Date: Sat, 28 Nov 2026 00:03:48 GMT
  - Connection: keep-alive
  - Keep-Alive: timeout=5

  Le corps (Body)  contient deux élements:<br>
  - jeton :
    - jwt  formé de la façon suivante : Header.Payload.Signature <br>

            eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9  (Header) 
            eyJzdWIiOjMsInJvbGUiOiJldHVkaWFudCIsImV4cCI6MTc5NTgyNzgyOH0 (payload)
            -0wnPeOpdacUXFbMHDCofQUhP5IA6ErNZmoM4Ljpd8s  (signature)
  - utilisateur : 
    - id : 3
    - nom: Aminetou (étudiant 1)
    - email: etudiant1@fst.mr 
    - role :etudiant<br>

2.Réessayez avec un mauvais mot de passe, puis avec un e-mail inexistant. Les deux messages sont ils différents ? Pourquoi est-ce important ?

    Non,les deux messanges sont identiques. dans le deux cas j'ai obtenu :{"erreur":"non_authentifie","message":"E-mail ou mot de passe incorrect."} 
    c'est important car il n'a pas precisé ce qui est mauvais,et pour cela on ne connait pas la quelle entre le deux faut .
    ceci c'est important pour la sécurité .
  
#### Réponses — Étape 2 : Parcourir l'API en étudiant

Pour toutes les routes testées, le serveur a retourné le code de statut HTTP 200 OK.

Les réponses contiennent uniquement les informations correspondant à mon compte étudiant (ID = 3), notamment mes matières, mes notes et ma moyenne.

L'API respecte donc le contrat pour les routes testées : elle retourne les informations attendues et associées à l'étudiant authentifié.

#### Réponses — Étape 3 — Essayer de tricher

 
1 **Lire les notes d'un autre avec un filtre**
  ***Resultat obtenu*** 200 OK, mais l'API a retourné uniquement les notes (etudiantId = 3).
  
  ***Conclusion*** le paramétre etudiant=4 ne peut pas accedé a une note pour  un autre  

2 **Lire la note d'un autre en changeant le numéro**
  ***Résultat obtenu*** 404 Not Found avec le message Note introuvable.

  **Conclusion** : la note demandée n'a pas été trouvée. Attention, nous n'avons pas confirmé que la note 10 existe et appartient à un autre étudiant.

3 **Tentative d'ajout d'une note par un étudiant :**

J'ai essayé d'ajouter une note de 20 en utilisant mon compte étudiant.

Le serveur a retourné le code HTTP 403 Forbidden avec le message « Réservé aux enseignants ».

Cela signifie que l'authentification a réussi, mais que l'autorisation a été refusée, car cette opération est réservée aux enseignants.

**Conclusion :** un étudiant ne peut pas ajouter une note avec son propre compte .

4 **Appel d'une route sans jeton et avec un jeton tronqué :**

- Sans jeton JWT : le serveur retourne `401 Unauthorized`, car l'utilisateur n'est pas authentifié.
- Avec un jeton tronqué : le serveur retourne également `401 Unauthorized`, car le jeton est invalide.

**Conclusion :** l'API vérifie la validité du jeton JWT avant d'autoriser l'accès aux routes protégées.

5 **Falsifier le jeton**

a. Pourquoi l'API refuse-t-elle ce jeton alors que vous avez gardé la signature d'origine ?

    Parce que la modification du Payload change les données signées. La signature originale ne correspond donc plus au nouveau Payload. La vérification de la signature échoue et l'API rejette le jeton.
 
b.Quel est le rôle de la troisième partie du jeton ?

    La troisième partie est la signature numérique (Signature). Elle permet de vérifier l'intégrité et l'authenticité du jeton et de détecter toute modification du Header ou du Payload.


#### Réponses — Étape 4 — Les écritures en enseignant


1. **Publiez une note**
    La requête POST retourne le code 201 Created, ce qui signifie que la note a été créée avec succès. L'en-tête Location: /api/notes/82 indique l'URL de la nouvelle ressource créée. La note possède l'identifiant 82, appartient à l'étudiant 3, concerne la matière 1 et a une valeur de 15.

2. **Corrigez-la avec PATCH, supprimez-la avec DELETE. Quel code pour chacun ? Que renvoie un second DELETE identique ?**
    Le PATCH retourne le code 200 (OK), ce qui indique que la note a été modifiée avec succès. Le premier DELETE retourne 204 (No Content), car la note a été supprimée. Le deuxième DELETE retourne 404 (Not Found), car la note n'existe plus

3. **Envoyez une note de 25, puis une note de "quinze", puis un JSON mal formé. Relevez le code et le contenu du champ champs de la réponse d'erreur**
3.1.  
Le serveur retourne le code 400 (Bad Request), car la valeur 25 dépasse la limite maximale autorisée (20). Le champ champs indique que la valeur doit être un  nombre compris entre 0 et 20, avec deux décimales au maximum.
3.2
Le serveur retourne le code 400 (Bad Request), car la valeur « quinze » est une chaîne de caractères et non un nombre. Le champ champs indique que la valeur doit être un nombre compris entre 0 et 20, avec deux décimales au maximum.
3.3
Le serveur retourne le code 400 (Bad Request), car le JSON envoyé est mal formé : il manque une accolade fermante. Le message d'erreur est « JSON mal formé ». Le champ champs est absent, car le serveur n'a pas pu analyser le JSON.

4. **Envoyez deux fois exactement le même POST. Combien de notes existent ensuite ? Faites le lien avec l'exercice 3 du TD.**
Les deux requêtes POST retournent le code 201 (Created). Deux notes distinctes sont créées avec les identifiants 83 et 84, malgré des données identiques. L'API ne vérifie donc pas les doublons lors de la création des notes
5. Essayez de changer l'étudiant d'une note 
La requête PATCH retourne le code 200 (OK). La valeur de la note est modifiée de 13 à 12, mais le champ etudiantId reste égal à 3 malgré l'envoi de la valeur 9. L'API ignore donc le champ etudiantId lors de la modification d'une note.








      


