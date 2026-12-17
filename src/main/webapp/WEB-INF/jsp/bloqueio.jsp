<%@ page pageEncoding="UTF-8" %>
<%@ include file="cabecalho.jspf" %>
<main class="agenda edicao bloqueio">
	<section class="cartao">
		<h1>Bloquear sala</h1>
		<p class="suave">Para manutenção ou outro uso. Reservas confirmadas no período são canceladas e os donos, notificados.</p>

		<form method="post" action="${raiz}/admin/bloqueios" class="formulario edicao-formulario">
			<input type="hidden" name="acao" value="previa">

			<label class="campo">
				<span>Sala</span>
				<select name="salaId" required>
					<option value="">Escolha a sala</option>
					<c:forEach var="s" items="${salas}">
						<option value="${s.id}" ${s.id == param.salaId ? 'selected' : ''}><c:out value="${s.nome}" /></option>
					</c:forEach>
				</select>
			</label>

			<div class="campos-lado-a-lado">
				<label class="campo">
					<span>Início</span>
					<input type="datetime-local" name="inicio" required value="${fn:escapeXml(param.inicio)}">
				</label>
				<label class="campo">
					<span>Fim</span>
					<input type="datetime-local" name="fim" required value="${fn:escapeXml(param.fim)}">
				</label>
			</div>
			<p class="suave edicao-dica">Datas e horas no fuso da sala.</p>

			<label class="campo">
				<span>Motivo</span>
				<input type="text" name="motivo" maxlength="255" required placeholder="Ex.: manutenção do ar-condicionado"
					value="${fn:escapeXml(param.motivo)}">
			</label>

			<div class="previa-acoes">
				<button type="submit" class="botao botao-primario edicao-botao">
					${previa ? 'Atualizar prévia' : 'Ver reservas afetadas'}
				</button>
			</div>
		</form>
	</section>

	<c:if test="${previa}">
		<c:set var="quantidade" value="${fn:length(afetadas)}" />
		<c:choose>
		<c:when test="${quantidade == 0}">
			<div class="aviso aviso-sucesso" role="status">Nenhuma reserva confirmada neste período. Nada será cancelado.</div>
		</c:when>
		<c:otherwise>
			<div class="aviso aviso-alerta" role="status">
				${quantidade} ${quantidade == 1 ? 'reserva será cancelada' : 'reservas serão canceladas'} ao confirmar.
				${quantidade == 1 ? 'O dono será notificado' : 'Os donos serão notificados'}.
			</div>
		</c:otherwise>
		</c:choose>

		<section class="cartao">
			<h2><c:out value="${salaEscolhida.nome}" /> · ${periodo}</h2>
			<p class="suave">Motivo: <c:out value="${param.motivo}" /></p>

			<c:if test="${quantidade > 0}">
				<ul class="lista-ocorrencias lista-afetadas">
					<c:forEach var="r" items="${afetadas}">
						<li class="item-ocorrencia item-afetada">
							<span class="ocorrencia-dia">${r.dia()}</span>
							<span class="ocorrencia-horario">${r.horario()}</span>
							<span><strong><c:out value="${r.titulo()}" /></strong> · <span class="suave"><c:out value="${r.dono()}" /></span></span>
						</li>
					</c:forEach>
				</ul>
			</c:if>

			<form method="post" action="${raiz}/admin/bloqueios" class="previa-acoes bloqueio-confirmar">
				<input type="hidden" name="acao" value="confirmar">
				<input type="hidden" name="salaId" value="${salaEscolhida.id}">
				<input type="hidden" name="inicio" value="${fn:escapeXml(param.inicio)}">
				<input type="hidden" name="fim" value="${fn:escapeXml(param.fim)}">
				<input type="hidden" name="motivo" value="${fn:escapeXml(param.motivo)}">
				<button type="submit" class="botao botao-perigo">
					<c:choose>
					<c:when test="${quantidade == 0}">Confirmar bloqueio</c:when>
					<c:otherwise>Bloquear e cancelar ${quantidade} ${quantidade == 1 ? 'reserva' : 'reservas'}</c:otherwise>
					</c:choose>
				</button>
				<a class="botao botao-contorno" href="${raiz}/admin/bloqueios">Desistir</a>
			</form>
		</section>
	</c:if>

	<section class="cartao">
		<h2>Bloqueios cadastrados</h2>
		<c:if test="${empty bloqueios}">
			<p class="vazio">Nenhum bloqueio cadastrado.</p>
		</c:if>
		<ul class="lista-reservas">
			<c:forEach var="b" items="${bloqueios}">
				<li class="item-reserva">
					<div class="item-topo">
						<strong><c:out value="${b.sala()}" /></strong>
						<span class="suave"><c:out value="${b.periodo()}" /></span>
					</div>
					<p class="suave"><c:out value="${b.motivo()}" /></p>
					<div class="item-acoes">
						<form method="post" action="${raiz}/admin/bloqueios"
							data-confirmar="Cancelar o bloqueio de &quot;${fn:escapeXml(b.sala())}&quot;?">
							<input type="hidden" name="acao" value="cancelar">
							<input type="hidden" name="bloqueioId" value="${b.id()}">
							<button type="submit" class="botao botao-perigo-contorno botao-pequeno">Cancelar bloqueio</button>
						</form>
					</div>
				</li>
			</c:forEach>
		</ul>
	</section>
</main>
</body>
</html>
