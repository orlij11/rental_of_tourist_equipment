<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Ошибка"/>
<c:set var="status" value="${empty errorStatus ? requestScope['jakarta.servlet.error.status_code'] : errorStatus}"/>
<%@ include file="header.jspf" %>
<section class="panel error-panel" aria-labelledby="error-title">
    <h2 id="error-title">Запрос не выполнен · <c:out value="${status}"/></h2>
    <p>
        <c:choose>
            <c:when test="${not empty errorMessage}"><c:out value="${errorMessage}"/></c:when>
            <c:when test="${status eq 404}">Запрошенная страница не найдена.</c:when>
            <c:when test="${status eq 405}">Этот адрес не поддерживает запрошенное действие.</c:when>
            <c:otherwise>Произошла ошибка сервера. Попробуйте ещё раз.</c:otherwise>
        </c:choose>
    </p>
    <c:choose>
        <c:when test="${empty staffName}">
            <c:url var="loginUrl" value="/login"/>
            <a href="${loginUrl}">Ко входу</a>
        </c:when>
        <c:when test="${not empty correctionKind and (status eq 400 or status eq 409)}">
            <c:url var="correctionUrl" value="/admin/correct">
                <c:param name="kind" value="${correctionKind}"/>
                <c:param name="id" value="${correctionId}"/>
            </c:url>
            <a href="<c:out value='${correctionUrl}'/>">Открыть актуальную запись</a>
        </c:when>
        <c:when test="${errorServlet eq '/clients'}"><a href="${clientsUrl}">К клиентам</a></c:when>
        <c:when test="${errorServlet eq '/equipment'}"><a href="${equipmentUrl}">К снаряжению</a></c:when>
        <c:otherwise><a href="${rentalsUrl}">К журналу выдач</a></c:otherwise>
    </c:choose>
</section>
<%@ include file="footer.jspf" %>
