<%@ page contentType="text/html;charset=UTF-8" %> 
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<html>
<head>
    <title>ToDo List</title>
</head>
<body>

<h2>Nova Tarefa</h2>

<form action="tasks" method="post">
    <input type="text" name="title" required />
    <button type="submit">Salvar</button>
</form>

<h2>Lista de Tarefas</h2>

<p> Quantidade de tasks [<c:out value="${tasks.size()}"/>]</p>

<ul>
   <c:forEach items="${tasks}" var="task">
        <li>${task.title} MM</li>
    </c:forEach> 
</ul>

</body>
</html>