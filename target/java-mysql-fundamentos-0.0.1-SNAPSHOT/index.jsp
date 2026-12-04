<%-- <%@ page contentType="text/html;charset=UTF-8" %> --%>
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

<ul>
   <%--  <c:forEach items="${tasks}" var="task">
        <li>${task.title}</li>
    </c:forEach> --%>
</ul>

</body>
</html>