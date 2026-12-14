<%@ page pageEncoding="UTF-8" %>
<%@ include file="cabecalho.jspf" %>
<c:set var="tituloAtual" value="${not empty param.titulo ? param.titulo : reserva.titulo()}" />
<c:set var="salaAtual" value="${not empty param.salaId ? param.salaId : reserva.salaId()}" />
<c:set var="diaAtual" value="${not empty param.data ? param.data : reserva.diaIso()}" />
<c:set var="inicioAtual" value="${not empty param.inicio ? param.inicio : reserva.inicio()}" />
<c:set var="fimAtual" value="${not empty param.fim ? param.fim : reserva.fim()}" />
<c:set var="escopoAtual" value="${not empty param.escopo ? param.escopo : 'SO_ESTA'}" />
<main class="agenda edicao">
	<section class="cartao">
		<a class="voltar" href="${raiz}/minhas-reservas">‹ Voltar para minhas reservas</a>
		<h1>Editar reserva</h1>
		<p class="suave">
			<c:out value="${reserva.titulo()}" /> · <c:out value="${reserva.sala()}" /> · ${reserva.dia()},
			${reserva.inicio()} – ${reserva.fim()}
			<c:if test="${reserva.deSerie()}"><span class="tag">↻ Série</span></c:if>
		</p>

		<form method="post" action="${raiz}/minhas-reservas/editar" class="formulario edicao-formulario">
			<input type="hidden" name="id" value="${reserva.id()}">

			<c:if test="${reserva.deSerie()}">
				<fieldset class="campo escolha-escopo">
					<legend>Aplicar a alteração em</legend>
					<label><input type="radio" name="escopo" value="SO_ESTA" ${escopoAtual == 'SO_ESTA' ? 'checked' : ''}> Só esta</label>
					<label><input type="radio" name="escopo" value="ESTA_E_SEGUINTES" ${escopoAtual == 'ESTA_E_SEGUINTES' ? 'checked' : ''}> Esta e as seguintes</label>
					<label><input type="radio" name="escopo" value="TODAS" ${escopoAtual == 'TODAS' ? 'checked' : ''}> Todas as próximas da série</label>
				</fieldset>
			</c:if>

			<label class="campo">
				<span>Título</span>
				<input type="text" name="titulo" maxlength="120" required value="${fn:escapeXml(tituloAtual)}">
			</label>

			<label class="campo">
				<span>Sala</span>
				<select name="salaId" data-sala-com-horario>
					<c:forEach var="s" items="${salas}">
						<option value="${s.id}" data-abertura="${s.abertura}" data-fechamento="${s.fechamento}" ${s.id == salaAtual ? 'selected' : ''}><c:out value="${s.nome}" /> · até ${s.capacidade} pessoas</option>
					</c:forEach>
				</select>
				<c:if test="${reserva.deSerie()}">
					<small class="suave">Numa série, trocar de sala só vale para "Todas as próximas da série".</small>
				</c:if>
			</label>

			<div class="campos-lado-a-lado ${reserva.deSerie() ? '' : 'tres-colunas'}">
				<c:if test="${not reserva.deSerie()}">
					<label class="campo">
						<span>Dia</span>
						<input type="date" name="data" required value="${fn:escapeXml(diaAtual)}">
					</label>
				</c:if>
				<label class="campo">
					<span>Início</span>
					<select name="inicio" data-inicio>
						<c:forEach var="h" items="${horarios}">
							<option value="${h}" ${h == inicioAtual ? 'selected' : ''}>${h}</option>
						</c:forEach>
					</select>
				</label>
				<label class="campo">
					<span>Fim</span>
					<select name="fim" data-fim>
						<c:forEach var="h" items="${horarios}">
							<option value="${h}" ${h == fimAtual ? 'selected' : ''}>${h}</option>
						</c:forEach>
					</select>
				</label>
			</div>
			<c:if test="${reserva.deSerie()}">
				<p class="suave edicao-dica">O novo horário vale para o dia de cada reserva escolhida. As datas não mudam.</p>
			</c:if>

			<div class="previa-acoes">
				<button type="submit" class="botao botao-primario edicao-botao">Salvar alterações</button>
				<a class="botao botao-contorno" href="${raiz}/minhas-reservas">Desistir</a>
			</div>
		</form>
	</section>

	<c:if test="${not empty conflitos}">
		<section class="cartao">
			<h2>Ocorrências em conflito</h2>
			<p class="suave">Ajuste o horário ou a sala e tente de novo. Nenhuma reserva foi alterada.</p>
			<ul class="lista-ocorrencias">
				<c:forEach var="o" items="${conflitos}">
					<li class="item-ocorrencia item-ocorrencia-conflito">
						<span class="ocorrencia-dia">${o.dia()}</span>
						<span class="ocorrencia-horario">${o.horario()}</span>
						<span class="tag tag-cancelada"><c:out value="${o.motivo()}" /></span>
					</li>
				</c:forEach>
			</ul>
		</section>
	</c:if>
</main>
</body>
</html>
