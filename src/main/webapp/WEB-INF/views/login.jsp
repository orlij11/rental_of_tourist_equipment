<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Вход для сотрудников"/>
<%@ include file="header.jspf" %>
<c:url var="loginUrl" value="/login"/>
<section class="panel form-panel" aria-label="Вход для сотрудников">
    <c:if test="${not empty loginError}">
        <p class="form-error" role="alert"><c:out value="${loginError}"/></p>
    </c:if>
    <form class="stack" action="${loginUrl}" method="post">
        <%@ include file="csrf.jspf" %>
        <label>Логин <input name="username" autocomplete="username" maxlength="48" required></label>
        <label>Пароль <input name="password" type="password" autocomplete="current-password" maxlength="256" required></label>
        <button type="submit">Войти</button>
    </form>
</section>
<%@ include file="footer.jspf" %>
