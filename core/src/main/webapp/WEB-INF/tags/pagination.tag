<%@ tag description="Pagination d'une PageResponse, conserve les paramètres de recherche" pageEncoding="UTF-8" %>
<%@ attribute name="page" required="true" type="ma.unicampus.core.api.dto.PageResponse" %>
<%@ attribute name="baseUrl" required="true" description="Chemin sans query string, ex. /etudiants" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:if test="${page.totalPages > 1}">
    <nav class="pagination" aria-label="Pagination">
        <c:if test="${page.page > 0}">
            <c:url var="prevUrl" value="${baseUrl}">
                <c:param name="page" value="${page.page - 1}"/>
                <c:param name="size" value="${page.size}"/>
                <c:if test="${not empty param.nom}"><c:param name="nom" value="${param.nom}"/></c:if>
                <c:if test="${not empty param.cne}"><c:param name="cne" value="${param.cne}"/></c:if>
                <c:if test="${not empty param.filiereId}"><c:param name="filiereId" value="${param.filiereId}"/></c:if>
                <c:if test="${not empty param.promotion}"><c:param name="promotion" value="${param.promotion}"/></c:if>
                <c:if test="${not empty param.statut}"><c:param name="statut" value="${param.statut}"/></c:if>
            </c:url>
            <a href="${prevUrl}"><fmt:message key="common.previous"/></a>
        </c:if>
        <span>
            <fmt:message key="common.pageOf">
                <fmt:param value="${page.page + 1}"/>
                <fmt:param value="${page.totalPages}"/>
            </fmt:message>
        </span>
        <c:if test="${page.page + 1 < page.totalPages}">
            <c:url var="nextUrl" value="${baseUrl}">
                <c:param name="page" value="${page.page + 1}"/>
                <c:param name="size" value="${page.size}"/>
                <c:if test="${not empty param.nom}"><c:param name="nom" value="${param.nom}"/></c:if>
                <c:if test="${not empty param.cne}"><c:param name="cne" value="${param.cne}"/></c:if>
                <c:if test="${not empty param.filiereId}"><c:param name="filiereId" value="${param.filiereId}"/></c:if>
                <c:if test="${not empty param.promotion}"><c:param name="promotion" value="${param.promotion}"/></c:if>
                <c:if test="${not empty param.statut}"><c:param name="statut" value="${param.statut}"/></c:if>
            </c:url>
            <a href="${nextUrl}"><fmt:message key="common.next"/></a>
        </c:if>
    </nav>
</c:if>
