package mr.fst.mesnotes;

import com.google.gson.Gson;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@WebServlet("/api/matieres")
public class MatieresServlet extends HttpServlet {

    private int compteur = 0;

    @Override
    public void init() throws ServletException {
        System.out.println("[MatieresServlet] init()");
    }

    @Override
    public void destroy() {
        System.out.println("[MatieresServlet] destroy()");
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        compteur++;
        System.out.println("[MatieresServlet] requête n°" + compteur);

        resp.setContentType("application/json;charset=UTF-8");

        List<Map<String, Object>> liste = new ArrayList<>();

        String sql = "SELECT id, intitule, coefficient FROM matiere ORDER BY id";

        try (Connection c = Base.connexion();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", rs.getInt("id"));
                m.put("intitule", rs.getString("intitule"));
                m.put("coefficient", rs.getInt("coefficient"));
                liste.add(m);
            }

        } catch (SQLException e) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            resp.getWriter().write("{\"message\":\"Erreur base de données\"}");
            return;
        }

        PrintWriter out = resp.getWriter();
        out.write(new Gson().toJson(liste));
    }
}