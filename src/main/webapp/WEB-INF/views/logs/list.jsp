<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<c:set var="pageTitle" value="Security logs"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<div class="page-head">
    <h1>Security logs</h1>
    <c:if test="${me.admin}">
        <a class="button" href="${ctx}/logs/import">Import a log file</a>
    </c:if>
</div>

<form method="get" action="${ctx}/logs" class="filters">
    <label>Search
        <input type="search" name="q" value="${fn:escapeXml(param.q)}" placeholder="Raw line, description, user">
    </label>
    <label>Type
        <select name="type">
            <option value="">Any</option>
            <c:forEach items="${logTypes}" var="t">
                <option value="${t}" ${param.type == t.name() ? 'selected' : ''}><c:out value="${t}"/></option>
            </c:forEach>
        </select>
    </label>
    <label>Severity
        <select name="severity">
            <option value="">Any</option>
            <c:forEach items="${severities}" var="s">
                <option value="${s}" ${param.severity == s.name() ? 'selected' : ''}><c:out value="${s}"/></option>
            </c:forEach>
        </select>
    </label>
    <label>Source IP
        <input type="text" name="ip" value="${fn:escapeXml(param.ip)}">
    </label>
    <label>From
        <input type="date" name="from" value="${fn:escapeXml(param.from)}">
    </label>
    <label>To
        <input type="date" name="to" value="${fn:escapeXml(param.to)}">
    </label>
    <button type="submit">Filter</button>
    <a href="${ctx}/logs">Reset</a>
</form>
<c:set var="exportQuery" value="${empty pageContext.request.queryString ? '' : '?' += pageContext.request.queryString}"/>
<p class="export-links">
    <span class="muted">Export these logs (up to 10,000, newest first):</span>
    <a href="${ctx}/export/logs.csv${fn:escapeXml(exportQuery)}">CSV</a>
    <a href="${ctx}/export/logs.pdf${fn:escapeXml(exportQuery)}">PDF</a>
</p>

<table class="logs">
    <thead>
    <tr><th>Occurred</th><th>Type</th><th>Severity</th><th>Source IP</th><th>User</th><th>Source</th><th>Line</th>
        <c:if test="${me.admin}"><th></th></c:if></tr>
    </thead>
    <tbody>
    <c:forEach items="${logs}" var="log">
        <tr>
            <td class="nowrap"><c:out value="${ls:datetime(log.occurredAt)}"/></td>
            <td><c:out value="${log.type}"/></td>
            <td><span class="badge severity-${ls:css(log.severity)}"><c:out value="${log.severity}"/></span></td>
            <td><c:out value="${log.sourceIp}"/></td>
            <td><c:out value="${log.username}"/></td>
            <td><c:out value="${log.source}"/></td>
            <td><code class="raw"><c:out value="${log.rawLine}"/></code></td>
            <c:if test="${me.admin}">
                <td>
                    <form method="post" action="${ctx}/logs/${log.id}/delete" class="inline" data-confirm="Delete this log line?">
                        <input type="hidden" name="_csrf" value="${fn:escapeXml(csrfToken)}">
                        <button type="submit" class="link danger">Delete</button>
                    </form>
                </td>
            </c:if>
        </tr>
    </c:forEach>
    <c:if test="${empty logs}">
        <tr><td colspan="8" class="muted">No log matches these filters.</td></tr>
    </c:if>
    </tbody>
</table>

<c:url var="previous" value="/logs">
    <c:forEach items="${paramValues}" var="p">
        <c:if test="${p.key != 'page'}"><c:param name="${p.key}" value="${p.value[0]}"/></c:if>
    </c:forEach>
    <c:param name="page" value="${pageNumber - 1}"/>
</c:url>
<c:url var="next" value="/logs">
    <c:forEach items="${paramValues}" var="p">
        <c:if test="${p.key != 'page'}"><c:param name="${p.key}" value="${p.value[0]}"/></c:if>
    </c:forEach>
    <c:param name="page" value="${pageNumber + 1}"/>
</c:url>
<nav class="pager">
    <c:if test="${pageNumber > 0}"><a href="${fn:escapeXml(previous)}">&larr; Previous</a></c:if>
    <span>Page <c:out value="${pageNumber + 1}"/></span>
    <c:if test="${hasNext}"><a href="${fn:escapeXml(next)}">Next &rarr;</a></c:if>
</nav>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>
