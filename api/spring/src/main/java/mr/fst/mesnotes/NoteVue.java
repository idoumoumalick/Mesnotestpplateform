package mr.fst.mesnotes;

public record NoteVue(Long id, Long etudiantId, Long matiereId, double valeur, String commentaire) {

    public static NoteVue de(Note n) {
        return new NoteVue(n.getId(), n.getEtudiantId(), n.getMatiere().getId(), n.getValeur(), n.getCommentaire());
    }
}