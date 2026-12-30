<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="uc" tagdir="/WEB-INF/tags" %>
<uc:layout titleKey="error.500.title">
    <section class="hero">
        <h1><fmt:message key="error.500.title"/></h1>
        <p class="hero-intro"><fmt:message key="error.500.message"/></p>
        <p><a href="${pageContext.request.contextPath}/accueil"><fmt:message key="common.backHome"/></a></p>
    </section>
</uc:layout>
