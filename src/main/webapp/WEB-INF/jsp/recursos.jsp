<%@ page pageEncoding="UTF-8" %>
<%@ include file="cabecalho.jspf" %>
<%--
	Contrato com o servlet (/admin/recursos):
	  - recursos        : List<Recurso> (obrigatório)
	  - idsEmUso        : Set<Long> com os ids de recursos ligados a alguma sala (opcional;
	                      sem ele o botão Excluir sempre aparece e quem recusa é o RecursoService)
	POST: acao=criar (nome) | acao=alterar (recursoId, nome) | acao=excluir (recursoId)
--%>
<main class="agenda">
	<section class="sala-resumo">
		<div>
			<h1>Recursos</h1>
			<p class="suave">Cadastre os itens que as salas podem ter (projetor, TV, videoconferência...).</p>
		</div>
	</section>

	<div class="agenda-corpo">
		<section class="cartao">
			<h2>Cadastrados</h2>
			<c:if test="${empty recursos}">
				<p class="vazio">Nenhum recurso cadastrado.</p>
			</c:if>
			<ul class="lista-reservas">
				<c:forEach var="r" items="${recursos}">
					<c:set var="emUso" value="${not empty idsEmUso and idsEmUso.contains(r.id)}" />
					<li class="item-reserva">
						<div class="item-topo">
							<strong><c:out value="${r.nome}" /></strong>
							<c:if test="${emUso}">
								<span class="tags"><span class="tag tag-confirmada">Em uso</span></span>
							</c:if>
						</div>
						<div class="item-acoes">
							<details class="editar-recursos">
								<summary class="botao botao-contorno botao-pequeno">Editar</summary>
								<form method="post" action="${raiz}/admin/recursos" class="formulario">
									<input type="hidden" name="acao" value="alterar">
									<input type="hidden" name="recursoId" value="${r.id}">
									<label class="campo">
										<span>Nome</span>
										<input type="text" name="nome" maxlength="80" required
											value="${fn:escapeXml(r.nome)}">
									</label>
									<button type="submit" class="botao botao-primario botao-pequeno edicao-botao">Salvar</button>
								</form>
							</details>
							<c:choose>
								<c:when test="${emUso}">

								</c:when>
								<c:otherwise>
									<form method="post" action="${raiz}/admin/recursos"
										data-confirmar="Excluir o recurso &quot;${fn:escapeXml(r.nome)}&quot;?">
										<input type="hidden" name="acao" value="excluir">
										<input type="hidden" name="recursoId" value="${r.id}">
										<button type="submit" class="botao botao-perigo-contorno botao-pequeno">Excluir</button>
									</form>
								</c:otherwise>
							</c:choose>
						</div>
					</li>
				</c:forEach>
			</ul>
			<c:if test="${not empty recursos}">
				<p class="suave edicao-dica">Um recurso só pode ser excluído quando nenhuma sala o usa.</p>
			</c:if>
		</section>

		<aside class="agenda-lateral">
			<section class="cartao">
				<h2>Novo recurso</h2>
				<form method="post" action="${raiz}/admin/recursos" class="formulario">
					<label class="campo">
						<span>Nome</span>
						<input type="text" name="nome" maxlength="80" required placeholder="Ex.: Projetor"
							value="${repopular ? fn:escapeXml(param.nome) : ''}">
					</label>
					<button type="submit" name="acao" value="criar" class="botao botao-primario">Criar recurso</button>
				</form>
			</section>
		</aside>
	</div>
</main>
</body>
</html>
