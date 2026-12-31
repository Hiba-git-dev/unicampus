<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="uc" tagdir="/WEB-INF/tags" %>
<uc:layout titleKey="catalogue.title">
    <div class="page-heading"><h1><fmt:message key="catalogue.title"/></h1>
        <a href="${pageContext.request.contextPath}/planning"><fmt:message key="planning.title"/></a></div>
    <c:if test="${not empty flash}"><p class="alert alert-success" role="status"><fmt:message key="${flash}"/></p></c:if>
    <c:if test="${not empty errors}"><div class="alert alert-error" role="alert"><ul>
        <c:forEach var="error" items="${errors}"><li><fmt:message key="${error}"/></li></c:forEach></ul></div></c:if>

    <form class="search-form" method="get" action="${pageContext.request.contextPath}/catalogue">
        <label><fmt:message key="catalogue.field.filiere"/>
            <select name="filiereId"><option value=""><fmt:message key="students.search.all"/></option>
                <c:forEach var="filiere" items="${filieres}">
                    <option value="${filiere.key}" <c:if test="${filiere.key == filiereId}">selected</c:if>>
                        <c:out value="${filiere.value}"/></option></c:forEach></select></label>
        <button type="submit"><fmt:message key="students.search.submit"/></button>
    </form>

    <h2><fmt:message key="catalogue.semestres"/></h2>
    <c:choose><c:when test="${empty semestres}"><p class="empty-state"><fmt:message key="catalogue.semestres.empty"/></p></c:when>
    <c:otherwise><table class="data-table"><thead><tr>
        <th><fmt:message key="catalogue.field.code"/></th><th><fmt:message key="catalogue.field.numero"/></th>
        <th><fmt:message key="catalogue.field.annee"/></th><th><fmt:message key="catalogue.field.debut"/></th>
        <th><fmt:message key="catalogue.field.fin"/></th><th></th></tr></thead><tbody>
        <c:forEach var="semestre" items="${semestres}"><tr>
            <td><c:out value="${semestre.code}"/></td><td><c:out value="${semestre.numero}"/></td>
            <td><c:out value="${semestre.anneeUniversitaire}"/></td>
            <td><c:out value="${semestre.dateDebut}"/></td><td><c:out value="${semestre.dateFin}"/></td>
            <td><a href="${pageContext.request.contextPath}/catalogue?filiereId=${filiereId}&amp;semestreId=${semestre.id}">
                <fmt:message key="catalogue.modules"/></a></td></tr></c:forEach>
        </tbody></table></c:otherwise></c:choose>

    <h2><fmt:message key="catalogue.modules"/></h2>
    <c:choose><c:when test="${empty modules}"><p class="empty-state"><fmt:message key="catalogue.modules.empty"/></p></c:when>
    <c:otherwise><table class="data-table"><thead><tr>
        <th><fmt:message key="catalogue.field.code"/></th><th><fmt:message key="dossier.field.intitule"/></th>
        <th><fmt:message key="dossier.field.credits"/></th><th><fmt:message key="catalogue.field.coefficient"/></th>
        <th><fmt:message key="catalogue.field.places"/></th></tr></thead><tbody>
        <c:forEach var="module" items="${modules}"><tr>
            <td><c:out value="${module.code}"/></td><td><c:out value="${module.intitule}"/></td>
            <td><c:out value="${module.creditsEcts}"/></td><td><c:out value="${module.coefficient}"/></td>
            <td><c:out value="${module.placesOccupees}"/>/<c:out value="${module.capaciteMax}"/></td></tr></c:forEach>
        </tbody></table></c:otherwise></c:choose>

    <h2><fmt:message key="catalogue.salles"/></h2>
    <c:choose><c:when test="${empty salles}"><p class="empty-state"><fmt:message key="catalogue.salles.empty"/></p></c:when>
    <c:otherwise><table class="data-table"><thead><tr>
        <th><fmt:message key="catalogue.field.code"/></th><th><fmt:message key="catalogue.field.nom"/></th>
        <th><fmt:message key="catalogue.field.capacite"/></th><th><fmt:message key="dossier.field.type"/></th></tr></thead><tbody>
        <c:forEach var="salle" items="${salles}"><tr>
            <td><c:out value="${salle.code}"/></td><td><c:out value="${salle.nom}"/></td>
            <td><c:out value="${salle.capacite}"/></td>
            <td><fmt:message key="catalogue.salle.${salle.type}"/></td></tr></c:forEach>
        </tbody></table></c:otherwise></c:choose>

    <c:if test="${canWrite}">
        <h2><fmt:message key="catalogue.create"/></h2>
        <form class="entity-form" method="post" action="${pageContext.request.contextPath}/catalogue/semestre">
            <uc:csrf-field/><input type="hidden" name="filiereId" value="${filiereId}">
            <h3><fmt:message key="catalogue.semestre.add"/></h3>
            <label><fmt:message key="catalogue.field.code"/> *<input name="code" required></label>
            <label><fmt:message key="catalogue.field.numero"/> *<input type="number" name="numero" min="1" required></label>
            <label><fmt:message key="catalogue.field.annee"/> *<input name="anneeUniversitaire" required placeholder="2026-2027"></label>
            <label><fmt:message key="catalogue.field.debut"/> *<input type="date" name="dateDebut" required></label>
            <label><fmt:message key="catalogue.field.fin"/> *<input type="date" name="dateFin" required></label>
            <label><fmt:message key="catalogue.field.echeance"/><input type="date" name="dateEcheanceInscription"></label>
            <div class="actions"><button type="submit" class="button"><fmt:message key="catalogue.semestre.add"/></button></div>
        </form>
        <form class="entity-form" method="post" action="${pageContext.request.contextPath}/catalogue/module">
            <uc:csrf-field/><input type="hidden" name="filiereId" value="${filiereId}">
            <input type="hidden" name="semestreId" value="${semestreId}">
            <h3><fmt:message key="catalogue.module.add"/></h3>
            <label><fmt:message key="catalogue.field.code"/> *<input name="code" required></label>
            <label><fmt:message key="dossier.field.intitule"/> *<input name="intitule" required></label>
            <label><fmt:message key="dossier.field.credits"/> *<input type="number" name="creditsEcts" min="1" required></label>
            <label><fmt:message key="catalogue.field.coefficient"/><input type="number" step="0.1" name="coefficient" value="1"></label>
            <label><fmt:message key="catalogue.field.capacite"/> *<input type="number" name="capaciteMax" min="1" required></label>
            <label class="checkbox-label"><input type="checkbox" name="optionnel"> <fmt:message key="catalogue.field.optionnel"/></label>
            <div class="actions"><button type="submit" class="button"><fmt:message key="catalogue.module.add"/></button></div>
        </form>
        <form class="entity-form" method="post" action="${pageContext.request.contextPath}/catalogue/groupe">
            <uc:csrf-field/><input type="hidden" name="filiereId" value="${filiereId}">
            <input type="hidden" name="semestreId" value="${semestreId}">
            <h3><fmt:message key="catalogue.groupe.add"/></h3>
            <label><fmt:message key="catalogue.field.code"/> *<input name="code" required></label>
            <label><fmt:message key="catalogue.field.libelle"/> *<input name="libelle" required></label>
            <label><fmt:message key="catalogue.field.capacite"/> *<input type="number" name="capacite" min="1" required></label>
            <div class="actions"><button type="submit" class="button"><fmt:message key="catalogue.groupe.add"/></button></div>
        </form>
        <form class="entity-form" method="post" action="${pageContext.request.contextPath}/catalogue/etablissement">
            <uc:csrf-field/>
            <h3><fmt:message key="catalogue.etablissement.add"/></h3>
            <label><fmt:message key="catalogue.field.code"/> *<input name="code" required></label>
            <label><fmt:message key="catalogue.field.nom"/> *<input name="nom" required></label>
            <label><fmt:message key="catalogue.field.ville"/><input name="ville"></label>
            <div class="actions"><button type="submit" class="button"><fmt:message key="catalogue.etablissement.add"/></button></div>
        </form>
        <form class="entity-form" method="post" action="${pageContext.request.contextPath}/catalogue/salle">
            <uc:csrf-field/>
            <h3><fmt:message key="catalogue.salle.add"/></h3>
            <label><fmt:message key="catalogue.field.code"/> *<input name="code" required></label>
            <label><fmt:message key="catalogue.field.nom"/> *<input name="nom" required></label>
            <label><fmt:message key="catalogue.field.capacite"/> *<input type="number" name="capacite" min="1" required></label>
            <label><fmt:message key="dossier.field.type"/> *<select name="type" required>
                <c:forEach var="type" items="${typesSalle}"><option value="${type}"><fmt:message key="catalogue.salle.${type}"/></option></c:forEach>
            </select></label>
            <label><fmt:message key="catalogue.field.etablissementId"/> *<input type="number" name="etablissementId" required></label>
            <div class="actions"><button type="submit" class="button"><fmt:message key="catalogue.salle.add"/></button></div>
        </form>
    </c:if>
</uc:layout>
