<%@ tag description="Champ caché portant le jeton CSRF de session (S-09), à placer dans chaque formulaire POST" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
