<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="uc" tagdir="/WEB-INF/tags" %>
<uc:layout titleKey="${empty etudiantId ? 'students.new.title' : 'students.edit.title'}">
    <h1>
        <c:choose>
            <c:when test="${empty etudiantId}"><fmt:message key="students.new.title"/></c:when>
            <c:otherwise><fmt:message key="students.edit.title"/></c:otherwise>
        </c:choose>
    </h1>

    <c:if test="${not empty errors}">
        <div class="alert alert-error" role="alert">
            <p><fmt:message key="students.error.summary"/></p>
            <ul>
                <c:forEach var="error" items="${errors}">
                    <li><fmt:message key="${error}"/></li>
                </c:forEach>
            </ul>
        </div>
    </c:if>

    <form class="entity-form" method="post"
          action="${pageContext.request.contextPath}${empty etudiantId ? '/etudiants/nouveau' : '/etudiants/modifier'}">
        <uc:csrf-field/>
        <c:if test="${not empty etudiantId}">
            <input type="hidden" name="id" value="${etudiantId}">
        </c:if>

        <label>
            <fmt:message key="students.field.nom"/> *
            <input type="text" name="nom" required value="<c:out value='${form.nom}'/>">
        </label>
        <label>
            <fmt:message key="students.field.prenom"/> *
            <input type="text" name="prenom" required value="<c:out value='${form.prenom}'/>">
        </label>
        <label>
            <fmt:message key="students.field.dateNaissance"/>
            <input type="date" name="dateNaissance" value="<c:out value='${form.dateNaissance}'/>">
        </label>
        <label>
            <fmt:message key="students.field.cin"/> *
            <input type="text" name="cin" required value="<c:out value='${form.cin}'/>">
        </label>
        <label>
            <fmt:message key="students.field.cne"/> *
            <input type="text" name="cne" required value="<c:out value='${form.cne}'/>">
        </label>
        <label>
            <fmt:message key="students.field.email"/> *
            <input type="email" name="email" required value="<c:out value='${form.email}'/>">
        </label>
        <label>
            <fmt:message key="students.field.telephone"/>
            <input type="tel" name="telephone" value="<c:out value='${form.telephone}'/>">
        </label>
        <label>
            <fmt:message key="students.field.filiere"/> *
            <select name="filiereId" required>
                <option value=""><fmt:message key="students.form.chooseFiliere"/></option>
                <c:forEach var="filiere" items="${filieres}">
                    <option value="${filiere.key}" ${form.filiereId == filiere.key ? 'selected' : ''}>
                        <c:out value="${filiere.value}"/>
                    </option>
                </c:forEach>
            </select>
        </label>
        <label class="checkbox-label">
            <input type="checkbox" name="boursier" value="true" ${form.boursier ? 'checked' : ''}>
            <fmt:message key="students.field.boursier"/>
        </label>

        <div class="actions">
            <button type="submit" class="button"><fmt:message key="students.form.save"/></button>
            <a href="${pageContext.request.contextPath}/etudiants">
                <fmt:message key="common.cancel"/>
            </a>
        </div>
    </form>
</uc:layout>
