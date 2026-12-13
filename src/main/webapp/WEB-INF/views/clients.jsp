<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Клиенты"/>
<c:set var="section" value="clients"/>
<c:set var="pagePath" value="/clients"/>
<%@ include file="header.jspf" %>
<div class="page-grid">
    <section class="panel" aria-labelledby="client-list-title">
        <h2 id="client-list-title">Список клиентов</h2>
        <form class="filters" action="${clientsUrl}" method="get">
            <label>ФИО или телефон <input type="search" name="q" maxlength="100" value="<c:out value='${q}'/>"></label>
            <button type="submit">Найти</button>
            <c:if test="${not empty q}"><a href="${clientsUrl}">Сбросить</a></c:if>
        </form>
        <c:choose>
            <c:when test="${empty clients}">
                <p class="empty-state">Клиенты не найдены.</p>
            </c:when>
            <c:otherwise>
                <div class="table-wrap" role="region" aria-labelledby="client-list-title" tabindex="0">
                    <table>
                        <thead>
                            <tr><th scope="col">№</th><th scope="col">ФИО</th><th scope="col">Телефон</th><c:if test="${admin}"><th scope="col">Действия</th></c:if></tr>
                        </thead>
                        <tbody>
                            <c:forEach var="client" items="${clients}">
                                <tr>
                                    <td>${client.id}</td>
                                    <td><c:out value="${client.fullName}"/></td>
                                    <td class="nowrap"><c:out value="${client.phone}"/></td>
                                    <c:if test="${admin}">
                                        <c:url var="editUrl" value="/admin/correct">
                                            <c:param name="kind" value="clients"/>
                                            <c:param name="id" value="${client.id}"/>
                                        </c:url>
                                        <td><a href="<c:out value='${editUrl}'/>">Исправить</a></td>
                                    </c:if>
                                </tr>
                            </c:forEach>
                        </tbody>
                    </table>
                </div>
            </c:otherwise>
        </c:choose>
        <%@ include file="pagination.jspf" %>
    </section>
    <section class="panel" aria-labelledby="client-form-title">
        <h2 id="client-form-title">Новый клиент</h2>
        <form class="stack" action="${clientsUrl}" method="post">
            <%@ include file="csrf.jspf" %>
            <label>ФИО <input name="fullName" autocomplete="name" maxlength="160" required></label>
            <label>Телефон <input type="tel" name="phone" autocomplete="tel" maxlength="40" placeholder="+7 (900) 123-45-67" required></label>
            <button type="submit">Добавить клиента</button>
        </form>
    </section>
</div>
<%@ include file="footer.jspf" %>
