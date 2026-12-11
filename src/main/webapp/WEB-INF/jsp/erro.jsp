<%@ page pageEncoding="UTF-8" %>
<%@ include file="cabecalho.jspf" %>
<c:set var="codigo" value="${requestScope['javax.servlet.error.status_code']}" />
<main class="agenda">
	<section class="cartao vazio-grande">
		<span class="vazio-icone" aria-hidden="true">⚠</span>
		<c:choose>
			<c:when test="${codigo == 403}">
				<h1>Acesso negado</h1>
				<p class="suave">Esta área é só para administradores.</p>
			</c:when>
			<c:when test="${codigo == 404}">
				<h1>Página não encontrada</h1>
				<p class="suave">O endereço que você abriu não existe.</p>
			</c:when>
			<c:otherwise>
				<h1>Algo deu errado</h1>
				<p class="suave">Não foi possível concluir a operação. Tente de novo; se o problema continuar, avise o administrador.</p>
			</c:otherwise>
		</c:choose>
		<a class="botao botao-contorno" href="${raiz}/agenda">Voltar para a agenda</a>
	</section>
</main>
</body>
</html>
