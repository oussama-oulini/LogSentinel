<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<c:set var="pageTitle" value="Users"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<div class="page-head">
    <h1>Users</h1>
    <a class="button" href="${ctx}/admin/users/new">New account</a>
</div>
<table>
    <thead>
    <tr><th>Username</th><th>Email</th><th>Role</th><th>State</th><th>Created</th><th></th></tr>
    </thead>
    <tbody>
    <c:forEach items="${users}" var="u">
        <tr class="${u.active ? '' : 'disabled'}">
            <td><c:out value="${u.username}"/></td>
            <td><c:out value="${u.email}"/></td>
            <td><c:out value="${u.role.name}"/></td>
            <td><c:out value="${u.active ? 'Active' : 'Disabled'}"/></td>
            <td><c:out value="${ls:datetime(u.createdAt)}"/></td>
            <td class="row-actions">
                <a href="${ctx}/admin/users/${u.id}/edit">Edit</a>
                <c:if test="${u.id != me.id}">
                    <form method="post" action="${ctx}/admin/users/${u.id}/${u.active ? 'disable' : 'enable'}" class="inline">
                        <input type="hidden" name="_csrf" value="${fn:escapeXml(csrfToken)}">
                        <button type="submit" class="link"><c:out value="${u.active ? 'Disable' : 'Enable'}"/></button>
                    </form>
                    <form method="post" action="${ctx}/admin/users/${u.id}/delete" class="inline"
                          data-confirm="Delete this account? Accounts with incidents or notes can only be disabled.">
                        <input type="hidden" name="_csrf" value="${fn:escapeXml(csrfToken)}">
                        <button type="submit" class="link danger">Delete</button>
                    </form>
                </c:if>
            </td>
        </tr>
    </c:forEach>
    </tbody>
</table>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>
