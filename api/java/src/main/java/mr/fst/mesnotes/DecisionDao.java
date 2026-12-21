package mr.fst.mesnotes;

import java.sql.*;
import java.util.*;

public class DecisionDao {

    public List<Map<String, Object>> aTraiter() throws SQLException {
        String sql = "SELECT r.id, r.note_id, r.etudiant_id, m.intitule AS matiere, "
                   + "n.valeur AS valeurActuelle, r.motif, r.deposee_le "
                   + "FROM reclamation r "
                   + "JOIN note n ON n.id = r.note_id "
                   + "JOIN matiere m ON m.id = n.matiere_id "
                   + "WHERE r.statut = 'ouverte' "
                   + "ORDER BY r.deposee_le ASC";
        List<Map<String, Object>> liste = new ArrayList<>();
        try (Connection c = Base.connexion();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", rs.getInt("id"));
                m.put("noteId", rs.getInt("note_id"));
                m.put("etudiantId", rs.getInt("etudiant_id"));
                m.put("matiere", rs.getString("matiere"));
                m.put("valeurActuelle", rs.getBigDecimal("valeurActuelle"));
                m.put("motif", rs.getString("motif"));
                m.put("deposeeLe", rs.getTimestamp("deposee_le").toString());
                liste.add(m);
            }
        }
        return liste;
    }

    public Map<String, Object> decider(int id, String statut, String reponse, Double nouvelleValeur)
            throws SQLException, HttpException {
        Connection c = Base.connexion();
        try {
            c.setAutoCommit(false);

            // Verrouiller la ligne pour éviter deux décisions simultanées
            PreparedStatement lock = c.prepareStatement(
                "SELECT statut, note_id FROM reclamation WHERE id = ? FOR UPDATE");
            lock.setInt(1, id);
            ResultSet rs = lock.executeQuery();
            if (!rs.next()) {
                c.rollback();
                throw new HttpException(404, "Réclamation introuvable");
            }
            String statutActuel = rs.getString("statut");
            int noteId = rs.getInt("note_id");
            rs.close(); lock.close();

            if (!"ouverte".equals(statutActuel)) {
                c.rollback();
                throw new HttpException(409, "Cette réclamation a déjà été traitée");
            }

            // Mettre à jour la réclamation
            PreparedStatement upd = c.prepareStatement(
                "UPDATE reclamation SET statut = ?, reponse = ? WHERE id = ?");
            upd.setString(1, statut);
            upd.setString(2, reponse);
            upd.setInt(3, id);
            upd.executeUpdate();
            upd.close();

            // Mettre à jour la note si acceptée avec nouvelle valeur
            if ("acceptee".equals(statut) && nouvelleValeur != null) {
                PreparedStatement updNote = c.prepareStatement(
                    "UPDATE note SET valeur = ? WHERE id = ?");
                updNote.setBigDecimal(1, new java.math.BigDecimal(nouvelleValeur)
                    .setScale(2, java.math.RoundingMode.HALF_UP));
                updNote.setInt(2, noteId);
                updNote.executeUpdate();
                updNote.close();
            }

            c.commit();

            // Lire le résultat final
            PreparedStatement sel = c.prepareStatement(
                "SELECT r.id, r.statut, r.reponse, r.note_id, n.valeur AS valeurNote "
              + "FROM reclamation r JOIN note n ON n.id = r.note_id WHERE r.id = ?");
            sel.setInt(1, id);
            ResultSet res = sel.executeQuery();
            res.next();
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("id", res.getInt("id"));
            result.put("statut", res.getString("statut"));
            result.put("reponse", res.getString("reponse"));
            result.put("noteId", res.getInt("note_id"));
            result.put("valeurNote", res.getBigDecimal("valeurNote"));
            res.close(); sel.close();
            return result;

        } catch (SQLException e) {
            c.rollback();
            throw e;
        } finally {
            c.setAutoCommit(true);
            c.close();
        }
    }
}
