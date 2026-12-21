package mr.fst.mesnotes;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NoteRepository extends JpaRepository<Note, Long> {

    @Query("""
        SELECT n FROM Note n JOIN FETCH n.matiere
        WHERE n.etudiantId = :id
        ORDER BY n.id
        """)
    List<Note> notesAvecMatiere(@Param("id") Long etudiantId);

    @Query("""
        SELECT SUM(n.valeur * n.matiere.coefficient) / SUM(n.matiere.coefficient)
        FROM Note n
        WHERE n.etudiantId = :id
        """)
    Double moyenne(@Param("id") Long etudiantId);
}