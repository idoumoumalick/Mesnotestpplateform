
// Vérifier si l'utilisateur est connecté
if (!sessionStorage.getItem("jeton")) {
    location.href = "index.html";
}

// Fonction pour afficher la moyenne
async function afficherMoyenne() {

    const message = document.querySelector("#message");
    const paragrapheMoyenne = document.querySelector("#moyenne");
    const paragrapheResultat = document.querySelector("#resultat");

    try {

        // Récupérer l'utilisateur depuis sessionStorage
        const utilisateur = JSON.parse(
            sessionStorage.getItem("utilisateur")
        );

        // Récupérer la moyenne depuis l'API
        const donnees = await appeler(
            `/api/etudiants/${utilisateur.id}/moyenne`
        );

        // Afficher la moyenne
        paragrapheMoyenne.textContent =
            `Ma moyenne : ${donnees.moyenne}/20`;

        // Afficher le résultat
        if (donnees.admis) {
            paragrapheResultat.textContent = "Résultat : Admis";
        } else {
            paragrapheResultat.textContent = "Résultat : Non admis";
        }

    } catch (err) {
        message.textContent = err.message;
    }
}

// Exécuter la fonction
afficherMoyenne();