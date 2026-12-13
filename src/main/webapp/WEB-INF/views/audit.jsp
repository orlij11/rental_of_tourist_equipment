<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Журнал действий"/>
<c:set var="section" value="audit"/>
<c:set var="pagePath" value="/admin/audit"/>
<%@ include file="header.jspf" %>
<section class="panel" aria-label="Действия сотрудников">
    <c:choose>
        <c:when test="${empty events}"><p class="empty-state">На этой странице пока нет действий.</p></c:when>
        <c:otherwise>
            <div class="table-wrap" role="region" aria-label="Действия сотрудников" tabindex="0">
                <table>
                    <thead>
                        <tr><th scope="col">Время</th><th scope="col">Сотрудник</th><th scope="col">Запись</th><th scope="col">Действие</th></tr>
                    </thead>
                    <tbody>
                        <c:forEach var="event" items="${events}">
                            <tr>
                                <td class="nowrap"><c:out value="${event.time}"/></td>
                                <td><c:out value="${event.actor}"/></td>
                                <td>
                                    <c:choose>
                                        <c:when test="${event.entity eq 'clients'}">Клиент</c:when>
                                        <c:when test="${event.entity eq 'equipment'}">Снаряжение</c:when>
                                        <c:otherwise>Выдача</c:otherwise>
                                    </c:choose>
                                    №${event.entityId}
                                </td>
                                <td>
                                    <c:choose>
                                        <c:when test="${event.action eq 'CREATE'}">Создание</c:when>
                                        <c:when test="${event.action eq 'RETURN'}">Возврат</c:when>
                                        <c:otherwise>Исправление</c:otherwise>
                                    </c:choose>
                                    <c:if test="${not empty event.previousDueDate}">
                                        <small>${event.previousDueDate} → ${event.newDueDate}</small>
                                    </c:if>
                                </td>
                            </tr>
                        </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>
    <%@ include file="pagination.jspf" %>
</section>
<%@ include file="footer.jspf" %>
