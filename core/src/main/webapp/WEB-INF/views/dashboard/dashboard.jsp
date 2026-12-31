<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="uc" tagdir="/WEB-INF/tags" %>
<uc:layout titleKey="dashboard.title">
    <h1><fmt:message key="dashboard.title"/></h1>
    <form class="search-form" method="get" action="${pageContext.request.contextPath}/dashboard">
        <label><fmt:message key="dashboard.field.etablissementId"/>
            <input type="number" name="etablissementId" value="${filtres.etablissementId}"></label>
        <label><fmt:message key="dashboard.field.filiereId"/>
            <input type="number" name="filiereId" value="${filtres.filiereId}"></label>
        <label><fmt:message key="notes.field.semestreId"/>
            <input type="number" name="semestreId" value="${filtres.semestreId}"></label>
        <label><fmt:message key="dashboard.field.debut"/>
            <input type="date" name="debut" value="${filtres.debut}"></label>
        <label><fmt:message key="dashboard.field.fin"/>
            <input type="date" name="fin" value="${filtres.fin}"></label>
        <button type="submit"><fmt:message key="dashboard.filtrer"/></button>
    </form>
    <c:if test="${voirNotes}">
        <h2><fmt:message key="dashboard.tauxModule"/></h2>
        <c:forEach var="taux" items="${indicateurs.tauxParModule}">
            <div class="barre-ligne">
                <span><c:out value="${taux.moduleCode}"/></span>
                <div class="barre"><div class="barre-remplie" style="width:${taux.taux}%"></div></div>
                <strong><c:out value="${taux.taux}"/> %</strong>
            </div>
        </c:forEach>
    </c:if>
    <h2><fmt:message key="dashboard.occupationSalles"/></h2>
    <ul>
        <c:forEach var="salle" items="${indicateurs.occupationSalles}">
            <li><c:out value="${salle.salleCode}"/> : <c:out value="${salle.seances}"/></li>
        </c:forEach>
    </ul>
    <h2><fmt:message key="dashboard.absenteisme"/></h2>
    <p><fmt:message key="dashboard.absences"/> : <c:out value="${indicateurs.absences}"/></p>
    <p><fmt:message key="dashboard.absencesJustifiees"/> : <c:out value="${indicateurs.absencesJustifiees}"/></p>
    <h2><fmt:message key="dashboard.microservices"/></h2>
    <p class="empty-state"><fmt:message key="dashboard.microservices.attente"/></p>
    <p>
        <a href="${pageContext.request.contextPath}/dashboard/export?format=csv"><fmt:message key="dashboard.exportExcel"/></a>
        <a href="${pageContext.request.contextPath}/dashboard/export?format=pdf"><fmt:message key="dashboard.exportPdf"/></a>
    </p>
</uc:layout>
