<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<c:set var="pageTitle" value="Import a log file"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<p><a href="${ctx}/logs">&larr; Security logs</a></p>
<h1>Import a log file</h1>
<form method="post" action="${ctx}/logs/import" enctype="multipart/form-data" class="card stack">
    <input type="hidden" name="_csrf" value="${fn:escapeXml(csrfToken)}">
    <label>Format
        <select name="source" required>
            <option value="ssh">SSH authentication log (auth.log, secure)</option>
            <option value="apache">Apache / Nginx access log</option>
        </select>
    </label>
    <label>File (10 MB max)
        <input type="file" name="file" accept=".log,.txt,text/plain" required>
    </label>
    <p class="hint">Every recognized line is stored and checked against the enabled detection rules.
        Lines are processed in time order; the import is all or nothing.</p>
    <button type="submit">Import</button>
</form>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>
