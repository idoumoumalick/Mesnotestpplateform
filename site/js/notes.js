
// Vérifier si l'utilisateur est connecté
if (!sessionStorage.getItem("jeton")) {
    location.href = "index.html";
}

// Fonction principale
async function afficherNotes() {

    const message = document.querySelector("#message");
    const cartes = document.querySelector("#cartes");

    try {

        // Charger les matières puis les notes
        const matieres = await appeler("/api/matieres");
        const notes = await appeler("/api/notes");

        // Supprimer les trois cartes d'exemple
        cartes.replaceChildren();

        // Chercher le nom d'une matière par son ID
        function nomMatiere(id) {
            const matiere = matieres.find(m => m.id === id);

            return matiere
                ? matiere.intitule
                : "Matière inconnue";
        }

        // Construire une carte pour chaque note
        for (const n of notes) {

            const carte = document.createElement("article");
            carte.className = "carte";

            const titre = document.createElement("h2");
            titre.textContent = nomMatiere(n.matiereId);

            const paragrapheNote = document.createElement("p");
            paragrapheNote.textContent = `${n.valeur}/20`;

            const paragrapheCommentaire = document.createElement("p");
            paragrapheCommentaire.textContent = n.commentaire;

            carte.append(titre, paragrapheNote, paragrapheCommentaire);

            if (n.valeur < 10) {
                carte.classList.add("insuffisant");

                const avertissement = document.createElement("p");
                avertissement.textContent = "(insuffisant)";
                carte.append(avertissement);
            }

            document.querySelector("#cartes").append(carte);
        }

    } catch (err) {
        message.textContent = err.message;
    }
}

// Exécuter la fonction
afficherNotes();
