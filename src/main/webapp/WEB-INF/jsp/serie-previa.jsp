<%@ page pageEncoding="UTF-8" %>
<%@ include file="cabecalho.jspf" %>
<c:url var="linkAgenda" value="/agenda">
	<c:param name="salaId" value="${sala.id}" />
	<c:param name="data" value="${param.data}" />
</c:url>
<c:set var="total" value="${quantidadeLivres + quantidadeConflitantes}" />
<main class="agenda previa-serie">
	<section class="cartao">
		<a class="voltar" href="${linkAgenda}">‹ Voltar para a agenda</a>
		<h1>Confira as ocorrências</h1>
		<p class="suave">Nada foi reservado ainda. Escolha abaixo o que fazer.</p>

		<ul class="sala-fatos previa-resumo">
			<li><span class="fato-rotulo">Título</span><strong><c:out value="${param.titulo}" /></strong></li>
			<li><span class="fato-rotulo">Sala</span><strong><c:out value="${sala.nome}" /></strong></li>
			<li><span class="fato-rotulo">Horário</span><strong>${fn:escapeXml(param.inicio)} – ${fn:escapeXml(param.fim)}</strong></li>
			<li><span class="fato-rotulo">Frequência</span>
				<strong>
					<c:choose>
					<c:when test="${param.tipo == 'DIARIA'}">Todo dia de funcionamento</c:when>
					<c:when test="${param.tipo == 'MENSAL'}">Todo mês, no mesmo dia</c:when>
					<c:otherwise>Toda semana (${diasEscolhidos})</c:otherwise>
					</c:choose>
				</strong>
			</li>
			<li><span class="fato-rotulo">Até</span><strong>${fn:escapeXml(param.dataFim)}</strong></li>
		</ul>
	</section>

	<c:choose>
	<c:when test="${quantidadeConflitantes == 0}">
		<div class="aviso aviso-sucesso" role="status">
			<c:choose><c:when test="${total == 1}">A ocorrência está livre.</c:when><c:otherwise>Todas as ${total} ocorrências estão livres.</c:otherwise></c:choose>
		</div>
	</c:when>
	<c:otherwise>
		<div class="aviso aviso-alerta" role="status">
			${quantidadeConflitantes} de ${total} ${total == 1 ? 'ocorrência está' : 'ocorrências estão'} em conflito.
			Você pode criar só as livres ou desistir da série.
		</div>
	</c:otherwise>
	</c:choose>

	<section class="cartao">
		<form method="post" action="${raiz}/series" class="previa-acoes">
			<input type="hidden" name="acao" value="criar">
			<input type="hidden" name="salaId" value="${sala.id}">
			<input type="hidden" name="titulo" value="${fn:escapeXml(param.titulo)}">
			<input type="hidden" name="participantes" value="${fn:escapeXml(param.participantes)}">
			<input type="hidden" name="data" value="${fn:escapeXml(param.data)}">
			<input type="hidden" name="dataFim" value="${fn:escapeXml(param.dataFim)}">
			<input type="hidden" name="inicio" value="${fn:escapeXml(param.inicio)}">
			<input type="hidden" name="fim" value="${fn:escapeXml(param.fim)}">
			<input type="hidden" name="tipo" value="${fn:escapeXml(param.tipo)}">
			<c:forEach var="diaSemana" items="${paramValues.diasSemana}">
				<input type="hidden" name="diasSemana" value="${fn:escapeXml(diaSemana)}">
			</c:forEach>

			<c:choose>
			<c:when test="${quantidadeConflitantes == 0}">
				<button type="submit" name="modo" value="TUDO_OU_NADA" class="botao botao-sucesso">
					Criar série (${total} ${total == 1 ? 'reserva' : 'reservas'})
				</button>
			</c:when>
			<c:otherwise>
				<button type="submit" name="modo" value="SO_LIVRES" class="botao botao-sucesso"
					${quantidadeLivres == 0 ? 'disabled' : ''}>
					Criar só as livres (${quantidadeLivres})
				</button>
			</c:otherwise>
			</c:choose>
			<a class="botao botao-contorno" href="${linkAgenda}">Cancelar tudo</a>
		</form>
	</section>

	<section class="cartao">
		<h2>Ocorrências</h2>
		<ul class="lista-ocorrencias">
			<c:forEach var="o" items="${ocorrencias}">
				<li class="item-ocorrencia ${o.livre() ? '' : 'item-ocorrencia-conflito'}">
					<span class="ocorrencia-dia">${o.dia()}</span>
					<span class="ocorrencia-horario">${o.horario()}</span>
					<c:choose>
					<c:when test="${o.livre()}"><span class="tag tag-em_uso">Livre</span></c:when>
					<c:otherwise><span class="tag tag-cancelada"><c:out value="${o.motivo()}" /></span></c:otherwise>
					</c:choose>
				</li>
			</c:forEach>
		</ul>
	</section>
</main>
</body>
</html>
