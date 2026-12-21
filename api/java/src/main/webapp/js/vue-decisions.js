// Aucun appel à l'API dans ce fichier

function afficherMessage(texte, ok) {
    const el = document.getElementById("message");
    el.textContent = texte;
    el.className = ok ? "ok" : "ko";
}

function remplirFiltreMatiere(decisions) {
    const sel = document.getElementById("filtreMatiere");
    const matieres = [...new Set(decisions.map(d => d.matiere))];
    // Garder l'option "Toutes"
    sel.querySelectorAll("option:not([value=''])").forEach(o => o.remove());
    matieres.forEach(m => {
        const opt = document.createElement("option");
        opt.value = m;
        // textContent échappe automatiquement — pas de XSS
        opt.textContent = m;
        sel.appendChild(opt);
    });
}

function afficherCartes(decisions, filtre, onDecision) {
    const conteneur = document.getElementById("cartes");
    conteneur.innerHTML = "";

    const filtrees = filtre ? decisions.filter(d => d.matiere === filtre) : decisions;

    if (filtrees.length === 0) {
        const p = document.createElement("p");
        p.textContent = "Aucune réclamation ouverte.";
        conteneur.appendChild(p);
        return;
    }

    filtrees.forEach(d => {
        const carte = document.createElement("article");
        carte.className = "carte";

        // Titre
        const h2 = document.createElement("h2");
        h2.textContent = d.matiere + " — étudiant " + d.etudiantId;
        carte.appendChild(h2);

        // Infos
        const infos = [
            ["Note actuelle", d.valeurActuelle + "/20"],
            ["Motif", d.motif],
            ["Déposée le", d.deposeeLe]
        ];
        infos.forEach(([label, val]) => {
            const p = document.createElement("p");
            const b = document.createElement("b");
            b.textContent = label + " : ";
            p.appendChild(b);
            p.appendChild(document.createTextNode(val));
            carte.appendChild(p);
        });

        // Formulaire de décision
        const form = document.createElement("form");
        form.innerHTML = `
            <label for="statut-${d.id}">Décision</label>
            <select id="statut-${d.id}" name="statut" required>
                <option value="">-- choisir --</option>
                <option value="acceptee">Acceptée</option>
                <option value="refusee">Refusée</option>
            </select>
            <label for="nouvelleValeur-${d.id}">Nouvelle note (facultatif, si acceptée)</label>
            <input id="nouvelleValeur-${d.id}" name="nouvelleValeur" type="number"
                   min="0" max="20" step="0.01" placeholder="ex: 11">
            <label for="reponse-${d.id}">Réponse</label>
            <textarea id="reponse-${d.id}" name="reponse" maxlength="500" required></textarea>
            <button type="submit">Valider</button>
        `;

        form.addEventListener("submit", e => {
            e.preventDefault();
            const statut = form.querySelector("[name=statut]").value;
            const reponse = form.querySelector("[name=reponse]").value;
            const nouvelleValeur = form.querySelector("[name=nouvelleValeur]").value;
            onDecision(d.id, statut, reponse, nouvelleValeur);
        });

        carte.appendChild(form);
        conteneur.appendChild(carte);
    });
}

function afficherErreursChamps(data) {
    if (!data.champs) return;
    afficherMessage("Erreur : " + data.message + " (" + data.champs.join(", ") + ")", false);
}
