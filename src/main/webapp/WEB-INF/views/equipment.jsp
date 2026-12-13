<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Снаряжение"/>
<c:set var="section" value="equipment"/>
<c:set var="pagePath" value="/equipment"/>
<%@ include file="header.jspf" %>
<div class="page-grid">
    <section class="panel" aria-labelledby="inventory-title">
        <h2 id="inventory-title">Инвентарь</h2>
        <form class="filters" action="${equipmentUrl}" method="get">
            <label>Название или инвентарный номер <input type="search" name="q" maxlength="100" value="<c:out value='${q}'/>"></label>
            <button type="submit">Найти</button>
            <c:if test="${not empty q}"><a href="${equipmentUrl}">Сбросить</a></c:if>
        </form>
        <c:choose>
            <c:when test="${empty equipment}">
                <p class="empty-state">Снаряжение не найдено.</p>
            </c:when>
            <c:otherwise>
                <div class="table-wrap" role="region" aria-labelledby="inventory-title" tabindex="0">
                    <table>
                        <thead>
                            <tr><th scope="col">№</th><th scope="col">Название</th><th scope="col">Инвентарный номер</th><c:if test="${admin}"><th scope="col">Действия</th></c:if></tr>
                        </thead>
                        <tbody>
                            <c:forEach var="item" items="${equipment}">
                                <tr>
                                    <td>${item.id}</td>
                                    <td><c:out value="${item.name}"/></td>
                                    <td><c:out value="${item.inventoryNumber}"/></td>
                                    <c:if test="${admin}">
                                        <c:url var="editUrl" value="/admin/correct">
                                            <c:param name="kind" value="equipment"/>
                                            <c:param name="id" value="${item.id}"/>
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
    <section class="panel" aria-labelledby="equipment-form-title">
        <h2 id="equipment-form-title">Новое снаряжение</h2>
        <form class="stack" action="${equipmentUrl}" method="post">
            <%@ include file="csrf.jspf" %>
            <label>Название <input name="name" maxlength="160" required></label>
            <label>Инвентарный номер <input name="inventoryNumber" maxlength="80" required></label>
            <button type="submit">Добавить снаряжение</button>
        </form>
    </section>
</div>
<%@ include file="footer.jspf" %>
