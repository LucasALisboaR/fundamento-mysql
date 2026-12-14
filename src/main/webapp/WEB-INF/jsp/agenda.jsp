<%@ page pageEncoding="UTF-8" %>
<%@ include file="cabecalho.jspf" %>
<main class="agenda">
<c:choose>
<c:when test="${empty salas}">
	<section class="cartao vazio-grande">
		<h1>Nenhuma sala cadastrada</h1>
		<p class="suave">Cadastre salas no banco para começar a reservar.</p>
	</section>
</c:when>
<c:otherwise>
	<section class="barra">
		<form method="get" action="${raiz}/agenda" class="barra-filtros" data-enviar-ao-mudar>
			<label class="campo campo-inline">
				<span>Sala</span>
				<select name="salaId">
					<c:forEach var="s" items="${salas}">
						<option value="${s.id}" ${s.id == sala.id ? 'selected' : ''}><c:out value="${s.nome}" /></option>
					</c:forEach>
				</select>
			</label>
			<label class="campo campo-inline">
				<span>Dia</span>
				<input type="date" name="data" value="${dia}">
			</label>
		</form>
		<nav class="barra-dias" aria-label="Navegar entre dias">
			<a class="botao botao-contorno" href="${raiz}/agenda?salaId=${sala.id}&amp;data=${diaAnterior}" aria-label="Dia anterior">‹</a>
			<a class="botao botao-contorno" href="${raiz}/agenda?salaId=${sala.id}&amp;data=${hoje}">Hoje</a>
			<a class="botao botao-contorno" href="${raiz}/agenda?salaId=${sala.id}&amp;data=${diaSeguinte}" aria-label="Dia seguinte">›</a>
		</nav>
	</section>

	<section class="sala-resumo">
		<div>
			<h1><c:out value="${sala.nome}" /></h1>
			<p class="suave">${diaPorExtenso}</p>
		</div>
		<ul class="sala-fatos">
			<li><span class="fato-rotulo">Capacidade</span><strong>${sala.capacidade} pessoas</strong></li>
			<li><span class="fato-rotulo">Funcionamento</span><strong>${sala.abertura} – ${sala.fechamento}</strong></li>
			<li><span class="fato-rotulo">Recursos</span>
				<span class="tags">
					<c:forEach var="recurso" items="${sala.recursos}">
						<span class="tag"><c:out value="${recurso.nome}" /></span>
					</c:forEach>
					<c:if test="${empty sala.recursos}"><span class="suave">Nenhum</span></c:if>
				</span>
			</li>
		</ul>
	</section>

	<div class="agenda-corpo">
		<section class="cartao cartao-linha-do-tempo">
			<c:choose>
			<c:when test="${not salaFunciona}">
				<div class="vazio-grande">
					<span class="vazio-icone" aria-hidden="true">☾</span>
					<h2>A sala não funciona neste dia</h2>
					<p class="suave">Escolha outro dia para ver a agenda.</p>
				</div>
			</c:when>
			<c:otherwise>
				<div class="legenda">
					<span><i class="ponto ponto-minha"></i>Minhas</span>
					<span><i class="ponto ponto-confirmada"></i>De outras pessoas</span>
					<span><i class="ponto ponto-em_uso"></i>Em uso</span>
					<span><i class="ponto ponto-concluida"></i>Concluída</span>
					<span><i class="ponto ponto-bloqueio"></i>Bloqueio</span>
					<span class="legenda-dica">Clique num horário livre para reservar</span>
				</div>
				<div class="linha-do-tempo" style="--horas: ${horasAbertas}"
					data-abertura="${aberturaEmMinutos}" data-total-minutos="${horasAbertas * 60}">
					<c:forEach var="m" items="${marcasDeHora}">
						<div class="marca-hora" style="top: ${m.topo()}%"><span>${m.hora()}</span></div>
					</c:forEach>
					<c:forEach var="b" items="${bloqueios}">
						<div class="bloco bloco-bloqueio ${b.altura() * horasAbertas * 0.6 <= 30 ? 'bloco-curto' : ''}" style="top: ${b.topo()}%; height: ${b.altura()}%">
							<strong>Bloqueada</strong>
							<span><c:out value="${b.motivo()}" /> · ${b.horario()}</span>
						</div>
					</c:forEach>
					<c:forEach var="r" items="${reservas}">
						<c:if test="${r.naLinhaDoTempo()}">
							<div class="bloco bloco-${r.status()} ${r.minha() ? 'bloco-minha' : ''} ${r.altura() * horasAbertas * 0.6 <= 30 ? 'bloco-curto' : ''}"
								style="top: ${r.topo()}%; height: ${r.altura()}%"
								title="${fn:escapeXml(r.titulo())} · ${r.horario()} · ${fn:escapeXml(r.dono())}">
								<strong><c:out value="${r.titulo()}" /></strong>
								<span>${r.horario()} · <c:out value="${r.dono()}" /></span>
							</div>
						</c:if>
					</c:forEach>
					<c:if test="${not empty agoraTopo}">
						<div class="agora" style="top: ${agoraTopo}%"><span>agora</span></div>
					</c:if>
				</div>
			</c:otherwise>
			</c:choose>
		</section>

		<aside class="agenda-lateral">
			<c:if test="${salaFunciona}">
				<section class="cartao" id="nova-reserva">
					<h2>Nova reserva</h2>
					<c:choose>
					<c:when test="${empty horariosDeInicio}">
						<p class="vazio">
							${diaPassado ? 'Não é possível reservar em um dia que já passou.' : 'Não há mais horários disponíveis hoje nesta sala.'}
						</p>
						<a class="botao botao-contorno" href="${raiz}/agenda?salaId=${sala.id}&amp;data=${diaSeguinte}">Ver o dia seguinte ›</a>
					</c:when>
					<c:otherwise>
					<form method="post" action="${raiz}/reservas" class="formulario" data-formulario-reserva
						data-acao-simples="${raiz}/reservas" data-acao-serie="${raiz}/series">
						<input type="hidden" name="acao" value="reservar" data-campo-acao>
						<input type="hidden" name="salaId" value="${sala.id}">
						<input type="hidden" name="data" value="${dia}">
						<label class="campo">
							<span>Título</span>
							<input type="text" name="titulo" maxlength="120" required placeholder="Ex.: Planejamento da sprint">
						</label>
						<div class="campos-lado-a-lado">
							<label class="campo">
								<span>Início</span>
								<select name="inicio" data-inicio>
									<c:forEach var="h" items="${horariosDeInicio}">
										<option value="${h}" ${h == param.inicio ? 'selected' : ''}>${h}</option>
									</c:forEach>
								</select>
							</label>
							<label class="campo">
								<span>Fim</span>
								<select name="fim" data-fim>
									<c:forEach var="h" items="${horariosDeFim}" varStatus="volta">
										<option value="${h}" ${(empty param.fim and volta.index == 3) or h == param.fim ? 'selected' : ''}>${h}</option>
									</c:forEach>
								</select>
							</label>
						</div>
						<label class="campo">
							<span>Participantes <small class="suave">(máx. ${sala.capacidade})</small></span>
							<input type="number" name="participantes" min="1" max="${sala.capacidade}" value="${empty param.participantes ? 2 : fn:escapeXml(param.participantes)}" required>
						</label>
						<label class="opcao-repetir">
							<input type="checkbox" name="repetir" value="1" data-repetir>
							<span>Repetir esta reserva</span>
						</label>
						<div class="repeticao" data-repeticao hidden>
							<label class="campo">
								<span>Frequência</span>
								<select name="tipo" data-tipo>
									<option value="SEMANAL">Toda semana</option>
									<option value="DIARIA">Todo dia de funcionamento</option>
									<option value="MENSAL">Todo mês, no mesmo dia</option>
								</select>
							</label>
							<fieldset class="campo dias-semana" data-dias-semana>
								<legend>Nos dias</legend>
								<div class="opcoes-dia">
									<c:forTokens var="item" items="MONDAY:Seg,TUESDAY:Ter,WEDNESDAY:Qua,THURSDAY:Qui,FRIDAY:Sex,SATURDAY:Sáb,SUNDAY:Dom" delims=",">
										<c:set var="codigoDia" value="${fn:substringBefore(item, ':')}" />
										<label class="opcao-dia">
											<input type="checkbox" name="diasSemana" value="${codigoDia}" ${dia.dayOfWeek == codigoDia ? 'checked' : ''}>
											<span>${fn:substringAfter(item, ':')}</span>
										</label>
									</c:forTokens>
								</div>
							</fieldset>
							<label class="campo">
								<span>Até <small class="suave">(no máximo ${hoje.plusDays(60)})</small></span>
								<input type="date" name="dataFim" min="${dia}" max="${hoje.plusDays(60)}" data-data-fim>
							</label>
						</div>
						<button type="submit" class="botao botao-primario" data-botao-reservar>Reservar</button>
					</form>
					</c:otherwise>
					</c:choose>
				</section>
			</c:if>

			<c:if test="${sessionScope.usuarioLogado.perfil == 'ADMINISTRADOR' and not empty bloqueios}">
				<section class="cartao">
					<h2>Bloqueios do dia</h2>
					<ul class="lista-reservas">
						<c:forEach var="b" items="${bloqueios}">
							<li class="item-reserva">
								<div class="item-topo">
									<strong><c:out value="${b.motivo()}" /></strong>
									<span class="tag tag-bloqueio">Bloqueio</span>
								</div>
								<p class="suave">${b.horario()}</p>
								<c:if test="${b.podeExcluir()}">
									<div class="item-acoes">
										<form method="post" action="${raiz}/admin/bloqueios" data-confirmar="Excluir o bloqueio &quot;${fn:escapeXml(b.motivo())}&quot;? As reservas que ele cancelou continuam canceladas.">
											<input type="hidden" name="acao" value="excluir">
											<input type="hidden" name="bloqueioId" value="${b.id()}">
											<input type="hidden" name="salaId" value="${sala.id}">
											<input type="hidden" name="data" value="${dia}">
											<button type="submit" class="botao botao-perigo-contorno botao-pequeno">Excluir bloqueio</button>
										</form>
									</div>
								</c:if>
							</li>
						</c:forEach>
					</ul>
				</section>
			</c:if>

			<section class="cartao">
				<h2>Reservas do dia</h2>
				<c:if test="${empty reservas}">
					<p class="vazio">Nenhuma reserva neste dia.</p>
				</c:if>
				<ul class="lista-reservas">
					<c:forEach var="r" items="${reservas}">
						<li class="item-reserva ${r.minha() ? 'item-minha' : ''}">
							<div class="item-topo">
								<strong><c:out value="${r.titulo()}" /></strong>
								<span class="tags">
									<c:if test="${r.minha()}"><span class="tag tag-minha">Sua</span></c:if>
									<span class="tag tag-${r.status()}">${r.statusTexto()}</span>
								</span>
							</div>
							<p class="suave">${r.horario()} · <c:out value="${r.dono()}" /> · ${r.participantes()} pessoa(s)</p>
							<c:if test="${r.podeFazerCheckin() or r.podeCancelar()}">
								<div class="item-acoes">
									<c:if test="${r.podeFazerCheckin()}">
										<form method="post" action="${raiz}/reservas">
											<input type="hidden" name="acao" value="checkin">
											<input type="hidden" name="reservaId" value="${r.id()}">
											<input type="hidden" name="salaId" value="${sala.id}">
											<input type="hidden" name="data" value="${dia}">
											<button type="submit" class="botao botao-sucesso botao-pequeno">Fazer check-in</button>
										</form>
									</c:if>
									<c:if test="${r.podeCancelar()}">
										<form method="post" action="${raiz}/reservas" data-confirmar="Cancelar a reserva &quot;${fn:escapeXml(r.titulo())}&quot;?">
											<input type="hidden" name="acao" value="cancelar">
											<input type="hidden" name="reservaId" value="${r.id()}">
											<input type="hidden" name="salaId" value="${sala.id}">
											<input type="hidden" name="data" value="${dia}">
											<button type="submit" class="botao botao-perigo-contorno botao-pequeno">Cancelar</button>
										</form>
									</c:if>
								</div>
							</c:if>
						</li>
					</c:forEach>
				</ul>
			</section>
		</aside>
	</div>
</c:otherwise>
</c:choose>
</main>
</body>
</html>
