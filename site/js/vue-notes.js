const Vue = {
  afficherNotes(notes, nomMatiere, estInsuffisante) {
    const cartes = document.querySelector("#cartes");
    cartes.replaceChildren();

    for (const n of notes) {
      const article = document.createElement("article");
      article.className = "carte";

      const h2 = document.createElement("h2");
      h2.textContent = nomMatiere(n.matiereId);

      const pValeur = document.createElement("p");
      pValeur.textContent = `${n.valeur}/20`;
      if (estInsuffisante(n)) {
        pValeur.classList.add("insuffisant");
        pValeur.textContent += " (insuffisant)";
      }

      const pComment = document.createElement("p");
      pComment.textContent = n.commentaire ?? "";

      article.append(h2, pValeur, pComment);
      cartes.append(article);
    }
  },

  annoncer(texte) {
    const b = document.querySelector("#banniere");
    b.textContent = texte;
    b.hidden = false;
    clearTimeout(this._minuteur);
    this._minuteur = setTimeout(() => { b.hidden = true; }, 5000);
  },

  erreur(texte) {
    document.querySelector("#message").textContent = texte;
  },
};
