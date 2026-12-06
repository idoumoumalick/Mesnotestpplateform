if (!sessionStorage.getItem("jeton")) {
  location.href = "index.html";
}

function rafraichir() {
  Vue.afficherNotes(
    Modele.notes,
    Modele.nomMatiere.bind(Modele),
    Modele.estInsuffisante
  );
}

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

async function demarrer() {
  await Modele.charger();
  rafraichir();
  ecouterLeFlux();
}

demarrer().catch((err) => Vue.erreur(err.message));
