let toutesLesDecisions = [];

async function recharger() {
    try {
        toutesLesDecisions = await chargerDecisions();
        remplirFiltreMatiere(toutesLesDecisions);
        const filtre = document.getElementById("filtreMatiere").value;
        afficherCartes(toutesLesDecisions, filtre, traiterDecision);
    } catch (e) {
        afficherMessage("Impossible de charger les réclamations.", false);
    }
}

async function traiterDecision(id, statut, reponse, nouvelleValeur) {
    try {
        await envoyerDecision(id, statut, reponse, nouvelleValeur);
        afficherMessage("Décision enregistrée.", true);
        await recharger();
    } catch (err) {
        if (err.data) {
            afficherErreursChamps(err.data);
        } else {
            afficherMessage("Erreur inattendue.", false);
        }
    }
}

document.getElementById("filtreMatiere").addEventListener("change", () => {
    const filtre = document.getElementById("filtreMatiere").value;
    afficherCartes(toutesLesDecisions, filtre, traiterDecision);
});

recharger();
