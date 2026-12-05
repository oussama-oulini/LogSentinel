<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<c:set var="pageTitle" value="Dashboard"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<c:set var="d" value="${dashboard}"/>
<div class="page-head">
    <h1>Dashboard</h1>
    <div class="export-links">
        <span class="muted">Export incidents:</span>
        <a href="${ctx}/export/incidents.csv">CSV</a>
        <a href="${ctx}/export/incidents.pdf">PDF</a>
    </div>
</div>
<p class="muted">
    <c:out value="${d.allIncidents ? 'All incidents' : 'Incidents assigned to you'}"/> ·
    logs and detections for everyone · updated <c:out value="${ls:datetime(d.generatedAt)}"/>
</p>

<section class="tiles" aria-label="Key figures">
    <a class="tile" href="${ctx}/incidents">
        <span class="tile-label">Unresolved incidents</span>
        <span class="tile-value"><c:out value="${d.openIncidents}"/></span>
    </a>
    <div class="tile">
        <span class="tile-label">Critical, unresolved</span>
        <span class="tile-value"><c:out value="${d.criticalOpen}"/></span>
    </div>
    <div class="tile">
        <span class="tile-label">Resolved, last 30 days</span>
        <span class="tile-value"><c:out value="${d.resolvedLast30Days}"/></span>
    </div>
    <div class="tile">
        <span class="tile-label">Mean time to resolve</span>
        <span class="tile-value"><c:out value="${d.meanTimeToResolve}"/></span>
    </div>
    <a class="tile" href="${ctx}/logs">
        <span class="tile-label">Log lines, last 24 h</span>
        <span class="tile-value"><c:out value="${d.logsLast24Hours}"/></span>
    </a>
    <div class="tile">
        <span class="tile-label">Security events, last 24 h</span>
        <span class="tile-value"><c:out value="${d.eventsLast24Hours}"/></span>
    </div>
</section>

<div class="charts">
    <section class="card chart-card wide">
        <h2>Incidents created per day <span class="muted">(last 30 days, UTC)</span></h2>
        <div class="chart-box">
            <canvas data-chart="${fn:escapeXml(trendChart)}" role="img"
                    aria-label="Column chart of incidents created per day over the last 30 days"></canvas>
        </div>
        <details>
            <summary>Data table</summary>
            <table class="compact">
                <thead><tr><th>Day</th><th>Incidents</th></tr></thead>
                <tbody>
                <c:forEach items="${d.incidentsPerDay}" var="row">
                    <tr><td><c:out value="${row.day}"/></td><td><c:out value="${row.count}"/></td></tr>
                </c:forEach>
                </tbody>
            </table>
        </details>
    </section>

    <section class="card chart-card">
        <h2>Incidents by status</h2>
        <div class="chart-box short">
            <canvas data-chart="${fn:escapeXml(statusChart)}" role="img"
                    aria-label="Bar chart of incidents by status"></canvas>
        </div>
        <details>
            <summary>Data table</summary>
            <table class="compact">
                <thead><tr><th>Status</th><th>Incidents</th></tr></thead>
                <tbody>
                <c:forEach items="${d.incidentsByStatus}" var="row">
                    <tr><td><c:out value="${row.key}"/></td><td><c:out value="${row.value}"/></td></tr>
                </c:forEach>
                </tbody>
            </table>
        </details>
    </section>

    <section class="card chart-card">
        <h2>Unresolved incidents by severity</h2>
        <div class="chart-box short">
            <canvas data-chart="${fn:escapeXml(severityChart)}" role="img"
                    aria-label="Bar chart of unresolved incidents by severity, from low to critical"></canvas>
        </div>
        <details>
            <summary>Data table</summary>
            <table class="compact">
                <thead><tr><th>Severity</th><th>Incidents</th></tr></thead>
                <tbody>
                <c:forEach items="${d.openBySeverity}" var="row">
                    <tr><td><c:out value="${row.key}"/></td><td><c:out value="${row.value}"/></td></tr>
                </c:forEach>
                </tbody>
            </table>
        </details>
    </section>

    <section class="card chart-card">
        <h2>Top source IPs <span class="muted">(incidents)</span></h2>
        <c:choose>
            <c:when test="${empty d.topSourceIps}"><p class="muted">No incident with a source IP yet.</p></c:when>
            <c:otherwise>
                <div class="chart-box">
                    <canvas data-chart="${fn:escapeXml(ipChart)}" role="img"
                            aria-label="Bar chart of the source IPs with the most incidents"></canvas>
                </div>
                <details>
                    <summary>Data table</summary>
                    <table class="compact">
                        <thead><tr><th>Source IP</th><th>Incidents</th></tr></thead>
                        <tbody>
                        <c:forEach items="${d.topSourceIps}" var="row">
                            <tr>
                                <td><a href="${ctx}/incidents?ip=${fn:escapeXml(row.label)}"><c:out value="${row.label}"/></a></td>
                                <td><c:out value="${row.count}"/></td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>
                </details>
            </c:otherwise>
        </c:choose>
    </section>

    <section class="card chart-card">
        <h2>Most triggered rules <span class="muted">(events, last 30 days)</span></h2>
        <c:choose>
            <c:when test="${empty d.topRules}"><p class="muted">No detection in the last 30 days.</p></c:when>
            <c:otherwise>
                <div class="chart-box">
                    <canvas data-chart="${fn:escapeXml(ruleChart)}" role="img"
                            aria-label="Bar chart of the detection rules that raised the most events"></canvas>
                </div>
                <details>
                    <summary>Data table</summary>
                    <table class="compact">
                        <thead><tr><th>Rule</th><th>Events</th></tr></thead>
                        <tbody>
                        <c:forEach items="${d.topRules}" var="row">
                            <tr><td><c:out value="${row.label}"/></td><td><c:out value="${row.count}"/></td></tr>
                        </c:forEach>
                        </tbody>
                    </table>
                </details>
            </c:otherwise>
        </c:choose>
    </section>

    <section class="card chart-card">
        <h2>Log lines by type <span class="muted">(last 7 days)</span></h2>
        <div class="chart-box short">
            <canvas data-chart="${fn:escapeXml(logTypeChart)}" role="img"
                    aria-label="Bar chart of log lines by type over the last 7 days"></canvas>
        </div>
        <details>
            <summary>Data table</summary>
            <table class="compact">
                <thead><tr><th>Type</th><th>Log lines</th></tr></thead>
                <tbody>
                <c:forEach items="${d.logsByTypeLast7Days}" var="row">
                    <tr><td><c:out value="${row.key}"/></td><td><c:out value="${row.value}"/></td></tr>
                </c:forEach>
                </tbody>
            </table>
        </details>
    </section>
</div>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>
