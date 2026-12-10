<%@ page pageEncoding="UTF-8" %>
<%@ include file="cabecalho.jspf" %>
<main class="entrar">
	<section class="cartao entrar-cartao">
		<h1>Quem está usando?</h1>
		<p class="suave">Escolha seu usuário para ver a agenda das salas.</p>
		<form method="post" action="${raiz}/entrar" class="lista-usuarios">
			<c:forEach var="u" items="${usuarios}">
				<button type="submit" name="usuarioId" value="${u.id}" class="usuario-opcao">
					<span class="avatar avatar-grande" aria-hidden="true">${fn:escapeXml(fn:substring(u.nome, 0, 1))}</span>
					<span class="usuario-dados">
						<strong><c:out value="${u.nome}" /></strong>
						<span class="tag ${u.perfil == 'ADMINISTRADOR' ? 'tag-admin' : 'tag-perfil'}">${u.perfil == 'ADMINISTRADOR' ? 'Administrador' : 'Colaborador'}</span>
					</span>
					<span class="seta" aria-hidden="true">→</span>
				</button>
			</c:forEach>
			<c:if test="${empty usuarios}">
				<p class="vazio">Nenhum usuário cadastrado. Confira o script em <code>docker/init</code>.</p>
			</c:if>
		</form>
	</section>
</main>
</body>
</html>
