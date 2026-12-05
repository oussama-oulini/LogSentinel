<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<c:set var="creating" value="${empty userId}"/>
<c:set var="pageTitle" value="${creating ? 'New account' : 'Edit account'}"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<p><a href="${ctx}/admin/users">&larr; All users</a></p>
<h1><c:out value="${pageTitle}"/></h1>
<form method="post" action="${ctx}${creating ? '/admin/users/new' : '/admin/users/' += userId += '/edit'}" class="card stack" novalidate>
    <input type="hidden" name="_csrf" value="${fn:escapeXml(csrfToken)}">
    <label>Username
        <input type="text" name="username" value="${fn:escapeXml(form.username)}" minlength="3" maxlength="120"
               autocomplete="off" required>
        <c:forEach items="${fieldErrors.username}" var="m"><span class="field-error"><c:out value="${m}"/></span></c:forEach>
    </label>
    <label>Email
        <input type="email" name="email" value="${fn:escapeXml(form.email)}" maxlength="320" required>
        <c:forEach items="${fieldErrors.email}" var="m"><span class="field-error"><c:out value="${m}"/></span></c:forEach>
    </label>
    <label>Password
        <input type="password" name="password" minlength="8" maxlength="72" autocomplete="new-password"
               ${creating ? 'required' : ''}>
        <span class="hint"><c:out value="${creating ? '8 to 72 characters.' : 'Leave empty to keep the current password.'}"/></span>
        <c:forEach items="${fieldErrors.password}" var="m"><span class="field-error"><c:out value="${m}"/></span></c:forEach>
    </label>
    <label>Role
        <select name="role" required>
            <c:forEach items="${roles}" var="r">
                <option value="${r}" ${form.role == r ? 'selected' : ''}><c:out value="${r}"/></option>
            </c:forEach>
        </select>
        <c:forEach items="${fieldErrors.role}" var="m"><span class="field-error"><c:out value="${m}"/></span></c:forEach>
    </label>
    <label class="check">
        <input type="checkbox" name="active" ${form.active ? 'checked' : ''}> Active
    </label>
    <button type="submit"><c:out value="${creating ? 'Create account' : 'Save changes'}"/></button>
</form>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>
