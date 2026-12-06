<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<c:set var="pageTitle" value="Detection rules"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<div class="page-head">
    <h1>Detection rules</h1>
    <c:if test="${me.admin}">
        <a class="button" href="${ctx}/rules/new">New rule</a>
    </c:if>
</div>
<table>
    <thead>
    <tr>
        <th>Name</th><th>Type</th><th>Severity</th><th>Threshold</th><th>Window</th>
        <th>Pattern</th><th>State</th><c:if test="${me.admin}"><th></th></c:if>
    </tr>
    </thead>
    <tbody>
    <c:forEach items="${rules}" var="rule">
        <tr class="${rule.enabled ? '' : 'disabled'}">
            <td><c:out value="${rule.name}"/></td>
            <td><c:out value="${rule.type}"/></td>
            <td><span class="badge severity-${ls:css(rule.severity)}"><c:out value="${rule.severity}"/></span></td>
            <td><c:out value="${rule.threshold}"/></td>
            <td><c:out value="${rule.timeWindowMinutes}"/> min</td>
            <td><code><c:out value="${rule.pattern}"/></code></td>
            <td><c:out value="${rule.enabled ? 'Enabled' : 'Disabled'}"/></td>
            <c:if test="${me.admin}">
                <td class="row-actions">
                    <a href="${ctx}/rules/${rule.id}/edit">Edit</a>
                    <form method="post" action="${ctx}/rules/${rule.id}/${rule.enabled ? 'disable' : 'enable'}" class="inline">
                        <input type="hidden" name="_csrf" value="${fn:escapeXml(csrfToken)}">
                        <button type="submit" class="link"><c:out value="${rule.enabled ? 'Disable' : 'Enable'}"/></button>
                    </form>
                    <form method="post" action="${ctx}/rules/${rule.id}/delete" class="inline"
                          data-confirm="Delete this rule? Rules that already raised events can only be disabled.">
                        <input type="hidden" name="_csrf" value="${fn:escapeXml(csrfToken)}">
                        <button type="submit" class="link danger">Delete</button>
                    </form>
                </td>
            </c:if>
        </tr>
    </c:forEach>
    <c:if test="${empty rules}">
        <tr><td colspan="8" class="muted">No detection rule yet.</td></tr>
    </c:if>
    </tbody>
</table>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>
