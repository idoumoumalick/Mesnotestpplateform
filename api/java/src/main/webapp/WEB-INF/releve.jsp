<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="fr">
<head>
    <meta charset="UTF-8">
    <title>Relevé de l'étudiant ${etudiant}</title>
</head>
<body>
    <h1>Relevé de l'étudiant ${etudiant}</h1>

    <c:if test="${not empty erreur}">
        <p style="color:red"><strong>Erreur :</strong> ${erreur}</p>
    </c:if>

    <table border="1" cellpadding="6">
        <thead>
            <tr><th>Matière</th><th>Note</th><th>Commentaire</th></tr>
        </thead>
        <tbody>
            <c:forEach var="n" items="${notes}">
                <tr>
                    <td>${n.matiereId}</td>
                    <td>${n.valeur}/20</td>
                    <td><c:out value="${n.commentaire}"/></td>
                </tr>
            </c:forEach>
        </tbody>
    </table>

    <h2>Ajouter une note</h2>
    <form method="post" action="releve">
        <input type="hidden" name="etudiant" value="${etudiant}">

        <label for="matiereId">Matière</label>
        <input id="matiereId" name="matiereId" type="number" min="1" max="5" required>

        <label for="valeur">Note (/20)</label>
        <input id="valeur" name="valeur" type="number" min="0" max="20" step="0.01" required>

        <label for="commentaire">Commentaire</label>
        <textarea id="commentaire" name="commentaire" maxlength="500"></textarea>

        <button type="submit">Publier</button>
    </form>
</body>
</html>