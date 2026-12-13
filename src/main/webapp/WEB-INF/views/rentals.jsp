<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Выдачи"/>
<c:set var="section" value="rentals"/>
<c:set var="pagePath" value="/rentals"/>
<%@ include file="header.jspf" %>
<c:url var="overdueUrl" value="/rentals"><c:param name="overdue" value="1"/></c:url>
<c:url var="returnUrl" value="/rentals/return"/>
<section class="panel issue-panel" aria-labelledby="issue-title">
    <h2 id="issue-title">Оформить выдачу</h2>
    <c:if test="${moreOptions or not empty clientQ or not empty equipmentQ}">
        <form class="filters" method="get" action="${rentalsUrl}">
            <c:if test="${overdue}"><input type="hidden" name="overdue" value="1"></c:if>
            <label>Найти клиента <input type="search" name="clientQ" maxlength="100" value="<c:out value='${clientQ}'/>"></label>
            <label>Найти снаряжение <input type="search" name="equipmentQ" maxlength="100" value="<c:out value='${equipmentQ}'/>"></label>
            <button type="submit">Обновить список</button>
        </form>
    </c:if>
    <c:choose>
        <c:when test="${(empty clients and not empty clientQ) or (empty availableEquipment and not empty equipmentQ)}">
            <p class="empty-state">По запросу нет клиентов или свободного снаряжения.</p>
        </c:when>
        <c:when test="${empty clients}">
            <p class="empty-state">
                Для выдачи нужен клиент и предмет снаряжения.
                <a href="${clientsUrl}">Добавить клиента</a>
            </p>
        </c:when>
        <c:when test="${empty availableEquipment}">
            <p class="empty-state">Свободного снаряжения сейчас нет. <a href="${equipmentUrl}">Открыть инвентарь</a></p>
        </c:when>
        <c:otherwise>
            <form class="issue-form" action="${rentalsUrl}" method="post">
                <%@ include file="csrf.jspf" %>
                <label>Клиент
                    <select name="clientId" required>
                        <option value="" selected disabled>Выберите клиента</option>
                        <c:forEach var="client" items="${clients}">
                            <option value="${client.id}"><c:out value="${client.fullName}"/> · <c:out value="${client.phone}"/></option>
                        </c:forEach>
                    </select>
                </label>
                <label>Снаряжение
                    <select name="equipmentId" required>
                        <option value="" selected disabled>Выберите снаряжение</option>
                        <c:forEach var="item" items="${availableEquipment}">
                            <option value="${item.id}"><c:out value="${item.name}"/> · <c:out value="${item.inventoryNumber}"/></option>
                        </c:forEach>
                    </select>
                </label>
                <label>Дата выдачи <input type="date" name="issueDate" value="${today}" max="${today}" required></label>
                <label>Плановый возврат <input type="date" name="plannedReturnDate" required></label>
                <button type="submit">Выдать</button>
            </form>
        </c:otherwise>
    </c:choose>
</section>
<section class="panel" aria-labelledby="rental-list-title">
    <h2 id="rental-list-title">Журнал выдач</h2>
    <nav class="list-filters" aria-label="Фильтр выдач">
        <a href="${rentalsUrl}" aria-current="${overdue ? 'false' : 'page'}">Все выдачи</a>
        <a href="<c:out value='${overdueUrl}'/>" aria-current="${overdue ? 'page' : 'false'}">Просроченные</a>
    </nav>
    <c:choose>
        <c:when test="${empty rentals}">
            <p class="empty-state">На этой странице выдач нет.</p>
        </c:when>
        <c:otherwise>
            <div class="table-wrap" role="region" aria-labelledby="rental-list-title" tabindex="0">
                <table class="rental-table">
                    <thead>
                        <tr>
                            <th scope="col">№</th>
                            <th scope="col">Клиент</th>
                            <th scope="col">Снаряжение</th>
                            <th scope="col">Выдано</th>
                            <th scope="col">Возврат по плану</th>
                            <th scope="col">Статус</th>
                            <th scope="col">Фактический возврат</th>
                            <c:if test="${admin}"><th scope="col">Действия</th></c:if>
                        </tr>
                    </thead>
                    <tbody>
                        <c:forEach var="rental" items="${rentals}">
                            <tr>
                                <td>${rental.id}</td>
                                <td><c:out value="${rental.client.fullName}"/></td>
                                <td>
                                    <c:out value="${rental.equipment.name}"/>
                                    <small><c:out value="${rental.equipment.inventoryNumber}"/></small>
                                </td>
                                <td class="nowrap">${rental.issueDate}</td>
                                <td class="nowrap">${rental.plannedReturnDate}</td>
                                <c:choose>
                                    <c:when test="${rental.status eq 'ACTIVE'}">
                                        <td>
                                            <c:choose>
                                                <c:when test="${rental.plannedReturnDate lt today}"><span class="status overdue">Просрочено</span></c:when>
                                                <c:otherwise><span class="status active">На руках</span></c:otherwise>
                                            </c:choose>
                                        </td>
                                        <td>
                                            <form class="return-form" action="${returnUrl}" method="post">
                                                <%@ include file="csrf.jspf" %>
                                                <input type="hidden" name="rentalId" value="${rental.id}">
                                                <input type="date" name="actualReturnDate" value="${today}"
                                                       min="${rental.issueDate}" max="${today}" required
                                                       aria-label="Дата возврата выдачи №${rental.id}">
                                                <button type="submit">Вернуть</button>
                                            </form>
                                        </td>
                                    </c:when>
                                    <c:otherwise>
                                        <td><span class="status returned">Возвращено</span></td>
                                        <td class="nowrap">${rental.actualReturnDate}</td>
                                    </c:otherwise>
                                </c:choose>
                                <c:if test="${admin}">
                                    <c:url var="editUrl" value="/admin/correct">
                                        <c:param name="kind" value="rentals"/>
                                        <c:param name="id" value="${rental.id}"/>
                                    </c:url>
                                    <td><a href="<c:out value='${editUrl}'/>">Исправить срок</a></td>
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
<%@ include file="footer.jspf" %>
