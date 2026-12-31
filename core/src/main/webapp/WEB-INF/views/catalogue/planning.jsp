<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="uc" tagdir="/WEB-INF/tags" %>
<uc:layout titleKey="planning.title">
    <div class="page-heading"><h1><fmt:message key="planning.title"/></h1>
        <a href="${pageContext.request.contextPath}/catalogue"><fmt:message key="catalogue.title"/></a></div>
    <c:if test="${not empty flash}"><p class="alert alert-success" role="status"><fmt:message key="${flash}"/></p></c:if>
    <c:if test="${not empty errors}"><div class="alert alert-error" role="alert"><ul>
        <c:forEach var="error" items="${errors}"><li><fmt:message key="${error}"/></li></c:forEach></ul></div></c:if>

    <form class="search-form" method="get" action="${pageContext.request.contextPath}/planning">
        <label><fmt:message key="planning.field.groupeId"/>
            <input type="number" name="groupeId" value="${groupeId}" required></label>
        <button type="submit"><fmt:message key="students.search.submit"/></button>
    </form>

    <c:choose><c:when test="${empty seances}"><p class="empty-state"><fmt:message key="planning.empty"/></p></c:when>
    <c:otherwise><table class="data-table"><thead><tr>
        <th><fmt:message key="planning.field.module"/></th><th><fmt:message key="dossier.field.type"/></th>
        <th><fmt:message key="planning.field.salle"/></th><th><fmt:message key="catalogue.field.debut"/></th>
        <th><fmt:message key="catalogue.field.fin"/></th></tr></thead><tbody>
        <c:forEach var="seance" items="${seances}"><tr>
            <td><c:out value="${seance.moduleCode}"/></td>
            <td><fmt:message key="planning.seance.${seance.type}"/></td>
            <td><c:out value="${seance.salleCode}"/></td>
            <td><c:out value="${seance.dateDebut}"/></td><td><c:out value="${seance.dateFin}"/></td></tr></c:forEach>
        </tbody></table></c:otherwise></c:choose>

    <c:if test="${canWrite}">
        <h2><fmt:message key="planning.seance.add"/></h2>
        <form class="entity-form" method="post" action="${pageContext.request.contextPath}/planning/seance">
            <uc:csrf-field/>
            <label><fmt:message key="planning.field.moduleId"/> *<input type="number" name="moduleId" required></label>
            <label><fmt:message key="planning.field.enseignantId"/> *<input type="number" name="enseignantId" required></label>
            <label><fmt:message key="planning.field.groupeId"/> *<input type="number" name="groupeId" value="${groupeId}" required></label>
            <label><fmt:message key="planning.field.salle"/> *<select name="salleId" required>
                <c:forEach var="salle" items="${salles}"><option value="${salle.key}"><c:out value="${salle.value}"/></option></c:forEach>
            </select></label>
            <label><fmt:message key="dossier.field.type"/> *<select name="type" required>
                <c:forEach var="type" items="${typesSeance}"><option value="${type}"><fmt:message key="planning.seance.${type}"/></option></c:forEach>
            </select></label>
            <label><fmt:message key="catalogue.field.debut"/> *<input type="datetime-local" name="dateDebut" required></label>
            <label><fmt:message key="catalogue.field.fin"/> *<input type="datetime-local" name="dateFin" required></label>
            <div class="actions"><button type="submit" class="button"><fmt:message key="planning.seance.add"/></button></div>
        </form>
    </c:if>
</uc:layout>
