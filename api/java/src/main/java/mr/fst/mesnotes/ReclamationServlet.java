package mr.fst.mesnotes;

import com.google.gson.*;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.sql.SQLException;
import java.util.*;

@WebServlet("/api/reclamations/*")
public class ReclamationServlet extends HttpServlet {

    private final DepotDao dao = new DepotDao();
    private final Gson gson = new Gson();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json;charset=UTF-8");
        String path = req.getPathInfo();

        try {
            if (path == null || path.equals("/")) {
                // GET /api/reclamations?etudiant=3
                String p = req.getParameter("etudiant");
                if (p == null) {
                    erreur(resp, 400, "etudiant est requis", List.of("etudiant"));
                    return;
                }
                int etudiantId;
                try { etudiantId = Integer.parseInt(p); }
                catch (NumberFormatException e) {
                    erreur(resp, 400, "etudiant doit être un entier", List.of("etudiant"));
                    return;
                }
                resp.getWriter().write(gson.toJson(dao.parEtudiant(etudiantId)));
            } else {
                // GET /api/reclamations/{id}
                int id;
                try { id = Integer.parseInt(path.substring(1)); }
                catch (NumberFormatException e) {
                    erreur(resp, 400, "id doit être un entier", List.of("id"));
                    return;
                }
                Map<String, Object> r = dao.trouver(id);
                if (r == null) { erreur(resp, 404, "Réclamation introuvable", null); return; }
                resp.getWriter().write(gson.toJson(r));
            }
        } catch (SQLException e) {
            erreur(resp, 500, "Erreur base de données", null);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json;charset=UTF-8");

        JsonObject body;
        try {
            body = JsonParser.parseReader(req.getReader()).getAsJsonObject();
        } catch (Exception e) {
            erreur(resp, 400, "JSON mal formé", null);
            return;
        }

        List<String> champs = new ArrayList<>();

        // Validation etudiantId
        if (!body.has("etudiantId") || !body.get("etudiantId").isJsonPrimitive()
                || !body.get("etudiantId").getAsJsonPrimitive().isNumber()) {
            champs.add("etudiantId");
        }
        // Validation noteId
        if (!body.has("noteId") || !body.get("noteId").isJsonPrimitive()
                || !body.get("noteId").getAsJsonPrimitive().isNumber()) {
            champs.add("noteId");
        }
        // Validation motif
        String motif = null;
        if (!body.has("motif") || body.get("motif").isJsonNull()) {
            champs.add("motif");
        } else {
            motif = body.get("motif").getAsString();
            if (motif.length() < 10 || motif.length() > 500) champs.add("motif");
        }

        if (!champs.isEmpty()) {
            erreur(resp, 400, "Champs invalides ou manquants", champs);
            return;
        }

        int etudiantId = body.get("etudiantId").getAsInt();
        int noteId = body.get("noteId").getAsInt();

        try {
            int id = dao.deposer(etudiantId, noteId, motif);
            resp.setStatus(201);
            resp.setHeader("Location", "/api/reclamations/" + id);
            Map<String, Object> r = dao.trouver(id);
            resp.getWriter().write(gson.toJson(r));
        } catch (HttpException e) {
            erreur(resp, e.getCode(), e.getMessage(), null);
        } catch (SQLException e) {
            erreur(resp, 500, "Erreur base de données", null);
        }
    }

    private void erreur(HttpServletResponse resp, int code, String message, List<String> champs)
            throws IOException {
        resp.setStatus(code);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("erreur", code);
        m.put("message", message);
        if (champs != null && !champs.isEmpty()) m.put("champs", champs);
        resp.getWriter().write(gson.toJson(m));
    }
}
