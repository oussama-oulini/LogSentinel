<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<c:set var="creating" value="${empty incidentId}"/>
<c:set var="pageTitle" value="${creating ? 'Report an incident' : 'Edit incident'}"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<p><a href="${ctx}${creating ? '/incidents' : '/incidents/' += incidentId}">&larr; Back</a></p>
<h1><c:out value="${pageTitle}"/></h1>
<form method="post" action="${ctx}${creating ? '/incidents/new' : '/incidents/' += incidentId += '/edit'}" class="card stack" novalidate>
    <input type="hidden" name="_csrf" value="${fn:escapeXml(csrfToken)}">
    <label>Title
        <input type="text" name="title" value="${fn:escapeXml(form.title)}" maxlength="255" required>
        <c:forEach items="${fieldErrors.title}" var="m"><span class="field-error"><c:out value="${m}"/></span></c:forEach>
    </label>
    <label>Severity
        <select name="severity" required>
            <option value="">Choose…</option>
            <c:forEach items="${severities}" var="s">
                <option value="${s}" ${form.severity == s ? 'selected' : ''}><c:out value="${s}"/></option>
            </c:forEach>
        </select>
        <c:forEach items="${fieldErrors.severity}" var="m"><span class="field-error"><c:out value="${m}"/></span></c:forEach>
    </label>
    <label>Source IP (optional)
        <input type="text" name="sourceIp" value="${fn:escapeXml(form.sourceIp)}" maxlength="45" placeholder="203.0.113.7 or 2001:db8::7">
        <c:forEach items="${fieldErrors.sourceIp}" var="m"><span class="field-error"><c:out value="${m}"/></span></c:forEach>
    </label>
    <c:if test="${creating}">
        <label>Assign to
            <select name="analystId">
                <option value="">Least loaded analyst</option>
                <c:forEach items="${analysts}" var="a">
                    <option value="${a.id}" ${form.analystId == a.id ? 'selected' : ''}><c:out value="${a.username}"/></option>
                </c:forEach>
            </select>
        </label>
    </c:if>
    <label>Description
        <textarea name="description" rows="6" maxlength="10000"><c:out value="${form.description}"/></textarea>
        <c:forEach items="${fieldErrors.description}" var="m"><span class="field-error"><c:out value="${m}"/></span></c:forEach>
    </label>
    <button type="submit"><c:out value="${creating ? 'Report incident' : 'Save changes'}"/></button>
</form>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>
