// Aucun accès au DOM dans ce fichier

async function chargerDecisions() {
    const resp = await fetch("/api/decisions");
    if (!resp.ok) throw new Error("Erreur serveur " + resp.status);
    return resp.json();
}

async function envoyerDecision(id, statut, reponse, nouvelleValeur) {
    const body = { statut, reponse };
    if (nouvelleValeur !== null && nouvelleValeur !== "") {
        body.nouvelleValeur = parseFloat(nouvelleValeur);
    }
    const resp = await fetch("/api/decisions/" + id, {
        method: "PUT",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(body)
    });
    const data = await resp.json();
    if (!resp.ok) throw { code: resp.status, data };
    return data;
}
