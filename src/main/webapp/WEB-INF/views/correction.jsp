<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Исправить запись №${recordId}"/>
<c:set var="section" value="${kind}"/>
<%@ include file="header.jspf" %>
<c:url var="saveUrl" value="/admin/correct"/>
<c:url var="backUrl" value="/${kind}"/>
<section class="panel form-panel" aria-label="Изменение записи">
    <form class="stack" action="${saveUrl}" method="post">
        <%@ include file="csrf.jspf" %>
        <input type="hidden" name="kind" value="${kind}">
        <input type="hidden" name="id" value="${recordId}">
        <input type="hidden" name="recordVersion" value="${recordVersion}">
        <c:choose>
            <c:when test="${kind eq 'clients'}">
                <label>ФИО <input name="fullName" value="<c:out value='${client.fullName}'/>" maxlength="160" required></label>
                <label>Телефон <input type="tel" name="phone" value="<c:out value='${client.phone}'/>" maxlength="40" required></label>
            </c:when>
            <c:when test="${kind eq 'equipment'}">
                <label>Название <input name="name" value="<c:out value='${item.name}'/>" maxlength="160" required></label>
                <label>Инвентарный номер <input name="inventoryNumber" value="<c:out value='${item.inventoryNumber}'/>" maxlength="80" required></label>
            </c:when>
            <c:otherwise>
                <label>Плановая дата возврата
                    <input type="date" name="plannedReturnDate" min="${rental.issueDate}" value="${rental.plannedReturnDate}" required>
                </label>
            </c:otherwise>
        </c:choose>
        <button type="submit">Сохранить</button>
        <a href="${backUrl}">Отмена</a>
    </form>
</section>
<%@ include file="footer.jspf" %>
