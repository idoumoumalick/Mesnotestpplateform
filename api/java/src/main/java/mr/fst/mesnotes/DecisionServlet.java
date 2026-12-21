package mr.fst.mesnotes;

import com.google.gson.*;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.sql.SQLException;
import java.util.*;

@WebServlet("/api/decisions/*")
public class DecisionServlet extends HttpServlet {

    private final DecisionDao dao = new DecisionDao();
    private final Gson gson = new Gson();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json;charset=UTF-8");
        try {
            resp.getWriter().write(gson.toJson(dao.aTraiter()));
        } catch (SQLException e) {
            erreur(resp, 500, "Erreur base de données", null);
        }
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json;charset=UTF-8");

        String path = req.getPathInfo();
        if (path == null || path.equals("/")) {
            erreur(resp, 400, "id manquant", List.of("id"));
            return;
        }
        int id;
        try { id = Integer.parseInt(path.substring(1)); }
        catch (NumberFormatException e) {
            erreur(resp, 400, "id doit être un entier", List.of("id"));
            return;
        }

        JsonObject body;
        try {
            body = JsonParser.parseReader(req.getReader()).getAsJsonObject();
        } catch (Exception e) {
            erreur(resp, 400, "JSON mal formé", null);
            return;
        }

        List<String> champs = new ArrayList<>();
 
        // statut
 main
        String statut = null;
        if (!body.has("statut") || body.get("statut").isJsonNull()) {
            champs.add("statut");
        } else {
            statut = body.get("statut").getAsString();
            if (!"acceptee".equals(statut) && !"refusee".equals(statut)) champs.add("statut");
        }


        // reponse


        String reponse = null;
        if (!body.has("reponse") || body.get("reponse").isJsonNull()) {
            champs.add("reponse");
        } else {
            reponse = body.get("reponse").getAsString();
            if (reponse.isEmpty() || reponse.length() > 500) champs.add("reponse");
        }


        // nouvelleValeur (facultative)
        Double nouvelleValeur = null;
        if (body.has("nouvelleValeur") && !body.get("nouvelleValeur").isJsonNull()) {
            if (!body.get("nouvelleValeur").getAsJsonPrimitive().isNumber()) {
                champs.add("nouvelleValeur");
            } else {
                nouvelleValeur = body.get("nouvelleValeur").getAsDouble();
                if (nouvelleValeur < 0 || nouvelleValeur > 20) champs.add("nouvelleValeur");

                // nouvelleValeur seulement pour acceptee


                if (statut != null && !"acceptee".equals(statut)) champs.add("nouvelleValeur");
            }
        }

        if (!champs.isEmpty()) {
            erreur(resp, 400, "Champs invalides ou manquants", champs);
            return;
        }

        try {
            Map<String, Object> result = dao.decider(id, statut, reponse, nouvelleValeur);
            resp.getWriter().write(gson.toJson(result));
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
