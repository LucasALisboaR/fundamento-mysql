<%@ page pageEncoding="UTF-8" %>
<%@ include file="cabecalho.jspf" %>
<c:set var="repopular" value="${erroNaCriacao == true}" />
<c:set var="perfilAtual" value="${repopular ? param.perfil : 'COLABORADOR'}" />
<main class="agenda">
	<section class="sala-resumo">
		<div>
			<h1>Usuários</h1>
			<p class="suave">Cadastre quem pode entrar no sistema. Não há senha: o usuário escolhe o próprio nome na tela de entrada.</p>
		</div>
	</section>

	<div class="agenda-corpo">
		<section class="cartao">
			<h2>Cadastrados</h2>
			<c:if test="${empty usuarios}">
				<p class="vazio">Nenhum usuário cadastrado.</p>
			</c:if>
			<ul class="lista-reservas">
				<c:forEach var="u" items="${usuarios}">
					<li class="item-reserva">
						<div class="item-topo">
							<span class="usuario-linha">
								<span class="avatar" aria-hidden="true">${fn:escapeXml(fn:substring(u.nome, 0, 1))}</span>
								<strong><c:out value="${u.nome}" /></strong>
							</span>
							<span class="tags">
								<c:if test="${u.id == sessionScope.usuarioLogado.id}"><span class="tag tag-minha">Você</span></c:if>
								<span class="tag ${u.perfil == 'ADMINISTRADOR' ? 'tag-admin' : 'tag-perfil'}">${u.perfil == 'ADMINISTRADOR' ? 'Administrador' : 'Colaborador'}</span>
							</span>
						</div>
						<c:if test="${u.id != sessionScope.usuarioLogado.id}">
							<div class="item-acoes">
								<form method="post" action="${raiz}/admin/usuarios"
									data-confirmar="Tornar &quot;${fn:escapeXml(u.nome)}&quot; ${u.perfil == 'ADMINISTRADOR' ? 'colaborador' : 'administrador'}?">
									<input type="hidden" name="acao" value="perfil">
									<input type="hidden" name="usuarioId" value="${u.id}">
									<input type="hidden" name="perfil" value="${u.perfil == 'ADMINISTRADOR' ? 'COLABORADOR' : 'ADMINISTRADOR'}">
									<button type="submit" class="botao botao-contorno botao-pequeno">${u.perfil == 'ADMINISTRADOR' ? 'Tornar colaborador' : 'Tornar administrador'}</button>
								</form>
							</div>
						</c:if>
					</li>
				</c:forEach>
			</ul>
		</section>

		<aside class="agenda-lateral">
			<section class="cartao">
				<h2>Novo usuário</h2>
				<form method="post" action="${raiz}/admin/usuarios" class="formulario">
					<label class="campo">
						<span>Nome</span>
						<input type="text" name="nome" maxlength="120" required placeholder="Ex.: Maria Souza"
							value="${repopular ? fn:escapeXml(param.nome) : ''}">
					</label>
					<label class="campo">
						<span>Perfil</span>
						<select name="perfil">
							<option value="COLABORADOR" ${perfilAtual == 'COLABORADOR' ? 'selected' : ''}>Colaborador</option>
							<option value="ADMINISTRADOR" ${perfilAtual == 'ADMINISTRADOR' ? 'selected' : ''}>Administrador</option>
						</select>
					</label>
					<button type="submit" class="botao botao-primario">Criar usuário</button>
				</form>
			</section>
		</aside>
	</div>
</main>
</body>
</html>
