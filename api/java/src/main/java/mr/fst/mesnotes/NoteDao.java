package mr.fst.mesnotes;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.sql.Statement;

public class NoteDao {

    public List<Map<String, Object>> parEtudiant(int etudiantId) throws SQLException {
        String sql = "SELECT id, etudiant_id, matiere_id, valeur, commentaire "
                   + "FROM note WHERE etudiant_id = ? ORDER BY id";

        List<Map<String, Object>> liste = new ArrayList<>();

        try (Connection c = Base.connexion();
             PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setInt(1, etudiantId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", rs.getInt("id"));
                    m.put("etudiantId", rs.getInt("etudiant_id"));
                    m.put("matiereId", rs.getInt("matiere_id"));
                    m.put("valeur", rs.getBigDecimal("valeur"));
                    m.put("commentaire", rs.getString("commentaire"));
                    liste.add(m);
                }
            }
        }
        return liste;
    }
    public int ajouter(int etudiantId, int matiereId, double valeur, String commentaire)
        throws SQLException {
    String sql = "INSERT INTO note (etudiant_id, matiere_id, valeur, commentaire) "
               + "VALUES (?, ?, ?, ?)";

    try (Connection c = Base.connexion();
         PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

        ps.setInt(1, etudiantId);
        ps.setInt(2, matiereId);
        ps.setDouble(3, valeur);
        ps.setString(4, commentaire);
        ps.executeUpdate();

        try (ResultSet rs = ps.getGeneratedKeys()) {
            if (rs.next()) return rs.getInt(1);
        }
    }
    return -1;
}

}