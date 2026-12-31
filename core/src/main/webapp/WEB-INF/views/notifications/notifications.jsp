<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="uc" tagdir="/WEB-INF/tags" %>
<uc:layout titleKey="notifications.title">
    <h1><fmt:message key="notifications.title"/> (<span id="notifications-count">0</span>)</h1>
    <p id="notifications-statut" role="status"><fmt:message key="classe.connexion"/></p>
    <div id="notifications-liste" data-context-path="${pageContext.request.contextPath}" aria-live="polite">
        <p class="empty-state" id="notifications-vide"><fmt:message key="notifications.empty"/></p>
    </div>
    <script src="${pageContext.request.contextPath}/assets/js/notifications.js"></script>
</uc:layout>
