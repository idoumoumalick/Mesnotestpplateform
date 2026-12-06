package mr.fst.mesnotes;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;

@WebServlet("/releve")
public class ReleveServlet extends HttpServlet {

    private final NoteDao dao = new NoteDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        int etudiantId;
        try {
            etudiantId = Integer.parseInt(req.getParameter("etudiant"));
        } catch (NumberFormatException | NullPointerException e) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST, "etudiant doit être un entier");
            return;
        }
        afficher(req, resp, etudiantId);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");

        int etudiantId;
        int matiereId;
        double valeur;
        String commentaire = req.getParameter("commentaire");
        if (commentaire == null) commentaire = "";

        try {
            etudiantId = Integer.parseInt(req.getParameter("etudiant"));
            matiereId  = Integer.parseInt(req.getParameter("matiereId"));
            valeur     = Double.parseDouble(req.getParameter("valeur"));
        } catch (NumberFormatException | NullPointerException e) {
            erreur(req, resp, "etudiant, matiereId et valeur doivent être numériques", null);
            return;
        }

        if (matiereId < 1 || matiereId > 5) {
            erreur(req, resp, "matiereId doit être entre 1 et 5", etudiantId);
            return;
        }
        if (valeur < 0 || valeur > 20) {
            erreur(req, resp, "valeur doit être entre 0 et 20", etudiantId);
            return;
        }
        if (commentaire.length() > 500) {
            erreur(req, resp, "commentaire limité à 500 caractères", etudiantId);
            return;
        }

        try {
            dao.ajouter(etudiantId, matiereId, valeur, commentaire);
        } catch (SQLException e) {
            erreur(req, resp, "Erreur base de données", etudiantId);
            return;
        }

        // Post/Redirect/Get
        resp.sendRedirect("releve?etudiant=" + etudiantId);
    }

    private void afficher(HttpServletRequest req, HttpServletResponse resp, int etudiantId)
            throws ServletException, IOException {
        try {
            req.setAttribute("etudiant", etudiantId);
            req.setAttribute("notes", dao.parEtudiant(etudiantId));
        } catch (SQLException e) {
            resp.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            return;
        }
        req.getRequestDispatcher("/WEB-INF/releve.jsp").forward(req, resp);
    }

    private void erreur(HttpServletRequest req, HttpServletResponse resp,
                        String message, Integer etudiantId)
            throws ServletException, IOException {
        resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        req.setAttribute("erreur", message);
        if (etudiantId != null) {
            afficher(req, resp, etudiantId);
        } else {
            req.getRequestDispatcher("/WEB-INF/releve.jsp").forward(req, resp);
        }
    }
}