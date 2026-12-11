package mr.fst.mesnotes;

import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class GestionErreurs {

    // 400 — contraintes @Valid
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> validation(MethodArgumentNotValidException e) {
        List<Map<String, String>> champs = e.getBindingResult().getFieldErrors().stream()
                .map(fe -> Map.of("champ", fe.getField(), "message", fe.getDefaultMessage()))
                .toList();
        return ResponseEntity.badRequest().body(Map.of(
                "erreur", "validation",
                "message", "Données invalides",
                "champs", champs
        ));
    }

    // 400 — paramètre du mauvais type (ex: ?etudiant=abc)
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, Object>> typeMismatch(MethodArgumentTypeMismatchException e) {
        return ResponseEntity.badRequest().body(Map.of(
                "erreur", "type",
                "message", "Paramètre '" + e.getName() + "' invalide",
                "champs", List.of()
        ));
    }

    // 400 — paramètre absent
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<Map<String, Object>> missingParam(MissingServletRequestParameterException e) {
        return ResponseEntity.badRequest().body(Map.of(
                "erreur", "parametre",
                "message", "Paramètre '" + e.getParameterName() + "' manquant",
                "champs", List.of()
        ));
    }

    // 400 — JSON mal formé
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> jsonMalForme(HttpMessageNotReadableException e) {
        return ResponseEntity.badRequest().body(Map.of(
                "erreur", "json",
                "message", "JSON mal formé",
                "champs", List.of()
        ));
    }

    // 400 — matière inconnue (exception métier)
    @ExceptionHandler(DonneeInvalide.class)
    public ResponseEntity<Map<String, Object>> donneeInvalide(DonneeInvalide e) {
        return ResponseEntity.badRequest().body(Map.of(
                "erreur", "donnee",
                "message", e.getMessage(),
                "champs", List.of()
        ));
    }

    // 404 — ressource introuvable
    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<Map<String, Object>> introuvable(NoSuchElementException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
                "erreur", "introuvable",
                "message", e.getMessage(),
                "champs", List.of()
        ));
    }
}