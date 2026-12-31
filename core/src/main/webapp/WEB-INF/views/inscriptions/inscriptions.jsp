<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="uc" tagdir="/WEB-INF/tags" %>
<uc:layout titleKey="inscriptions.title">
    <div class="page-heading">
        <h1><fmt:message key="inscriptions.title"/> — <c:out value="${etudiant.nom}"/> <c:out value="${etudiant.prenom}"/></h1>
        <a href="${pageContext.request.contextPath}/etudiants/detail?id=${etudiant.id}">
            <fmt:message key="dossier.backToStudent"/></a>
    </div>
    <c:if test="${not empty flash}"><p class="alert alert-success" role="status"><fmt:message key="${flash}"/></p></c:if>
    <c:if test="${not empty errors}"><div class="alert alert-error" role="alert"><ul>
        <c:forEach var="error" items="${errors}"><li><fmt:message key="${error}"/></li></c:forEach></ul></div></c:if>

    <h2><fmt:message key="inscriptions.list"/></h2>
    <c:choose><c:when test="${empty inscriptions}"><p class="empty-state"><fmt:message key="inscriptions.empty"/></p></c:when>
    <c:otherwise><table class="data-table"><thead><tr>
        <th><fmt:message key="planning.field.module"/></th><th><fmt:message key="students.field.statut"/></th>
        <th><fmt:message key="inscriptions.field.reservation"/></th>
        <th><fmt:message key="inscriptions.field.validation"/></th><th></th></tr></thead><tbody>
        <c:forEach var="inscription" items="${inscriptions}"><tr>
            <td><c:out value="${inscription.moduleCode}"/></td>
            <td><fmt:message key="inscriptions.statut.${inscription.statut}"/></td>
            <td><c:out value="${inscription.dateReservation}"/></td>
            <td><c:out value="${inscription.dateValidation}"/></td>
            <td><c:if test="${canWrite and inscription.statut == 'RESERVEE'}">
                <form method="post" action="${pageContext.request.contextPath}/inscriptions/valider">
                    <uc:csrf-field/>
                    <input type="hidden" name="etudiantId" value="${etudiant.id}">
                    <input type="hidden" name="inscriptionId" value="${inscription.id}">
                    <button type="submit"><fmt:message key="inscriptions.validate"/></button>
                </form></c:if></td></tr></c:forEach>
        </tbody></table></c:otherwise></c:choose>

    <c:if test="${canWrite}">
        <h2><fmt:message key="inscriptions.wizard"/></h2>
        <c:choose>
            <c:when test="${empty wizard}">
                <form method="post" action="${pageContext.request.contextPath}/inscriptions/demarrer">
                    <uc:csrf-field/><input type="hidden" name="etudiantId" value="${etudiant.id}">
                    <button type="submit" class="button"><fmt:message key="inscriptions.wizard.start"/></button>
                </form>
            </c:when>
            <c:otherwise>
                <p><fmt:message key="inscriptions.wizard.step"/> : <c:out value="${wizard.etape}"/></p>
                <form class="entity-form" method="post" action="${pageContext.request.contextPath}/inscriptions/filiere">
                    <uc:csrf-field/><input type="hidden" name="etudiantId" value="${etudiant.id}">
                    <label><fmt:message key="catalogue.field.filiere"/> *
                        <select name="filiereId" required><c:forEach var="filiere" items="${filieres}">
                            <option value="${filiere.key}" <c:if test="${filiere.key == wizard.filiereId}">selected</c:if>>
                                <c:out value="${filiere.value}"/></option></c:forEach></select></label>
                    <div class="actions"><button type="submit" class="button"><fmt:message key="inscriptions.wizard.next"/></button></div>
                </form>
                <c:if test="${not empty wizard.filiereId}">
                    <form class="entity-form" method="post" action="${pageContext.request.contextPath}/inscriptions/semestre">
                        <uc:csrf-field/><input type="hidden" name="etudiantId" value="${etudiant.id}">
                        <label><fmt:message key="catalogue.semestres"/> *
                            <select name="semestreId" required><c:forEach var="semestre" items="${semestres}">
                                <option value="${semestre.id}" <c:if test="${semestre.id == wizard.semestreId}">selected</c:if>>
                                    <c:out value="${semestre.code}"/> — <c:out value="${semestre.anneeUniversitaire}"/></option>
                            </c:forEach></select></label>
                        <div class="actions"><button type="submit" class="button"><fmt:message key="inscriptions.wizard.next"/></button></div>
                    </form>
                </c:if>
                <c:if test="${not empty wizard.semestreId}">
                    <table class="data-table"><thead><tr>
                        <th><fmt:message key="catalogue.field.code"/></th><th><fmt:message key="dossier.field.intitule"/></th>
                        <th><fmt:message key="dossier.field.credits"/></th><th><fmt:message key="catalogue.field.places"/></th><th></th>
                    </tr></thead><tbody>
                    <c:forEach var="module" items="${modules}"><tr>
                        <td><c:out value="${module.code}"/></td><td><c:out value="${module.intitule}"/></td>
                        <td><c:out value="${module.creditsEcts}"/></td>
                        <td><c:out value="${module.placesOccupees}"/>/<c:out value="${module.capaciteMax}"/></td>
                        <td><c:choose>
                            <c:when test="${wizard.modulesSelectionnes.contains(module.id)}">
                                <form method="post" action="${pageContext.request.contextPath}/inscriptions/module/retirer">
                                    <uc:csrf-field/><input type="hidden" name="etudiantId" value="${etudiant.id}">
                                    <input type="hidden" name="moduleId" value="${module.id}">
                                    <button type="submit"><fmt:message key="inscriptions.wizard.remove"/></button></form>
                            </c:when><c:otherwise>
                                <form method="post" action="${pageContext.request.contextPath}/inscriptions/module/ajouter">
                                    <uc:csrf-field/><input type="hidden" name="etudiantId" value="${etudiant.id}">
                                    <input type="hidden" name="moduleId" value="${module.id}">
                                    <button type="submit"><fmt:message key="inscriptions.wizard.add"/></button></form>
                            </c:otherwise></c:choose></td></tr></c:forEach>
                    </tbody></table>
                    <form method="post" action="${pageContext.request.contextPath}/inscriptions/valider-wizard">
                        <uc:csrf-field/><input type="hidden" name="etudiantId" value="${etudiant.id}">
                        <button type="submit" class="button"><fmt:message key="inscriptions.wizard.validate"/></button>
                    </form>
                </c:if>
            </c:otherwise>
        </c:choose>

        <h2><fmt:message key="inscriptions.direct"/></h2>
        <form class="entity-form" method="post" action="${pageContext.request.contextPath}/inscriptions/inscrire">
            <uc:csrf-field/><input type="hidden" name="etudiantId" value="${etudiant.id}">
            <label><fmt:message key="planning.field.moduleId"/> *<input type="number" name="moduleId" required></label>
            <label class="checkbox-label"><input type="checkbox" name="forceeParResponsable">
                <fmt:message key="inscriptions.field.forcee"/></label>
            <label><fmt:message key="inscriptions.field.justification"/>
                <input type="text" name="justificationForcage" maxlength="500"></label>
            <div class="actions"><button type="submit" class="button"><fmt:message key="inscriptions.direct.submit"/></button></div>
        </form>
        <form class="entity-form" method="post" action="${pageContext.request.contextPath}/inscriptions/liste-attente">
            <uc:csrf-field/><input type="hidden" name="etudiantId" value="${etudiant.id}">
            <label><fmt:message key="planning.field.moduleId"/> *<input type="number" name="moduleId" required></label>
            <div class="actions"><button type="submit" class="button"><fmt:message key="inscriptions.waitlist"/></button></div>
        </form>
    </c:if>
</uc:layout>
