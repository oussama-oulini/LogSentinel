<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<c:set var="pageTitle" value="Sign in"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<section class="card narrow auth-card">
    <span class="auth-kicker">WELCOME BACK</span>
    <h1>Sign in to your workspace</h1>
    <p class="auth-description">Access your security incidents, detections, and response activity.</p>
    <form method="post" action="${ctx}/login" class="stack">
        <input type="hidden" name="_csrf" value="${fn:escapeXml(csrfToken)}">
        <label>Username
            <input type="text" name="username" value="${fn:escapeXml(username)}"
                   autocomplete="username" required autofocus>
        </label>
        <label>Password
            <input type="password" name="password" autocomplete="current-password" required>
        </label>
        <button type="submit">Sign in</button>
    </form>
</section>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>
