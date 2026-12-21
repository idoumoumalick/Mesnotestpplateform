package mr.fst.mesnotes;

import java.sql.*;
import java.util.*;

public class DepotDao {

    public List<Map<String, Object>> parEtudiant(int etudiantId) throws SQLException {
        String sql = "SELECT id, note_id, etudiant_id, motif, statut, reponse, deposee_le "
                   + "FROM reclamation WHERE etudiant_id = ? ORDER BY id";
        List<Map<String, Object>> liste = new ArrayList<>();
        try (Connection c = Base.connexion();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, etudiantId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", rs.getInt("id"));
                    m.put("noteId", rs.getInt("note_id"));
                    m.put("etudiantId", rs.getInt("etudiant_id"));
                    m.put("motif", rs.getString("motif"));
                    m.put("statut", rs.getString("statut"));
                    m.put("reponse", rs.getString("reponse"));
                    m.put("deposeeLe", rs.getTimestamp("deposee_le").toString());
                    liste.add(m);
                }
            }
        }
        return liste;
    }

    public Map<String, Object> trouver(int id) throws SQLException {
        String sql = "SELECT id, note_id, etudiant_id, motif, statut, reponse, deposee_le "
                   + "FROM reclamation WHERE id = ?";
        try (Connection c = Base.connexion();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", rs.getInt("id"));
                    m.put("noteId", rs.getInt("note_id"));
                    m.put("etudiantId", rs.getInt("etudiant_id"));
                    m.put("motif", rs.getString("motif"));
                    m.put("statut", rs.getString("statut"));
                    m.put("reponse", rs.getString("reponse"));
                    m.put("deposeeLe", rs.getTimestamp("deposee_le").toString());
                    return m;
                }
            }
        }
        return null;
    }

    public int deposer(int etudiantId, int noteId, String motif) throws SQLException, HttpException {
        // Vérifier que la note existe et appartient à l'étudiant
        String sqlNote = "SELECT etudiant_id FROM note WHERE id = ?";
        try (Connection c = Base.connexion();
             PreparedStatement ps = c.prepareStatement(sqlNote)) {
            ps.setInt(1, noteId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new HttpException(404, "Note introuvable");
                if (rs.getInt("etudiant_id") != etudiantId)
                    throw new HttpException(404, "Note introuvable pour cet étudiant");
            }
        }

        String sql = "INSERT INTO reclamation (note_id, etudiant_id, motif) VALUES (?, ?, ?)";
        try (Connection c = Base.connexion();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, noteId);
            ps.setInt(2, etudiantId);
            ps.setString(3, motif);
            try {
                ps.executeUpdate();
            } catch (SQLException e) {
                if ("23505".equals(e.getSQLState()))
                    throw new HttpException(409, "Une réclamation existe déjà pour cette note");
                throw e;
            }
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        return -1;
    }
}
