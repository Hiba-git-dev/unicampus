<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="uc" tagdir="/WEB-INF/tags" %>
<uc:layout titleKey="examens.title">
    <h1><fmt:message key="examens.title"/></h1>
    <c:if test="${not empty flash}"><p class="alert alert-success" role="status"><fmt:message key="${flash}"/></p></c:if>
    <c:if test="${not empty errors}"><div class="alert alert-error" role="alert"><ul>
        <c:forEach var="error" items="${errors}"><li><fmt:message key="${error}"/></li></c:forEach></ul></div></c:if>
    <form class="search-form" method="get" action="${pageContext.request.contextPath}/examens">
        <label><fmt:message key="planning.field.moduleId"/>
            <input type="number" name="moduleId" value="${moduleId}" required></label>
        <button type="submit"><fmt:message key="students.search.submit"/></button>
    </form>
    <c:choose><c:when test="${empty examens}"><p class="empty-state"><fmt:message key="examens.empty"/></p></c:when>
    <c:otherwise><table class="data-table"><thead><tr>
        <th><fmt:message key="planning.field.module"/></th><th><fmt:message key="examens.field.session"/></th>
        <th><fmt:message key="planning.field.salle"/></th><th><fmt:message key="catalogue.field.debut"/></th>
        <th><fmt:message key="catalogue.field.fin"/></th></tr></thead><tbody>
        <c:forEach var="examen" items="${examens}"><tr>
            <td><c:out value="${examen.moduleCode}"/></td>
            <td><fmt:message key="examens.session.${examen.session}"/></td>
            <td><c:out value="${examen.salleCode}"/></td>
            <td><c:out value="${examen.dateDebut}"/></td><td><c:out value="${examen.dateFin}"/></td></tr></c:forEach>
        </tbody></table></c:otherwise></c:choose>
    <c:if test="${canWrite}">
        <h2><fmt:message key="examens.planifier"/></h2>
        <form class="entity-form" method="post" action="${pageContext.request.contextPath}/examens/planifier">
            <uc:csrf-field/>
            <label><fmt:message key="planning.field.moduleId"/> *<input type="number" name="moduleId" value="${moduleId}" required></label>
            <label><fmt:message key="examens.field.session"/> *<select name="session" required>
                <c:forEach var="session" items="${sessions}"><option value="${session}"><fmt:message key="examens.session.${session}"/></option></c:forEach>
            </select></label>
            <label><fmt:message key="planning.field.salle"/> *<select name="salleId" required>
                <c:forEach var="salle" items="${salles}"><option value="${salle.key}"><c:out value="${salle.value}"/></option></c:forEach>
            </select></label>
            <label><fmt:message key="examens.field.surveillantId"/> *<input type="number" name="surveillantId" required></label>
            <label><fmt:message key="catalogue.field.debut"/> *<input type="datetime-local" name="dateDebut" required></label>
            <label><fmt:message key="catalogue.field.fin"/> *<input type="datetime-local" name="dateFin" required></label>
            <div class="actions"><button type="submit" class="button"><fmt:message key="examens.planifier"/></button></div>
        </form>
    </c:if>
</uc:layout>
