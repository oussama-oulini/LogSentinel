<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<c:set var="pageTitle" value="Incident #${incident.id}"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<c:set var="resolved" value="${incident.status == 'RESOLVED'}"/>
<c:set var="owner" value="${incident.assignedAnalyst.id == me.id}"/>
<p><a href="${ctx}/incidents">&larr; All incidents</a></p>
<div class="page-head">
    <h1>#<c:out value="${incident.id}"/> · <c:out value="${incident.title}"/></h1>
    <c:if test="${not resolved}">
        <a class="button secondary" href="${ctx}/incidents/${incident.id}/edit">Edit</a>
    </c:if>
</div>

<section class="card">
    <dl class="facts">
        <dt>Status</dt>
        <dd><span class="badge status-${ls:css(incident.status)}"><c:out value="${incident.status}"/></span></dd>
        <dt>Severity</dt>
        <dd><span class="badge severity-${ls:css(incident.severity)}"><c:out value="${incident.severity}"/></span></dd>
        <dt>Source IP</dt><dd><c:out value="${incident.sourceIp}" default="—"/></dd>
        <dt>Detection rule</dt><dd><c:out value="${incident.rule.name}" default="Reported manually"/></dd>
        <dt>Assigned analyst</dt><dd><c:out value="${incident.assignedAnalyst.username}" default="—"/></dd>
        <dt>Created</dt><dd><c:out value="${ls:datetime(incident.createdAt)}"/></dd>
        <c:if test="${resolved}">
            <dt>Resolved</dt><dd><c:out value="${ls:datetime(incident.resolvedAt)}"/></dd>
        </c:if>
    </dl>
    <c:if test="${not empty incident.description}">
        <p class="pre"><c:out value="${incident.description}"/></p>
    </c:if>
</section>

<c:if test="${not resolved}">
    <section class="card actions">
        <h2>Actions</h2>
        <c:forEach items="${nextStatuses}" var="next">
            <form method="post" action="${ctx}/incidents/${incident.id}/status" class="inline">
                <input type="hidden" name="_csrf" value="${fn:escapeXml(csrfToken)}">
                <input type="hidden" name="status" value="${next}">
                <button type="submit">Move to <c:out value="${next}"/></button>
            </form>
        </c:forEach>
        <c:if test="${me.admin}">
            <form method="post" action="${ctx}/incidents/${incident.id}/assign" class="inline">
                <input type="hidden" name="_csrf" value="${fn:escapeXml(csrfToken)}">
                <label>Reassign to
                    <select name="analystId" required>
                        <c:forEach items="${analysts}" var="a">
                            <option value="${a.id}" ${a.id == incident.assignedAnalyst.id ? 'selected' : ''}><c:out value="${a.username}"/></option>
                        </c:forEach>
                    </select>
                </label>
                <button type="submit" class="secondary">Reassign</button>
            </form>
        </c:if>
        <c:if test="${incident.severity == 'CRITICAL' and incident.status == 'IN_PROGRESS' and not me.admin}">
            <p class="muted">A CRITICAL incident goes through an administrator review before resolution.</p>
        </c:if>
    </section>
</c:if>
<c:if test="${me.admin and incident.status != 'IN_PROGRESS' and incident.status != 'UNDER_REVIEW'}">
    <form method="post" action="${ctx}/incidents/${incident.id}/delete" class="danger-zone"
          data-confirm="Delete this incident with its notes and history?">
        <input type="hidden" name="_csrf" value="${fn:escapeXml(csrfToken)}">
        <button type="submit" class="danger">Delete incident</button>
    </form>
</c:if>

<section class="card" id="notes">
    <h2>Investigation notes</h2>
    <c:forEach items="${notes}" var="note">
        <article class="note">
            <p class="muted">
                <c:out value="${note.author.username}"/> · <c:out value="${ls:datetime(note.createdAt)}"/>
                <c:if test="${note.updatedAt != note.createdAt}"> (edited <c:out value="${ls:datetime(note.updatedAt)}"/>)</c:if>
            </p>
            <p class="pre"><c:out value="${note.content}"/></p>
            <c:if test="${not resolved and (me.admin or note.author.id == me.id)}">
                <details>
                    <summary>Edit or delete</summary>
                    <form method="post" action="${ctx}/notes/${note.id}/edit" class="stack">
                        <input type="hidden" name="_csrf" value="${fn:escapeXml(csrfToken)}">
                        <input type="hidden" name="incidentId" value="${incident.id}">
                        <textarea name="content" rows="3" required maxlength="10000"><c:out value="${note.content}"/></textarea>
                        <button type="submit" class="secondary">Save note</button>
                    </form>
                    <form method="post" action="${ctx}/notes/${note.id}/delete" data-confirm="Delete this note?">
                        <input type="hidden" name="_csrf" value="${fn:escapeXml(csrfToken)}">
                        <input type="hidden" name="incidentId" value="${incident.id}">
                        <button type="submit" class="danger">Delete note</button>
                    </form>
                </details>
            </c:if>
        </article>
    </c:forEach>
    <c:if test="${empty notes}"><p class="muted">No note yet. A note is required before resolution.</p></c:if>
    <c:if test="${not resolved}">
        <form method="post" action="${ctx}/incidents/${incident.id}/notes" class="stack">
            <input type="hidden" name="_csrf" value="${fn:escapeXml(csrfToken)}">
            <label>New note
                <textarea name="content" rows="4" required maxlength="10000"></textarea>
            </label>
            <button type="submit">Add note</button>
        </form>
    </c:if>
</section>

<section class="card">
    <h2>Security events (<c:out value="${fn:length(incident.events)}"/>)</h2>
    <table>
        <thead><tr><th>Detected</th><th>Rule</th><th>Severity</th><th>Source IP</th><th>Description</th></tr></thead>
        <tbody>
        <c:forEach items="${incident.events}" var="event">
            <tr>
                <td><c:out value="${ls:datetime(event.detectedAt)}"/></td>
                <td><c:out value="${event.rule.name}"/></td>
                <td><span class="badge severity-${ls:css(event.severity)}"><c:out value="${event.severity}"/></span></td>
                <td><c:out value="${event.sourceIp}"/></td>
                <td><c:out value="${event.description}"/></td>
            </tr>
        </c:forEach>
        <c:if test="${empty incident.events}">
            <tr><td colspan="5" class="muted">No detection event (incident reported manually).</td></tr>
        </c:if>
        </tbody>
    </table>
</section>

<section class="card">
    <h2>History</h2>
    <ol class="timeline">
        <c:forEach items="${history}" var="h">
            <li>
                <span class="muted"><c:out value="${ls:datetime(h.changedAt)}"/></span>
                <c:choose>
                    <c:when test="${empty h.previousStatus}">Created as <c:out value="${h.newStatus}"/></c:when>
                    <c:when test="${h.previousStatus != h.newStatus}"><c:out value="${h.previousStatus}"/> &rarr; <c:out value="${h.newStatus}"/></c:when>
                </c:choose>
                <c:if test="${not empty h.comment}"> — <c:out value="${h.comment}"/></c:if>
                <span class="muted">by <c:out value="${empty h.changedBy ? 'system' : h.changedBy}"/></span>
            </li>
        </c:forEach>
    </ol>
</section>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>
