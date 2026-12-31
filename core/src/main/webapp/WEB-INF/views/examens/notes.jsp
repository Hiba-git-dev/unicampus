<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="uc" tagdir="/WEB-INF/tags" %>
<uc:layout titleKey="notes.title">
    <div class="page-heading">
        <h1><fmt:message key="notes.title"/> — <c:out value="${etudiant.nom}"/> <c:out value="${etudiant.prenom}"/></h1>
        <a href="${pageContext.request.contextPath}/etudiants/detail?id=${etudiant.id}">
            <fmt:message key="dossier.backToStudent"/></a>
    </div>
    <c:if test="${not empty flash}"><p class="alert alert-success" role="status"><fmt:message key="${flash}"/></p></c:if>
    <c:if test="${not empty errors}"><div class="alert alert-error" role="alert"><ul>
        <c:forEach var="error" items="${errors}"><li><fmt:message key="${error}"/></li></c:forEach></ul></div></c:if>
    <form class="search-form" method="get" action="${pageContext.request.contextPath}/notes">
        <input type="hidden" name="etudiantId" value="${etudiant.id}">
        <label><fmt:message key="notes.field.semestreId"/>
            <input type="number" name="semestreId" value="${semestreId}" required></label>
        <button type="submit"><fmt:message key="students.search.submit"/></button>
    </form>
    <c:choose><c:when test="${empty notes}"><p class="empty-state"><fmt:message key="notes.empty"/></p></c:when>
    <c:otherwise><table class="data-table"><thead><tr>
        <th><fmt:message key="planning.field.module"/></th><th><fmt:message key="examens.field.session"/></th>
        <th><fmt:message key="notes.field.valeur"/></th><th><fmt:message key="inscriptions.field.validation"/></th>
        </tr></thead><tbody>
        <c:forEach var="note" items="${notes}"><tr>
            <td><c:out value="${note.moduleCode}"/></td>
            <td><fmt:message key="examens.session.${note.session}"/></td>
            <td><c:out value="${note.valeur}"/>/20</td>
            <td><c:choose><c:when test="${note.validee}"><fmt:message key="notes.validee"/></c:when>
                <c:otherwise><fmt:message key="notes.nonValidee"/></c:otherwise></c:choose></td></tr></c:forEach>
        </tbody></table></c:otherwise></c:choose>

    <c:if test="${not empty deliberation}">
        <h2><fmt:message key="notes.deliberation"/></h2>
        <p><fmt:message key="notes.field.moyenne"/> : <c:out value="${deliberation.moyenneGenerale}"/>/20 —
           <fmt:message key="notes.decision.${deliberation.decision}"/></p>
        <table class="data-table"><thead><tr>
            <th><fmt:message key="planning.field.module"/></th><th><fmt:message key="dossier.field.intitule"/></th>
            <th><fmt:message key="notes.field.valeur"/></th><th><fmt:message key="dossier.field.credits"/></th>
            <th><fmt:message key="notes.field.decision"/></th></tr></thead><tbody>
            <c:forEach var="detail" items="${deliberation.detailsModules}"><tr>
                <td><c:out value="${detail.moduleCode}"/></td><td><c:out value="${detail.intitule}"/></td>
                <td><c:out value="${detail.noteRetenue}"/>/20</td><td><c:out value="${detail.creditsEcts}"/></td>
                <td><fmt:message key="notes.decision.${detail.decision}"/></td></tr></c:forEach>
            </tbody></table>
    </c:if>

    <div class="actions">
        <a class="button" href="${pageContext.request.contextPath}/notes/attestation?etudiantId=${etudiant.id}">
            <fmt:message key="notes.attestation"/></a>
        <c:if test="${not empty semestreId}">
            <a class="button" href="${pageContext.request.contextPath}/notes/releve?etudiantId=${etudiant.id}&amp;semestreId=${semestreId}">
                <fmt:message key="notes.releve"/></a>
        </c:if>
    </div>

    <c:if test="${canWrite}">
        <h2><fmt:message key="notes.saisir"/></h2>
        <form class="entity-form" method="post" action="${pageContext.request.contextPath}/notes/saisir">
            <uc:csrf-field/>
            <input type="hidden" name="etudiantId" value="${etudiant.id}">
            <input type="hidden" name="semestreId" value="${semestreId}">
            <label><fmt:message key="planning.field.moduleId"/> *<input type="number" name="moduleId" required></label>
            <label><fmt:message key="examens.field.session"/> *<select name="session" required>
                <c:forEach var="session" items="${sessions}"><option value="${session}"><fmt:message key="examens.session.${session}"/></option></c:forEach>
            </select></label>
            <label><fmt:message key="notes.field.valeur"/> *<input type="number" step="0.25" min="0" max="20" name="valeur" required></label>
            <label><fmt:message key="planning.field.enseignantId"/><input type="number" name="enseignantId"></label>
            <div class="actions"><button type="submit" class="button"><fmt:message key="notes.saisir"/></button></div>
        </form>
    </c:if>
    <c:if test="${canDeliberate}">
        <form method="post" action="${pageContext.request.contextPath}/notes/deliberer">
            <uc:csrf-field/>
            <input type="hidden" name="etudiantId" value="${etudiant.id}">
            <input type="hidden" name="semestreId" value="${semestreId}">
            <button type="submit" class="button"><fmt:message key="notes.deliberer"/></button>
        </form>
    </c:if>
</uc:layout>
