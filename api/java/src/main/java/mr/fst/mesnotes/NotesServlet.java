package mr.fst.mesnotes;

import com.google.gson.Gson;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

@WebServlet("/api/notes")
public class NotesServlet extends HttpServlet {

    private final NoteDao dao = new NoteDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json;charset=UTF-8");

        int etudiantId;
        try {
            etudiantId = Integer.parseInt(req.getParameter("etudiant"));
        } catch (NumberFormatException | NullPointerException e) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().write("{\"message\":\"etudiant doit être un entier\"}");
            return;
        }

        try {
            List<Map<String, Object>> notes = dao.parEtudiant(etudiantId);
            resp.getWriter().write(new Gson().toJson(notes));
        } catch (SQLException e) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            resp.getWriter().write("{\"message\":\"Erreur base de données\"}");
        }
    }
}