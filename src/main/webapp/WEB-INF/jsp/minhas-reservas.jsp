<%@ page pageEncoding="UTF-8" %>
<%@ include file="cabecalho.jspf" %>
<main class="agenda minhas-reservas">
	<section class="sala-resumo">
		<div>
			<h1>Minhas reservas</h1>
			<p class="suave">Suas próximas reservas, incluindo as que estão acontecendo agora.</p>
		</div>
		<a class="botao botao-contorno" href="${raiz}/busca">Encontrar sala</a>
	</section>

	<c:choose>
	<c:when test="${empty reservas}">
		<section class="cartao vazio-grande">
			<span class="vazio-icone" aria-hidden="true">☐</span>
			<h2>Nenhuma reserva por vir</h2>
			<p class="suave">Escolha uma sala na agenda ou use a busca para encontrar uma livre.</p>
		</section>
	</c:when>
	<c:otherwise>
		<c:set var="diaAnterior" value="" />
		<c:forEach var="r" items="${reservas}">
			<c:if test="${r.diaIso() != diaAnterior}">
				<h2 class="titulo-dia">${r.dia()}</h2>
				<c:set var="diaAnterior" value="${r.diaIso()}" />
			</c:if>
			<c:url var="linkAgenda" value="/agenda">
				<c:param name="salaId" value="${r.salaId()}" />
				<c:param name="data" value="${r.diaIso()}" />
			</c:url>
			<article class="cartao minha-reserva">
				<div class="minha-reserva-dados">
					<div class="item-topo">
						<strong class="minha-reserva-titulo"><c:out value="${r.titulo()}" /></strong>
						<span class="tags">
							<c:if test="${r.deSerie()}"><span class="tag">↻ Série</span></c:if>
							<span class="tag tag-${r.status()}">${r.statusTexto()}</span>
						</span>
					</div>
					<p class="suave">
						<strong class="minha-reserva-horario">${r.horario()}</strong> ·
						<a href="${linkAgenda}"><c:out value="${r.sala()}" /></a>
					</p>
				</div>

				<c:if test="${r.podeFazerCheckin() or r.podeAlterar()}">
					<div class="item-acoes">
						<c:if test="${r.podeFazerCheckin()}">
							<form method="post" action="${raiz}/minhas-reservas">
								<input type="hidden" name="acao" value="checkin">
								<input type="hidden" name="reservaId" value="${r.id()}">
								<button type="submit" class="botao botao-sucesso botao-pequeno">Fazer check-in</button>
							</form>
						</c:if>
						<c:if test="${r.podeAlterar()}">
							<a class="botao botao-contorno botao-pequeno" href="${raiz}/minhas-reservas/editar?id=${r.id()}">Editar</a>
							<c:choose>
							<c:when test="${r.deSerie()}">
								<details class="cancelar-serie">
									<summary class="botao botao-perigo-contorno botao-pequeno">Cancelar…</summary>
									<form method="post" action="${raiz}/minhas-reservas" class="escolha-escopo">
										<input type="hidden" name="acao" value="cancelar">
										<input type="hidden" name="reservaId" value="${r.id()}">
										<p class="suave">Esta reserva faz parte de uma série. Cancelar:</p>
										<label><input type="radio" name="escopo" value="SO_ESTA" checked> Só esta</label>
										<label><input type="radio" name="escopo" value="ESTA_E_SEGUINTES"> Esta e as seguintes</label>
										<label><input type="radio" name="escopo" value="TODAS"> Todas as próximas da série</label>
										<button type="submit" class="botao botao-perigo-contorno botao-pequeno">Confirmar cancelamento</button>
									</form>
								</details>
							</c:when>
							<c:otherwise>
								<form method="post" action="${raiz}/minhas-reservas"
									data-confirmar="Cancelar a reserva &quot;${fn:escapeXml(r.titulo())}&quot;?">
									<input type="hidden" name="acao" value="cancelar">
									<input type="hidden" name="reservaId" value="${r.id()}">
									<button type="submit" class="botao botao-perigo-contorno botao-pequeno">Cancelar</button>
								</form>
							</c:otherwise>
							</c:choose>
						</c:if>
					</div>
				</c:if>
			</article>
		</c:forEach>
	</c:otherwise>
	</c:choose>
</main>
</body>
</html>
