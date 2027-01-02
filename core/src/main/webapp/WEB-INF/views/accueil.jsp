<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="uc" tagdir="/WEB-INF/tags" %>
<uc:layout titleKey="nav.home">
    <section class="hero">
        <h1><fmt:message key="home.title"/></h1>
        <p class="hero-intro"><fmt:message key="home.intro"/></p>
        <c:choose>
            <c:when test="${authenticated}">
                <p class="user-line">
                    <fmt:message key="user.connectedAs">
                        <fmt:param value="${fn:escapeXml(username)}"/>
                    </fmt:message>
                    <c:choose>
                        <c:when test="${not empty roles}">
                            — <fmt:message key="user.roles">
                                <fmt:param value="${fn:escapeXml(roles)}"/>
                            </fmt:message>
                        </c:when>
                        <c:otherwise>
                            — <fmt:message key="user.noRole"/>
                        </c:otherwise>
                    </c:choose>
                </p>
            </c:when>
            <c:otherwise>
                <p class="user-line"><fmt:message key="user.guest"/></p>
            </c:otherwise>
        </c:choose>
    </section>
    <section class="cards">
        <article class="card">
            <h2><fmt:message key="home.card.core.title"/></h2>
            <p><fmt:message key="home.card.core.text"/></p>
        </article>
        <article class="card">
            <h2><fmt:message key="home.card.virtual.title"/></h2>
            <p><fmt:message key="home.card.virtual.text"/></p>
        </article>
        <article class="card">
            <h2><fmt:message key="home.card.notifications.title"/></h2>
            <p><fmt:message key="home.card.notifications.text"/></p>
        </article>
        <article class="card">
            <h2><fmt:message key="home.card.dashboard.title"/></h2>
            <p><fmt:message key="home.card.dashboard.text"/></p>
        </article>
    </section>
</uc:layout>
