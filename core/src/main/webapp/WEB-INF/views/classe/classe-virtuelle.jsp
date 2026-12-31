<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="uc" tagdir="/WEB-INF/tags" %>
<uc:layout titleKey="classe.title">
    <h1><fmt:message key="classe.title"/></h1>
    <form class="search-form" method="get" action="${pageContext.request.contextPath}/classe-virtuelle">
        <label><fmt:message key="classe.field.seanceId"/>
            <input type="number" name="seanceId" value="${seanceId}" min="1" required></label>
        <button type="submit"><fmt:message key="classe.rejoindre"/></button>
    </form>
    <c:if test="${erreurSeance}"><p class="alert alert-error" role="alert"><fmt:message key="classe.error.seance"/></p></c:if>
    <c:if test="${not empty seanceId}">
        <div class="classe-grid" id="classe-virtuelle"
             data-seance-id="${seanceId}"
             data-context-path="${pageContext.request.contextPath}">
            <section>
                <h2><fmt:message key="classe.presents"/> (<span id="classe-count">0</span>)</h2>
                <p id="classe-statut" role="status"><fmt:message key="classe.connexion"/></p>
                <ul id="classe-presents"></ul>
            </section>
            <section>
                <h2><fmt:message key="classe.chat"/></h2>
                <div id="classe-messages" class="classe-messages" aria-live="polite"></div>
                <form id="classe-form" class="search-form">
                    <label><fmt:message key="classe.field.message"/>
                        <input type="text" id="classe-input" maxlength="500" required></label>
                    <button type="submit"><fmt:message key="classe.envoyer"/></button>
                </form>
            </section>
        </div>
        <script src="${pageContext.request.contextPath}/assets/js/classe-virtuelle.js"></script>
    </c:if>
</uc:layout>
