<%@ page pageEncoding="UTF-8" %>
<%@ include file="cabecalho.jspf" %>
<main class="agenda">
	<section class="sala-resumo">
		<div>
			<h1>Relatórios</h1>
			<p class="suave">Reservas de cada sala no período, pela data de início (no fuso da sala).</p>
		</div>
	</section>

	<form method="get" action="${raiz}/admin/relatorios" class="cartao barra">
		<div class="barra-filtros">
			<label class="campo campo-inline">
				<span>De</span>
				<input type="date" name="de" required value="${fn:escapeXml(de)}">
			</label>
			<label class="campo campo-inline">
				<span>Até</span>
				<input type="date" name="ate" required value="${fn:escapeXml(ate)}">
			</label>
		</div>
		<button type="submit" class="botao botao-primario">Gerar relatório</button>
	</form>

	<c:if test="${not empty linhas}">
		<section class="cartao relatorio">
			<div class="tabela-rolagem">
				<table class="tabela-relatorio">
					<thead>
						<tr>
							<th>Sala</th>
							<th class="numero">Confirmadas</th>
							<th class="numero">Em uso</th>
							<th class="numero">Concluídas</th>
							<th class="numero">Canceladas</th>
							<th class="numero">Não compareceu</th>
							<th class="numero">Total</th>
							<th class="numero">Taxa de não comparecimento</th>
						</tr>
					</thead>
					<tbody>
						<c:forEach var="l" items="${linhas}">
							<tr>
								<td><a href="${raiz}/agenda?salaId=${l.salaId()}"><c:out value="${l.sala()}" /></a></td>
								<td class="numero">${l.confirmadas()}</td>
								<td class="numero">${l.emUso()}</td>
								<td class="numero">${l.concluidas()}</td>
								<td class="numero">${l.canceladas()}</td>
								<td class="numero">${l.naoCompareceu()}</td>
								<td class="numero"><strong>${l.total()}</strong></td>
								<td class="numero"><strong>${l.taxaDeNaoComparecimento()}</strong></td>
							</tr>
						</c:forEach>
					</tbody>
					<tfoot>
						<tr>
							<th><c:out value="${total.sala()}" /></th>
							<td class="numero">${total.confirmadas()}</td>
							<td class="numero">${total.emUso()}</td>
							<td class="numero">${total.concluidas()}</td>
							<td class="numero">${total.canceladas()}</td>
							<td class="numero">${total.naoCompareceu()}</td>
							<td class="numero"><strong>${total.total()}</strong></td>
							<td class="numero"><strong>${total.taxaDeNaoComparecimento()}</strong></td>
						</tr>
					</tfoot>
				</table>
			</div>
			<p class="suave relatorio-nota">Taxa de não comparecimento = não compareceu ÷ (em uso + concluídas + não compareceu). Canceladas e confirmadas ainda por acontecer não entram na conta.</p>
		</section>
	</c:if>
</main>
</body>
</html>
