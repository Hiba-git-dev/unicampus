<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="uc" tagdir="/WEB-INF/tags" %>
<uc:layout titleKey="students.title">
    <div class="page-heading">
        <h1><fmt:message key="students.title"/></h1>
        <c:if test="${canWrite}">
            <a class="button" href="${pageContext.request.contextPath}/etudiants/nouveau">
                <fmt:message key="students.new"/>
            </a>
        </c:if>
    </div>

    <c:if test="${not empty flash}">
        <p class="alert alert-success" role="status"><fmt:message key="${flash}"/></p>
    </c:if>

    <form class="search-form" method="get" action="${pageContext.request.contextPath}/etudiants">
        <label>
            <fmt:message key="students.search.nom"/>
            <input type="text" name="nom" value="<c:out value='${criteria.nom}'/>">
        </label>
        <label>
            <fmt:message key="students.field.cne"/>
            <input type="text" name="cne" value="<c:out value='${criteria.cne}'/>">
        </label>
        <label>
            <fmt:message key="students.field.filiere"/>
            <select name="filiereId">
                <option value=""><fmt:message key="students.search.all"/></option>
                <c:forEach var="filiere" items="${filieres}">
                    <option value="${filiere.key}" ${criteria.filiereId == filiere.key ? 'selected' : ''}>
                        <c:out value="${filiere.value}"/>
                    </option>
                </c:forEach>
            </select>
        </label>
        <label>
            <fmt:message key="students.search.promotion"/>
            <input type="text" name="promotion" value="<c:out value='${criteria.promotion}'/>">
        </label>
        <label>
            <fmt:message key="students.field.statut"/>
            <select name="statut">
                <option value=""><fmt:message key="students.search.all"/></option>
                <c:forEach var="statut" items="${statuts}">
                    <option value="${statut}" ${criteria.statut == statut ? 'selected' : ''}>
                        <fmt:message key="students.statut.${statut}"/>
                    </option>
                </c:forEach>
            </select>
        </label>
        <button type="submit"><fmt:message key="students.search.submit"/></button>
        <a href="${pageContext.request.contextPath}/etudiants"><fmt:message key="students.search.reset"/></a>
    </form>

    <p>
        <fmt:message key="students.results">
            <fmt:param value="${page.totalElements}"/>
        </fmt:message>
    </p>

    <c:choose>
        <c:when test="${empty page.items}">
            <p class="empty-state"><fmt:message key="students.empty"/></p>
        </c:when>
        <c:otherwise>
            <table class="data-table">
                <thead>
                <tr>
                    <th><fmt:message key="students.field.nom"/></th>
                    <th><fmt:message key="students.field.cne"/></th>
                    <th><fmt:message key="students.field.filiere"/></th>
                    <th><fmt:message key="students.field.email"/></th>
                    <th><fmt:message key="students.field.statut"/></th>
                    <th></th>
                </tr>
                </thead>
                <tbody>
                <c:forEach var="etudiant" items="${page.items}">
                    <tr>
                        <td><c:out value="${etudiant.nom}"/> <c:out value="${etudiant.prenom}"/></td>
                        <td><c:out value="${etudiant.cne}"/></td>
                        <td><c:out value="${etudiant.filiereCode}"/></td>
                        <td><c:out value="${etudiant.email}"/></td>
                        <td>
                            <c:choose>
                                <c:when test="${etudiant.archive}">
                                    <fmt:message key="students.statut.ARCHIVE"/>
                                </c:when>
                                <c:otherwise>
                                    <fmt:message key="students.statut.ACTIF"/>
                                </c:otherwise>
                            </c:choose>
                            <c:if test="${etudiant.boursier}">
                                · <fmt:message key="students.statut.BOURSIER"/>
                            </c:if>
                        </td>
                        <td>
                            <a href="${pageContext.request.contextPath}/etudiants/detail?id=${etudiant.id}">
                                <fmt:message key="students.detail"/>
                            </a>
                        </td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
            <uc:pagination page="${page}" baseUrl="/etudiants"/>
        </c:otherwise>
    </c:choose>
</uc:layout>
