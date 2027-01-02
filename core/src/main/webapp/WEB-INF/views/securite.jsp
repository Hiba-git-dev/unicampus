<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="uc" tagdir="/WEB-INF/tags" %>
<uc:layout titleKey="e4.title">
    <c:if test="${erreurSaisie}"><p class="alert alert-error" role="alert"><fmt:message key="e4.error"/></p></c:if>
    <c:if test="${param.ok eq '1' and not erreurSaisie}"><p class="alert alert-success"><fmt:message key="e4.saved"/></p></c:if>
    <c:choose>
        <c:when test="${pageContext.request.isUserInRole('ENSEIGNANT')}">
            <h1><fmt:message key="e4.delegate"/></h1>
            <form class="entity-form" method="post" action="${pageContext.request.contextPath}/delegations">
                <uc:csrf-field/>
                <label><fmt:message key="planning.field.moduleId"/><input type="number" name="moduleId" min="1" required></label>
                <label><fmt:message key="e4.colleague"/><input type="number" name="delegueId" min="1" required></label>
                <label><fmt:message key="e4.start"/><input type="date" name="debut" min="${debut}" value="${debut}" required></label>
                <label><fmt:message key="e4.days"/><input type="number" name="jours" min="1" max="30" value="1" required></label>
                <button type="submit" class="button"><fmt:message key="e4.delegate"/></button>
            </form>
        </c:when>
        <c:otherwise>
            <h1><fmt:message key="e4.title"/></h1>
            <a href="http://localhost:8180/admin/unicampus/console/"><fmt:message key="nav.accounts"/> · Keycloak</a>
            <div class="cards">
                <c:forEach var="type" items="site,filiere">
                    <section class="card">
                        <h2><fmt:message key="e4.${type}"/></h2>
                        <form class="entity-form" method="post" action="${pageContext.request.contextPath}/administration">
                            <uc:csrf-field/>
                            <input type="hidden" name="type" value="${type}">
                            <select name="id" aria-label="ID">
                                <option value=""><fmt:message key="e4.create"/></option>
                                <c:forEach var="s" items="${type eq 'site' ? sites : filieres}">
                                    <option value="${s.id()}"><c:out value="${s.code()}"/> · <c:out value="${s.nom()}"/></option>
                                </c:forEach>
                            </select>
                            <c:if test="${type eq 'filiere'}">
                                <label><fmt:message key="e4.site"/>
                                    <select name="etablissementId" required>
                                        <c:forEach var="s" items="${sites}"><option value="${s.id()}"><c:out value="${s.nom()}"/></option></c:forEach>
                                    </select>
                                </label>
                            </c:if>
                            <label><fmt:message key="e4.code"/><input name="code" maxlength="32" required></label>
                            <label><fmt:message key="e4.name"/><input name="nom" maxlength="150" required></label>
                            <button type="submit"><fmt:message key="e4.save"/></button>
                        </form>
                    </section>
                </c:forEach>
            </div>
            <h2><fmt:message key="e4.audit"/></h2>
            <form class="search-form" method="get" action="${pageContext.request.contextPath}/administration">
                <label><fmt:message key="e4.actor"/><input name="acteur" value="<c:out value='${param.acteur}'/>"></label>
                <label><fmt:message key="e4.action"/><input name="action" value="<c:out value='${param.action}'/>"></label>
                <label><fmt:message key="e4.result"/><input name="resultat" value="<c:out value='${param.resultat}'/>"></label>
                <button><fmt:message key="e4.filter"/></button>
                <button formaction="${pageContext.request.contextPath}/administration/export"><fmt:message key="e4.export"/></button>
                <c:if test="${not empty avant}"><button name="avant" value="${avant}"><fmt:message key="e4.next"/></button></c:if>
            </form>
            <table class="data-table">
                <thead><tr><c:forEach var="cle" items="date,actor,action,target,result,ip">
                    <th><fmt:message key="e4.${cle}"/></th>
                </c:forEach></tr></thead>
                <tbody><c:forEach var="l" items="${lignes}"><tr>
                    <td><c:out value="${l.date()}"/></td><td><c:out value="${l.acteur()}"/></td>
                    <td><c:out value="${l.action()}"/></td><td><c:out value="${l.cible()}"/></td>
                    <td><c:out value="${l.resultat()}"/></td><td><c:out value="${l.ip()}"/></td>
                </tr></c:forEach></tbody>
            </table>
        </c:otherwise>
    </c:choose>
</uc:layout>
