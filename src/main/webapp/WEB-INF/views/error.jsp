<%@ page contentType="text/html; charset=UTF-8" isErrorPage="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%-- Rendered by the container for every error, outside the application filters,
     so it does not rely on the signed-in user. --%>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="status" value="${requestScope['jakarta.servlet.error.status_code']}"/>
<c:choose>
    <c:when test="${not empty requestScope.errorMessage}">
        <c:set var="message" value="${requestScope.errorMessage}"/>
    </c:when>
    <c:when test="${status == 404}"><c:set var="message" value="This page does not exist."/></c:when>
    <c:when test="${status == 403}"><c:set var="message" value="You are not allowed to do this."/></c:when>
    <c:when test="${status == 405}"><c:set var="message" value="This action is not available here."/></c:when>
    <c:when test="${status == 400}"><c:set var="message" value="The request is invalid."/></c:when>
    <c:otherwise><c:set var="message" value="An unexpected error occurred. Please try again later."/></c:otherwise>
</c:choose>
<c:choose>
    <c:when test="${status == 404}"><c:set var="title" value="Not found"/></c:when>
    <c:when test="${status == 403}"><c:set var="title" value="Access denied"/></c:when>
    <c:when test="${status == 400}"><c:set var="title" value="Invalid request"/></c:when>
    <c:when test="${status == 409}"><c:set var="title" value="Action refused"/></c:when>
    <c:when test="${status == 405}"><c:set var="title" value="Method not allowed"/></c:when>
    <c:otherwise><c:set var="title" value="Error"/></c:otherwise>
</c:choose>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title><c:out value="${title}"/> · LogSentinel</title>
    <link rel="stylesheet" href="${ctx}/static/app.css">
</head>
<body>
<header class="topbar"><a class="brand" href="${ctx}/">LogSentinel</a></header>
<main>
    <section class="card narrow">
        <p class="muted">Error <c:out value="${status}"/></p>
        <h1><c:out value="${title}"/></h1>
        <p><c:out value="${message}"/></p>
        <p><a href="${ctx}/">Back to LogSentinel</a></p>
    </section>
</main>
</body>
</html>
