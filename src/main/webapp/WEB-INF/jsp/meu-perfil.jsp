<%@ page pageEncoding="UTF-8" %>
<%@ include file="cabecalho.jspf" %>
<c:set var="nomeAtual" value="${nomeDigitado != null ? nomeDigitado : sessionScope.usuarioLogado.nome}" />
<main class="entrar">
	<section class="cartao entrar-cartao">
		<h1>Meu perfil</h1>
		<p class="suave">Este é o nome que aparece nas suas reservas e na tela de entrada.</p>
		<form method="post" action="${raiz}/meu-perfil" class="formulario">
			<label class="campo">
				<span>Nome</span>
				<input type="text" name="nome" maxlength="120" required value="${fn:escapeXml(nomeAtual)}">
			</label>
			<p class="suave">
				Perfil:
				<span class="tag ${sessionScope.usuarioLogado.perfil == 'ADMINISTRADOR' ? 'tag-admin' : 'tag-perfil'}">${sessionScope.usuarioLogado.perfil == 'ADMINISTRADOR' ? 'Administrador' : 'Colaborador'}</span>
			</p>
			<button type="submit" class="botao botao-primario">Salvar nome</button>
		</form>
	</section>
</main>
</body>
</html>
