
// Récupérer le formulaire
const formulaire = document.querySelector("#connexion");

// Récupérer le message
const message = document.querySelector("#message");

// Écouter l'événement submit
formulaire.addEventListener("submit", async (event) => {

    // Empêcher le rechargement de la page
    event.preventDefault();

    // Récupérer les valeurs des champs
    const email = document.querySelector("#email").value;
    const motDePasse = document.querySelector("#mdp").value;

    try {

        // Envoyer les données à l'API
        const donnees = await appeler(
            "/api/auth/connexion",
            {
                methode: "POST",
                corps: {
                    email: email,
                    motDePasse: motDePasse
                }
            }
        );

        // Enregistrer le jeton
        sessionStorage.setItem("jeton", donnees.jeton);

        // Enregistrer l'utilisateur
        sessionStorage.setItem(
            "utilisateur",
            JSON.stringify(donnees.utilisateur)
        );

        // Redirection selon le rôle
        if (donnees.utilisateur.role === "enseignant") {
            location.href = "saisie.html";
        } else {
            location.href = "mes-notes.html";
        }

    } catch (err) {

        // Afficher le message d'erreur
        message.textContent = err.message;

    }

});
