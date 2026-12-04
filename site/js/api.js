
// Adresse de l'API
const API = "http://localhost:3000";

// Récupérer le jeton
function jeton() {
    return sessionStorage.getItem("jeton");
}

// Envoyer une requête à l'API
async function appeler(chemin, { methode = "GET", corps } = {}) {

    const options = {
        method: methode,
        headers: {}
    };

    // Ajouter le jeton si disponible
    if (jeton()) {
        options.headers.Authorization = `Bearer ${jeton()}`;
    }

    // Ajouter le corps de la requête
    if (corps !== undefined) {
        options.headers["Content-Type"] = "application/json";
        options.body = JSON.stringify(corps);
    }

    // Envoyer la requête
    const rep = await fetch(API + chemin, options);

    // Gérer une erreur d'authentification
    if (rep.status === 401 && chemin !== "/api/auth/connexion") {
        sessionStorage.clear();
        location.href = "index.html";
        return;
    }

    // Récupérer la réponse JSON
    const donnees = rep.status === 204 ? null : await rep.json();

    // Gérer les erreurs HTTP
    if (!rep.ok) {
        const err = new Error(donnees.message);
        err.statut = rep.status;
        err.champs = donnees.champs;
        throw err;
    }

    return donnees;
}
