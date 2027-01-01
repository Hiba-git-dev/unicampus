<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="uc" tagdir="/WEB-INF/tags" %>
<uc:layout titleKey="dossier.title">
    <div class="page-heading">
        <h1><fmt:message key="dossier.title"/> — <c:out value="${etudiant.nom}"/> <c:out value="${etudiant.prenom}"/></h1>
        <a href="${pageContext.request.contextPath}/etudiants/detail?id=${etudiant.id}">
            <fmt:message key="dossier.backToStudent"/>
        </a>
    </div>

    <c:if test="${not empty flash}">
        <p class="alert alert-success" role="status"><fmt:message key="${flash}"/></p>
    </c:if>
    <c:if test="${not empty errors}">
        <div class="alert alert-error" role="alert">
            <ul>
                <c:forEach var="error" items="${errors}">
                    <li><fmt:message key="${error}"/></li>
                </c:forEach>
            </ul>
        </div>
    </c:if>

    <c:if test="${empty dossier}">
        <p class="empty-state"><fmt:message key="dossier.empty"/></p>
    </c:if>

    <c:if test="${canWrite}">
        <h2><fmt:message key="dossier.info"/></h2>
        <form class="entity-form" method="post" action="${pageContext.request.contextPath}/dossier/modifier">
            <uc:csrf-field/>
            <input type="hidden" name="etudiantId" value="${etudiant.id}">
            <label><fmt:message key="dossier.field.parcours"/> *
                <input type="text" name="parcours" required maxlength="200" value="<c:out value='${dossier.parcours}'/>">
            </label>
            <label><fmt:message key="dossier.field.promotion"/> *
                <input type="text" name="promotion" required maxlength="20" value="<c:out value='${dossier.promotion}'/>">
            </label>
            <label><fmt:message key="dossier.field.credits"/> *
                <input type="number" name="creditsEctsValides" required min="0" value="${dossier.creditsEctsValides}">
            </label>
            <div class="actions"><button type="submit" class="button"><fmt:message key="students.form.save"/></button></div>
        </form>
    </c:if>
    <c:if test="${not canWrite and not empty dossier}">
        <dl class="detail-list">
            <dt><fmt:message key="dossier.field.parcours"/></dt><dd><c:out value="${dossier.parcours}"/></dd>
            <dt><fmt:message key="dossier.field.promotion"/></dt><dd><c:out value="${dossier.promotion}"/></dd>
            <dt><fmt:message key="dossier.field.credits"/></dt><dd><c:out value="${dossier.creditsEctsValides}"/></dd>
        </dl>
    </c:if>

    <c:if test="${not empty dossier}">
        <h2><fmt:message key="dossier.diplomes"/></h2>
        <c:choose>
            <c:when test="${empty dossier.diplomes}"><p class="empty-state"><fmt:message key="dossier.diplomes.empty"/></p></c:when>
            <c:otherwise>
                <table class="data-table"><thead><tr>
                    <th><fmt:message key="dossier.field.intitule"/></th>
                    <th><fmt:message key="dossier.field.etablissement"/></th>
                    <th><fmt:message key="dossier.field.annee"/></th>
                    <th><fmt:message key="dossier.field.mention"/></th><th></th>
                </tr></thead><tbody>
                <c:forEach var="diplome" items="${dossier.diplomes}"><tr>
                    <td><c:out value="${diplome.intitule}"/></td>
                    <td><c:out value="${diplome.etablissementOrigine}"/></td>
                    <td><c:out value="${diplome.anneeObtention}"/></td>
                    <td><c:out value="${diplome.mention}"/></td>
                    <td><c:if test="${canWrite}">
                        <form method="post" action="${pageContext.request.contextPath}/dossier/diplome/supprimer">
                            <uc:csrf-field/>
                            <input type="hidden" name="etudiantId" value="${etudiant.id}">
                            <input type="hidden" name="diplomeId" value="${diplome.id}">
                            <button type="submit"><fmt:message key="common.delete"/></button>
                        </form></c:if></td>
                </tr></c:forEach>
                </tbody></table>
            </c:otherwise>
        </c:choose>
        <c:if test="${canWrite}">
            <form class="entity-form" method="post" action="${pageContext.request.contextPath}/dossier/diplome/ajouter">
                <uc:csrf-field/>
                <input type="hidden" name="etudiantId" value="${etudiant.id}">
                <label><fmt:message key="dossier.field.intitule"/> *<input type="text" name="intitule" required></label>
                <label><fmt:message key="dossier.field.etablissement"/> *<input type="text" name="etablissementOrigine" required></label>
                <label><fmt:message key="dossier.field.annee"/> *<input type="number" name="anneeObtention" required min="1950" max="2100"></label>
                <label><fmt:message key="dossier.field.mention"/><input type="text" name="mention"></label>
                <div class="actions"><button type="submit" class="button"><fmt:message key="dossier.diplome.add"/></button></div>
            </form>
        </c:if>

        <h2><fmt:message key="dossier.sanctions"/></h2>
        <c:choose>
            <c:when test="${empty dossier.sanctions}"><p class="empty-state"><fmt:message key="dossier.sanctions.empty"/></p></c:when>
            <c:otherwise>
                <table class="data-table"><thead><tr>
                    <th><fmt:message key="dossier.field.type"/></th>
                    <th><fmt:message key="dossier.field.motif"/></th>
                    <th><fmt:message key="dossier.field.dateSanction"/></th>
                    <th><fmt:message key="dossier.field.dateFin"/></th>
                    <th><fmt:message key="students.field.statut"/></th><th></th>
                </tr></thead><tbody>
                <c:forEach var="sanction" items="${dossier.sanctions}"><tr>
                    <td><fmt:message key="dossier.sanction.${sanction.type}"/></td>
                    <td><c:out value="${sanction.motif}"/></td>
                    <td><c:out value="${sanction.dateSanction}"/></td>
                    <td><c:out value="${sanction.dateFin}"/></td>
                    <td><c:choose><c:when test="${sanction.active}"><fmt:message key="dossier.sanction.active"/></c:when>
                        <c:otherwise><fmt:message key="dossier.sanction.inactive"/></c:otherwise></c:choose></td>
                    <td><c:if test="${canWrite and sanction.active}">
                        <form method="post" action="${pageContext.request.contextPath}/dossier/sanction/desactiver">
                            <uc:csrf-field/>
                            <input type="hidden" name="etudiantId" value="${etudiant.id}">
                            <input type="hidden" name="sanctionId" value="${sanction.id}">
                            <button type="submit"><fmt:message key="dossier.sanction.deactivate"/></button>
                        </form></c:if></td>
                </tr></c:forEach>
                </tbody></table>
            </c:otherwise>
        </c:choose>
        <c:if test="${canWrite}">
            <form class="entity-form" method="post" action="${pageContext.request.contextPath}/dossier/sanction/ajouter">
                <uc:csrf-field/>
                <input type="hidden" name="etudiantId" value="${etudiant.id}">
                <label><fmt:message key="dossier.field.type"/> *
                    <select name="type" required><c:forEach var="type" items="${typesSanction}">
                        <option value="${type}"><fmt:message key="dossier.sanction.${type}"/></option></c:forEach></select></label>
                <label><fmt:message key="dossier.field.motif"/> *<input type="text" name="motif" required maxlength="500"></label>
                <label><fmt:message key="dossier.field.dateSanction"/> *<input type="date" name="dateSanction" required></label>
                <label><fmt:message key="dossier.field.dateFin"/><input type="date" name="dateFin"></label>
                <div class="actions"><button type="submit" class="button"><fmt:message key="dossier.sanction.add"/></button></div>
            </form>
        </c:if>

        <h2><fmt:message key="dossier.pieces"/></h2>
        <c:choose>
            <c:when test="${empty dossier.pieces}"><p class="empty-state"><fmt:message key="dossier.pieces.empty"/></p></c:when>
            <c:otherwise>
                <table class="data-table"><thead><tr>
                    <th><fmt:message key="dossier.field.type"/></th>
                    <th><fmt:message key="dossier.field.fichier"/></th>
                    <th><fmt:message key="dossier.field.taille"/></th>
                    <th><fmt:message key="dossier.field.dateDepot"/></th><th></th>
                </tr></thead><tbody>
                <c:forEach var="piece" items="${dossier.pieces}"><tr>
                    <td><fmt:message key="dossier.piece.${piece.type}"/></td>
                    <td><c:out value="${piece.nomOriginal}"/></td>
                    <td><c:out value="${piece.tailleOctets}"/></td>
                    <td><c:out value="${piece.dateDepot}"/></td>
                    <td>
                        <a href="${pageContext.request.contextPath}/dossier/piece/telecharger?etudiantId=${etudiant.id}&amp;pieceId=${piece.id}">
                            <fmt:message key="dossier.piece.download"/></a>
                        <c:if test="${canWrite}">
                        <form method="post" action="${pageContext.request.contextPath}/dossier/piece/supprimer">
                            <uc:csrf-field/>
                            <input type="hidden" name="etudiantId" value="${etudiant.id}">
                            <input type="hidden" name="pieceId" value="${piece.id}">
                            <button type="submit"><fmt:message key="common.delete"/></button>
                        </form></c:if>
                    </td>
                </tr></c:forEach>
                </tbody></table>
            </c:otherwise>
        </c:choose>
        <c:if test="${canWrite}">
            <form class="entity-form" method="post" enctype="multipart/form-data"
                  action="${pageContext.request.contextPath}/dossier/piece/deposer">
                <uc:csrf-field/>
                <input type="hidden" name="etudiantId" value="${etudiant.id}">
                <label><fmt:message key="dossier.field.type"/> *
                    <select name="type" required><c:forEach var="type" items="${typesPiece}">
                        <option value="${type}"><fmt:message key="dossier.piece.${type}"/></option></c:forEach></select></label>
                <label><fmt:message key="dossier.field.fichier"/> *
                    <input type="file" name="fichier" required accept=".pdf,.jpg,.jpeg,.png"></label>
                <p><fmt:message key="dossier.piece.help"/></p>
                <div class="actions"><button type="submit" class="button"><fmt:message key="dossier.piece.upload"/></button></div>
            </form>
        </c:if>
    </c:if>
</uc:layout>
