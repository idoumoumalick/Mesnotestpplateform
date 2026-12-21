package mr.fst.mesnotes;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.sql.SQLException;

@WebServlet("/mes-reclamations")
public class MesReclamationsServlet extends HttpServlet {

    private final NoteDao noteDao = new NoteDao();
    private final DepotDao depotDao = new DepotDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        int etudiantId;
        try {
            etudiantId = Integer.parseInt(req.getParameter("etudiant"));
        } catch (NumberFormatException | NullPointerException e) {
            resp.sendError(400, "etudiant doit être un entier");
            return;
        }
        afficher(req, resp, etudiantId, null, null);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");

        int etudiantId;
        try {
            etudiantId = Integer.parseInt(req.getParameter("etudiant"));
        } catch (NumberFormatException | NullPointerException e) {
            resp.sendError(400, "etudiant doit être un entier");
            return;
        }

        int noteId;
        try {
            noteId = Integer.parseInt(req.getParameter("noteId"));
        } catch (NumberFormatException | NullPointerException e) {
            afficher(req, resp, etudiantId, "noteId invalide", req.getParameter("motif"));
            return;
        }

        String motif = req.getParameter("motif");
        if (motif == null || motif.length() < 10 || motif.length() > 500) {
            resp.setStatus(400);
            afficher(req, resp, etudiantId, "Le motif doit contenir entre 10 et 500 caractères", motif);
            return;
        }

        try {
            depotDao.deposer(etudiantId, noteId, motif);
            resp.sendRedirect("mes-reclamations?etudiant=" + etudiantId);
        } catch (HttpException e) {
            resp.setStatus(e.getCode());
            afficher(req, resp, etudiantId, e.getMessage(), motif);
        } catch (SQLException e) {
            resp.setStatus(500);
            afficher(req, resp, etudiantId, "Erreur base de données", motif);
        }
    }

    private void afficher(HttpServletRequest req, HttpServletResponse resp,
                          int etudiantId, String erreur, String motifSaisi)
            throws ServletException, IOException {
        try {
            req.setAttribute("etudiant", etudiantId);
            req.setAttribute("notes", noteDao.parEtudiant(etudiantId));
            req.setAttribute("reclamations", depotDao.parEtudiant(etudiantId));
            req.setAttribute("erreur", erreur);
            req.setAttribute("motifSaisi", motifSaisi);
        } catch (SQLException e) {
            resp.sendError(500);
            return;
        }
        req.getRequestDispatcher("/WEB-INF/mes-reclamations.jsp").forward(req, resp);
    }
}
