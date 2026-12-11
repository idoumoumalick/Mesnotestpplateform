package mr.fst.mesnotes;

import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class NoteController {

    private final NoteService noteService;

    public NoteController(NoteService noteService) {
        this.noteService = noteService;
    }

    @GetMapping("/notes")
    public List<NoteVue> notes(@RequestParam("etudiant") Long etudiantId) {
        return noteService.notesEtudiant(etudiantId);
    }

    @GetMapping("/notes/{id}")
    public NoteVue note(@PathVariable Long id) {
        return noteService.note(id);
    }

    @GetMapping("/etudiants/{id}/moyenne")
    public Moyenne moyenne(@PathVariable Long id) {
        return noteService.moyenne(id);
    }

    // ---- Étape 5 ----

    @PostMapping("/notes")
    public ResponseEntity<NoteVue> publier(@Valid @RequestBody NouvelleNote nn) {
        NoteVue vue = noteService.publier(nn);
        return ResponseEntity.created(URI.create("/api/notes/" + vue.id())).body(vue);
    }

    @PatchMapping("/notes/{id}")
    public NoteVue corriger(@PathVariable Long id, @RequestBody Correction c) {
        return noteService.corriger(id, c);
    }

    @DeleteMapping("/notes/{id}")
    public ResponseEntity<Void> supprimer(@PathVariable Long id) {
        noteService.supprimer(id);
        return ResponseEntity.noContent().build();
    }
}