const Modele = {
  matieres: [],
  notes: [],

  async charger() {
    this.matieres = await appeler("/api/matieres");
    this.notes    = await appeler("/api/notes");
  },

  ajouter(note) {
    this.notes.push(note);
  },

  nomMatiere(id) {
    const m = this.matieres.find((x) => x.id === id);
    return m ? m.intitule : "Matière inconnue";
  },

  estInsuffisante(note) {
    return note.valeur < 10;
  },
};
