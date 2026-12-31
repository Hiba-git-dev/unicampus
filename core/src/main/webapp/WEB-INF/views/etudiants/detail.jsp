<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="uc" tagdir="/WEB-INF/tags" %>
<uc:layout titleKey="students.detail.title">
    <div class="page-heading">
        <h1><c:out value="${etudiant.nom}"/> <c:out value="${etudiant.prenom}"/></h1>
        <span>
            <a class="button" href="${pageContext.request.contextPath}/dossier?etudiantId=${etudiant.id}">
                <fmt:message key="dossier.title"/>
            </a>
            <a class="button" href="${pageContext.request.contextPath}/inscriptions?etudiantId=${etudiant.id}">
                <fmt:message key="inscriptions.title"/>
            </a>
            <a class="button" href="${pageContext.request.contextPath}/notes?etudiantId=${etudiant.id}">
                <fmt:message key="notes.title"/>
            </a>
            <a href="${pageContext.request.contextPath}/etudiants">
                <fmt:message key="students.backToList"/>
            </a>
        </span>
    </div>

    <c:if test="${not empty flash}">
        <p class="alert alert-success" role="status"><fmt:message key="${flash}"/></p>
    </c:if>

    <dl class="detail-list">
        <dt><fmt:message key="students.field.cne"/></dt>
        <dd><c:out value="${etudiant.cne}"/></dd>
        <dt><fmt:message key="students.field.cin"/></dt>
        <dd><c:out value="${etudiant.cin}"/></dd>
        <dt><fmt:message key="students.field.dateNaissance"/></dt>
        <dd><c:out value="${etudiant.dateNaissance}"/></dd>
        <dt><fmt:message key="students.field.email"/></dt>
        <dd><c:out value="${etudiant.email}"/></dd>
        <dt><fmt:message key="students.field.telephone"/></dt>
        <dd><c:out value="${etudiant.telephone}"/></dd>
        <dt><fmt:message key="students.field.filiere"/></dt>
        <dd><c:out value="${etudiant.filiereCode}"/> — <c:out value="${etudiant.filiereNom}"/></dd>
        <dt><fmt:message key="students.field.boursier"/></dt>
        <dd>
            <c:choose>
                <c:when test="${etudiant.boursier}"><fmt:message key="common.yes"/></c:when>
                <c:otherwise><fmt:message key="common.no"/></c:otherwise>
            </c:choose>
        </dd>
        <dt><fmt:message key="students.field.statut"/></dt>
        <dd>
            <c:choose>
                <c:when test="${etudiant.archive}"><fmt:message key="students.statut.ARCHIVE"/></c:when>
                <c:otherwise><fmt:message key="students.statut.ACTIF"/></c:otherwise>
            </c:choose>
        </dd>
    </dl>

    <c:if test="${canWrite and not etudiant.archive}">
        <div class="actions">
            <a class="button" href="${pageContext.request.contextPath}/etudiants/modifier?id=${etudiant.id}">
                <fmt:message key="students.edit"/>
            </a>
            <form method="post" action="${pageContext.request.contextPath}/etudiants/archiver">
                <uc:csrf-field/>
                <input type="hidden" name="id" value="${etudiant.id}">
                <button type="submit" class="button button-danger">
                    <fmt:message key="students.archive"/>
                </button>
            </form>
        </div>
    </c:if>
</uc:layout>
