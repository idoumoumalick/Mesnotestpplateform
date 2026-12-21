<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="fr">
<head>
    <meta charset="UTF-8">
    <title>Mes réclamations — étudiant <c:out value="${etudiant}"/></title>
    <link rel="stylesheet" href="/style.css">
</head>
<body>
    <h1>Mes réclamations</h1>

    <c:if test="${not empty erreur}">
        <p class="erreur"><c:out value="${erreur}"/></p>
    </c:if>

    <h2>Déposer une réclamation</h2>
    <form method="post" action="mes-reclamations">
        <input type="hidden" name="etudiant" value="<c:out value='${etudiant}'/>">

        <label for="noteId">Note concernée</label>
        <select id="noteId" name="noteId" required>
            <option value="">-- choisir --</option>
            <c:forEach var="n" items="${notes}">
                <option value="<c:out value='${n.id}'/>">
                    Note #<c:out value="${n.id}"/> — <c:out value="${n.valeur}"/>/20
                </option>
            </c:forEach>
        </select>

        <label for="motif">Motif (10 à 500 caractères)</label>
        <textarea id="motif" name="motif" minlength="10" maxlength="500" required><c:out value="${motifSaisi}"/></textarea>

        <button type="submit">Déposer</button>
    </form>

    <h2>Mes réclamations en cours</h2>
    <c:choose>
        <c:when test="${empty reclamations}">
            <p>Aucune réclamation.</p>
        </c:when>
        <c:otherwise>
            <table>
                <thead>
                    <tr>
                        <th>Note</th>
                        <th>Motif</th>
                        <th>Statut</th>
                        <th>Réponse</th>
                        <th>Date</th>
                    </tr>
                </thead>
                <tbody>
                    <c:forEach var="r" items="${reclamations}">
                        <tr>
                            <td><c:out value="${r.noteId}"/></td>
                            <td><c:out value="${r.motif}"/></td>
                            <td><c:out value="${r.statut}"/></td>
                            <td><c:out value="${r.reponse}"/></td>
                            <td><c:out value="${r.deposeeLe}"/></td>
                        </tr>
                    </c:forEach>
                </tbody>
            </table>
        </c:otherwise>
    </c:choose>
</body>
</html>
