<%@ page pageEncoding="UTF-8" %>
<%@ include file="cabecalho.jspf" %>
<c:set var="quantidadePedida" value="${fn:length(paramValues.recursoId)}" />
<main class="agenda">
	<section class="cartao">
		<h1>Encontrar sala</h1>
		<p class="suave">Diga do que você precisa. Mostramos primeiro as salas que atendem tudo.</p>

		<form method="get" action="${raiz}/busca" class="formulario busca-formulario">
			<input type="hidden" name="buscar" value="1">

			<fieldset class="campo busca-recursos">
				<legend>Recursos</legend>
				<div class="opcoes-recurso">
					<c:forEach var="recurso" items="${recursos}">
						<c:set var="marcado" value="false" />
						<c:forEach var="idMarcado" items="${paramValues.recursoId}">
							<c:if test="${idMarcado == recurso.id}"><c:set var="marcado" value="true" /></c:if>
						</c:forEach>
						<label class="opcao-recurso">
							<input type="checkbox" name="recursoId" value="${recurso.id}" ${marcado ? 'checked' : ''}>
							<span><c:out value="${recurso.nome}" /></span>
						</label>
					</c:forEach>
					<c:if test="${empty recursos}"><span class="suave">Nenhum recurso cadastrado.</span></c:if>
				</div>
			</fieldset>

			<div class="busca-linha">
				<label class="campo">
					<span>Pessoas</span>
					<input type="number" name="capacidade" min="1" value="${fn:escapeXml(param.capacidade)}" placeholder="Qualquer">
				</label>
				<label class="campo">
					<span>Dia <small class="suave">(opcional)</small></span>
					<input type="date" name="data" value="${fn:escapeXml(param.data)}">
				</label>
				<label class="campo">
					<span>Início</span>
					<select name="inicio" data-inicio>
						<option value="">—</option>
						<c:forEach var="h" items="${horarios}">
							<option value="${h}" ${h == param.inicio ? 'selected' : ''}>${h}</option>
						</c:forEach>
					</select>
				</label>
				<label class="campo">
					<span>Fim</span>
					<select name="fim" data-fim>
						<option value="">—</option>
						<c:forEach var="h" items="${horarios}">
							<option value="${h}" ${h == param.fim ? 'selected' : ''}>${h}</option>
						</c:forEach>
					</select>
				</label>
				<button type="submit" class="botao botao-primario busca-botao">Buscar</button>
			</div>
			<p class="suave busca-dica">Com dia e horário, só aparecem salas livres nesse período.</p>
		</form>
	</section>

	<c:if test="${resultado != null}">
		<section class="busca-resultado" aria-live="polite">
			<c:choose>
			<c:when test="${empty resultado}">
				<div class="cartao vazio-grande">
					<span class="vazio-icone" aria-hidden="true">⌕</span>
					<h2>Nenhuma sala disponível</h2>
					<p class="suave">Nenhuma sala livre nesse horário com essa capacidade. Tente outro horário ou menos pessoas.</p>
				</div>
			</c:when>
			<c:otherwise>
				<c:set var="faltandoNaMelhor" value="${fn:length(resultado[0].recursosFaltando())}" />
				<c:choose>
				<c:when test="${quantidadePedida > 0 and faltandoNaMelhor > 0}">
					<div class="aviso aviso-alerta" role="status">
						Não encontramos sala com <c:choose><c:when test="${quantidadePedida == 1}">o item</c:when><c:otherwise>os ${quantidadePedida} itens</c:otherwise></c:choose> que você pediu.
						<c:choose>
						<c:when test="${quantidadePedida - faltandoNaMelhor > 0}">
							As primeiras da lista têm ${quantidadePedida - faltandoNaMelhor} de ${quantidadePedida}.
						</c:when>
						<c:otherwise>Estas salas atendem ao resto do que você pediu.</c:otherwise>
						</c:choose>
					</div>
				</c:when>
				<c:otherwise>
					<p class="suave busca-contagem">${fn:length(resultado)} ${fn:length(resultado) == 1 ? 'sala encontrada' : 'salas encontradas'}</p>
				</c:otherwise>
				</c:choose>

				<ul class="lista-salas">
					<c:forEach var="encontrada" items="${resultado}">
						<c:set var="s" value="${encontrada.sala()}" />
						<c:set var="faltando" value="${encontrada.recursosFaltando()}" />
						<c:url var="linkAgenda" value="/agenda">
							<c:param name="salaId" value="${s.id}" />
							<c:if test="${not empty param.data}"><c:param name="data" value="${param.data}" /></c:if>
							<c:if test="${not empty param.inicio}"><c:param name="inicio" value="${param.inicio}" /></c:if>
							<c:if test="${not empty param.fim}"><c:param name="fim" value="${param.fim}" /></c:if>
							<c:if test="${not empty param.capacidade}"><c:param name="participantes" value="${param.capacidade}" /></c:if>
						</c:url>
						<li class="cartao item-sala ${empty faltando ? 'item-sala-completa' : ''}">
							<div class="item-sala-dados">
								<h2><c:out value="${s.nome}" /></h2>
								<ul class="sala-fatos">
									<li><span class="fato-rotulo">Capacidade</span><strong>${s.capacidade} pessoas</strong></li>
									<li><span class="fato-rotulo">Funcionamento</span><strong>${s.abertura} – ${s.fechamento}</strong></li>
									<li><span class="fato-rotulo">Recursos</span>
										<span class="tags">
											<c:forEach var="recurso" items="${s.recursos}">
												<span class="tag"><c:out value="${recurso.nome}" /></span>
											</c:forEach>
											<c:if test="${empty s.recursos}"><span class="suave">Nenhum</span></c:if>
										</span>
									</li>
								</ul>
							</div>
							<div class="item-sala-acoes">
								<c:choose>
								<c:when test="${quantidadePedida == 0}"></c:when>
								<c:when test="${empty faltando}">
									<span class="tag tag-em_uso">✓ Atende tudo</span>
								</c:when>
								<c:otherwise>
									<span class="tag tag-nao_compareceu">Falta:
										<c:forEach var="nome" items="${faltando}" varStatus="volta"><c:out value="${nome}" />${volta.last ? '' : ', '}</c:forEach>
									</span>
								</c:otherwise>
								</c:choose>
								<a class="botao ${empty param.inicio ? 'botao-contorno' : 'botao-sucesso'}" href="${linkAgenda}#nova-reserva">
									${empty param.inicio ? 'Ver agenda' : 'Reservar esta'}
								</a>
							</div>
						</li>
					</c:forEach>
				</ul>
			</c:otherwise>
			</c:choose>
		</section>
	</c:if>
</main>
</body>
</html>
