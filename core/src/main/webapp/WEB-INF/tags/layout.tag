<%@ tag description="Mise en page commune UniCampus : en-tête, menu par rôle, pied de page" pageEncoding="UTF-8" %>
<%@ attribute name="titleKey" required="true" description="Clé i18n du titre de la page" %>
<%@ taglib prefix="uc" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<fmt:setLocale value="${locale}" scope="request"/>
<fmt:setBundle basename="ma.unicampus.core.web.i18n.messages" scope="request"/>
<!DOCTYPE html>
<html lang="${locale.language}">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title><fmt:message key="${titleKey}"/> — <fmt:message key="app.name"/></title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/unicampus.css">
</head>
<body>
<header class="site-header">
    <div class="header-inner">
        <a class="brand" href="${pageContext.request.contextPath}/accueil">
            <span class="brand-name"><fmt:message key="app.name"/></span>
            <span class="brand-tagline"><fmt:message key="app.tagline"/></span>
        </a>
        <nav class="main-nav" aria-label="Navigation">
            <a href="${pageContext.request.contextPath}/accueil"><fmt:message key="nav.home"/></a>
            <c:if test="${pageContext.request.isUserInRole('SCOLARITE') or pageContext.request.isUserInRole('RESPONSABLE_FILIERE') or pageContext.request.isUserInRole('ENSEIGNANT')}">
                <a href="${pageContext.request.contextPath}/etudiants"><fmt:message key="nav.students"/></a>
            </c:if>
            <c:if test="${pageContext.request.isUserInRole('ETUDIANT') and not empty monEtudiantId}">
                <a href="${pageContext.request.contextPath}/inscriptions?etudiantId=${monEtudiantId}"><fmt:message key="nav.enrollments"/></a>
                <a href="${pageContext.request.contextPath}/dossier?etudiantId=${monEtudiantId}"><fmt:message key="e4.folder"/></a>
                <a href="${pageContext.request.contextPath}/notes?etudiantId=${monEtudiantId}"><fmt:message key="nav.myGrades"/></a>
            </c:if>
            <c:if test="${pageContext.request.isUserInRole('ADMIN')}">
                <a href="${pageContext.request.contextPath}/administration"><fmt:message key="e4.title"/></a>
            </c:if>
            <c:if test="${pageContext.request.isUserInRole('ENSEIGNANT')}">
                <a href="${pageContext.request.contextPath}/delegations"><fmt:message key="e4.delegate"/></a>
            </c:if>
            <c:if test="${pageContext.request.userPrincipal != null}">
                <a href="${pageContext.request.contextPath}/catalogue"><fmt:message key="nav.catalogue"/></a>
                <a href="${pageContext.request.contextPath}/planning"><fmt:message key="nav.schedule"/></a>
            </c:if>
            <c:if test="${pageContext.request.isUserInRole('ENSEIGNANT') or pageContext.request.isUserInRole('RESPONSABLE_FILIERE') or pageContext.request.isUserInRole('SCOLARITE') or pageContext.request.isUserInRole('ETUDIANT')}">
                <a href="${pageContext.request.contextPath}/examens"><fmt:message key="nav.exams"/></a>
            </c:if>
            <c:if test="${pageContext.request.isUserInRole('ENSEIGNANT') or pageContext.request.isUserInRole('ETUDIANT')}">
                <a href="${pageContext.request.contextPath}/classe-virtuelle"><fmt:message key="nav.virtualClass"/></a>
            </c:if>
            <c:if test="${pageContext.request.userPrincipal != null}">
                <a href="${pageContext.request.contextPath}/notifications"><fmt:message key="nav.notifications"/></a>
            </c:if>
            <c:if test="${pageContext.request.isUserInRole('ADMIN') or pageContext.request.isUserInRole('RESPONSABLE_FILIERE') or pageContext.request.isUserInRole('SCOLARITE') or pageContext.request.isUserInRole('COMPTABLE') or pageContext.request.isUserInRole('BIBLIOTHECAIRE')}">
                <a href="${pageContext.request.contextPath}/dashboard"><fmt:message key="nav.dashboard"/></a>
            </c:if>
            <c:if test="${not empty csrfToken and pageContext.request.userPrincipal != null}">
                <form action="${pageContext.request.contextPath}/deconnexion" method="post">
                    <uc:csrf-field/>
                    <button type="submit"><fmt:message key="e4.logout"/></button>
                </form>
            </c:if>
        </nav>
        <div class="lang-switch">
            <a href="${pageContext.request.contextPath}/langue?lang=fr&amp;redirect=${pageContext.request.servletPath}"><fmt:message key="lang.fr"/></a>
            <a href="${pageContext.request.contextPath}/langue?lang=en&amp;redirect=${pageContext.request.servletPath}"><fmt:message key="lang.en"/></a>
        </div>
    </div>
</header>
<main class="page">
    <jsp:doBody/>
</main>
<footer class="site-footer">
    <p><fmt:message key="footer.text"/></p>
</footer>
</body>
</html>
