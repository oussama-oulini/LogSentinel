<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<c:set var="pageTitle" value="Incidents"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<div class="page-head">
    <h1>Incidents</h1>
    <c:if test="${me.admin}">
        <a class="button" href="${ctx}/incidents/new">Report an incident</a>
    </c:if>
</div>
<c:if test="${not me.admin}">
    <p class="muted">You see the incidents assigned to you.</p>
</c:if>

<form method="get" action="${ctx}/incidents" class="filters">
    <label>Search
        <input type="search" name="q" value="${fn:escapeXml(param.q)}" placeholder="Title or description">
    </label>
    <label>Status
        <select name="status">
            <option value="">Any</option>
            <c:forEach items="${statuses}" var="s">
                <option value="${s}" ${param.status == s.name() ? 'selected' : ''}><c:out value="${s}"/></option>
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
    <c:if test="${me.admin}">
        <label>Analyst
            <select name="analystId">
                <option value="">Any</option>
                <c:forEach items="${analysts}" var="a">
                    <option value="${a.id}" ${param.analystId == a.id ? 'selected' : ''}><c:out value="${a.username}"/></option>
                </c:forEach>
            </select>
        </label>
    </c:if>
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
    <a href="${ctx}/incidents">Reset</a>
</form>
<c:set var="exportQuery" value="${empty pageContext.request.queryString ? '' : '?' += pageContext.request.queryString}"/>
<p class="export-links">
    <span class="muted">Export these incidents (up to 10,000, newest first):</span>
    <a href="${ctx}/export/incidents.csv${fn:escapeXml(exportQuery)}">CSV</a>
    <a href="${ctx}/export/incidents.pdf${fn:escapeXml(exportQuery)}">PDF</a>
</p>

<p class="muted"><c:out value="${page.totalElements}"/> incident(s)</p>
<table>
    <thead>
    <tr>
        <th>#</th><th>Title</th><th>Severity</th><th>Status</th><th>Source IP</th>
        <th>Analyst</th><th>Created</th>
    </tr>
    </thead>
    <tbody>
    <c:forEach items="${page.content}" var="incident">
        <tr>
            <td><c:out value="${incident.id}"/></td>
            <td><a href="${ctx}/incidents/${incident.id}"><c:out value="${incident.title}"/></a></td>
            <td><span class="badge severity-${ls:css(incident.severity)}"><c:out value="${incident.severity}"/></span></td>
            <td><span class="badge status-${ls:css(incident.status)}"><c:out value="${incident.status}"/></span></td>
            <td><c:out value="${incident.sourceIp}"/></td>
            <td><c:out value="${incident.assignedAnalyst.username}"/></td>
            <td><c:out value="${ls:datetime(incident.createdAt)}"/></td>
        </tr>
    </c:forEach>
    <c:if test="${empty page.content}">
        <tr><td colspan="7" class="muted">No incident matches these filters.</td></tr>
    </c:if>
    </tbody>
</table>

<c:if test="${page.totalPages > 1}">
    <c:url var="previous" value="/incidents">
        <c:forEach items="${paramValues}" var="p">
            <c:if test="${p.key != 'page'}"><c:param name="${p.key}" value="${p.value[0]}"/></c:if>
        </c:forEach>
        <c:param name="page" value="${page.page - 1}"/>
    </c:url>
    <c:url var="next" value="/incidents">
        <c:forEach items="${paramValues}" var="p">
            <c:if test="${p.key != 'page'}"><c:param name="${p.key}" value="${p.value[0]}"/></c:if>
        </c:forEach>
        <c:param name="page" value="${page.page + 1}"/>
    </c:url>
    <nav class="pager">
        <c:if test="${page.hasPrevious}"><a href="${fn:escapeXml(previous)}">&larr; Previous</a></c:if>
        <span>Page <c:out value="${page.page + 1}"/> of <c:out value="${page.totalPages}"/></span>
        <c:if test="${page.hasNext}"><a href="${fn:escapeXml(next)}">Next &rarr;</a></c:if>
    </nav>
</c:if>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>
