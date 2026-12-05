<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<c:set var="creating" value="${empty rule.id}"/>
<c:set var="pageTitle" value="${creating ? 'New detection rule' : 'Edit detection rule'}"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<p><a href="${ctx}/rules">&larr; All rules</a></p>
<h1><c:out value="${pageTitle}"/></h1>
<form method="post" action="${ctx}${creating ? '/rules/new' : '/rules/' += rule.id += '/edit'}" class="card stack" novalidate>
    <input type="hidden" name="_csrf" value="${fn:escapeXml(csrfToken)}">
    <label>Name
        <input type="text" name="name" value="${fn:escapeXml(rule.name)}" maxlength="200" required>
        <c:forEach items="${fieldErrors.name}" var="m"><span class="field-error"><c:out value="${m}"/></span></c:forEach>
    </label>
    <label>Type
        <select name="type" required>
            <option value="">Choose…</option>
            <c:forEach items="${ruleTypes}" var="t">
                <option value="${t}" ${rule.type == t ? 'selected' : ''}><c:out value="${t}"/></option>
            </c:forEach>
        </select>
        <span class="hint">THRESHOLD_COUNT: failed logins from one IP · BLOCKED_IP: any log from the IP in the pattern ·
            SENSITIVE_URL: requests whose description contains the pattern</span>
        <c:forEach items="${fieldErrors.type}" var="m"><span class="field-error"><c:out value="${m}"/></span></c:forEach>
    </label>
    <label>Severity of the incidents it raises
        <select name="severity" required>
            <option value="">Choose…</option>
            <c:forEach items="${severities}" var="s">
                <option value="${s}" ${rule.severity == s ? 'selected' : ''}><c:out value="${s}"/></option>
            </c:forEach>
        </select>
        <c:forEach items="${fieldErrors.severity}" var="m"><span class="field-error"><c:out value="${m}"/></span></c:forEach>
    </label>
    <div class="row">
        <label>Threshold
            <input type="number" name="threshold" value="${rule.threshold}" min="1" max="10000" required>
            <c:forEach items="${fieldErrors.threshold}" var="m"><span class="field-error"><c:out value="${m}"/></span></c:forEach>
        </label>
        <label>Time window (minutes)
            <input type="number" name="timeWindowMinutes" value="${rule.timeWindowMinutes}" min="1" max="10080" required>
            <c:forEach items="${fieldErrors.timeWindowMinutes}" var="m"><span class="field-error"><c:out value="${m}"/></span></c:forEach>
        </label>
    </div>
    <label>Pattern
        <input type="text" name="pattern" value="${fn:escapeXml(rule.pattern)}" maxlength="1000" placeholder="203.0.113.7 or /wp-admin">
        <c:forEach items="${fieldErrors.pattern}" var="m"><span class="field-error"><c:out value="${m}"/></span></c:forEach>
        <c:forEach items="${fieldErrors.patternPresentWhenRequired}" var="m"><span class="field-error"><c:out value="${m}"/></span></c:forEach>
    </label>
    <label class="check">
        <input type="checkbox" name="enabled" ${rule.enabled ? 'checked' : ''}> Enabled
    </label>
    <button type="submit"><c:out value="${creating ? 'Create rule' : 'Save changes'}"/></button>
</form>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>
