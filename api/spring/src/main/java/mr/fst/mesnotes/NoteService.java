package mr.fst.mesnotes;

import java.util.List;
import java.util.NoSuchElementException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NoteService {

    private final NoteRepository noteRepository;
    private final MatiereRepository matiereRepository;

    public NoteService(NoteRepository noteRepository, MatiereRepository matiereRepository) {
        this.noteRepository = noteRepository;
        this.matiereRepository = matiereRepository;
    }

    public List<NoteVue> notesEtudiant(Long etudiantId) {
        return noteRepository.notesAvecMatiere(etudiantId)
                .stream()
                .map(NoteVue::de)
                .toList();
    }

    public NoteVue note(Long id) {
        Note n = noteRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Note " + id + " introuvable"));
        return NoteVue.de(n);
    }

    public Moyenne moyenne(Long etudiantId) {
        Double m = noteRepository.moyenne(etudiantId);
        if (m == null) m = 0.0;
        double arrondie = Math.round(m * 100.0) / 100.0;
        return new Moyenne(arrondie, arrondie >= 10.0);
    }

    // ---- Étape 5 ----

    public NoteVue publier(NouvelleNote nn) {
        Matiere matiere = matiereRepository.findById(nn.matiereId())
                .orElseThrow(() -> new DonneeInvalide("Matière " + nn.matiereId() + " inconnue"));
        Note n = new Note(nn.etudiantId(),nn.valeur(),matiere, nn.commentaire());
        Note saved = noteRepository.save(n);
        return NoteVue.de(saved);
    }

    @Transactional
    public NoteVue corriger(Long id, Correction c) {
        Note n = noteRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Note " + id + " introuvable"));
        n.setValeur(c.valeur());
        return NoteVue.de(n);   // pas de save() : @Transactional flush automatiquement
    }

    public void supprimer(Long id) {
        if (!noteRepository.existsById(id)) {
            throw new NoSuchElementException("Note " + id + " introuvable");
        }
        noteRepository.deleteById(id);
    }
}