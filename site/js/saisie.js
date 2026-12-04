const formulaire = document.querySelector("#saisie");
const listeEtudiants = document.querySelector("#etudiantId");
const message = document.querySelector("#message");

async function chargerEtudiants() {
    try {
        const etudiants = await appeler("/api/etudiants");

        etudiants.forEach(etudiant => {
            const option = document.createElement("option");

            option.value = etudiant.id;
            option.textContent = etudiant.nom;

            listeEtudiants.append(option);
        });

    } catch (err) {
        message.textContent = err.message;
    }
}

chargerEtudiants();

formulaire.addEventListener("submit", async (event) => {
    event.preventDefault();

    const corps = {
        etudiantId: Number(listeEtudiants.value),
        matiereId: Number(document.querySelector("#matiereId").value),
        valeur: Number(document.querySelector("#valeur").value),
        commentaire: document.querySelector("#commentaire").value
    };

    try {
        const donnees = await appeler("/api/notes", {
            methode: "POST",
            corps: corps
        });

        message.textContent = `Note publiée (n° ${donnees.id})`;
        formulaire.reset();

    } catch (err) {
        if (err.statut === 400 && err.champs) {
            message.textContent = Object.values(err.champs).join(" — ");
        } else {
            message.textContent = err.message;
        }
    }
});