<%@ page pageEncoding="UTF-8" %>
<%@ include file="cabecalho.jspf" %>
<%--
	Contrato com o servlet (/admin/salas):
	  - salas           : List<SalaNaLista> (obrigatório). Componentes novos no record:
	                        ativa()       : boolean      — situação atual da sala
	                        abertura()    : String       — "HH:mm", mesmo formato de ${horarios}
	                        fechamento()  : String       — "HH:mm", mesmo formato de ${horarios}
	                        diaCodigos()  : Set<String>  — nomes de DayOfWeek (MONDAY, TUESDAY...)
	  - recursos, fusos, horarios : como antes
	  - erroNaCriacao   : Boolean (já existente) — repopula o formulário "Nova sala"
	  - erroNaEdicao    : Long (opcional) — id da sala cuja edição falhou; o formulário
	                      dessa sala volta aberto e repopulado com os parâmetros enviados
	POST: acao=criar      (nome, capacidade, fuso, abertura, fechamento, dias[], recursoId[])
	    | acao=recursos   (salaId, recursoId[])
	    | acao=alterar    (salaId, nome, capacidade, fuso, abertura, fechamento, dias[])
	    | acao=ativar     (salaId)
	    | acao=desativar  (salaId)
--%>
<c:set var="repopular" value="${erroNaCriacao == true}" />
<c:set var="fusoAtual" value="${repopular ? param.fuso : 'America/Sao_Paulo'}" />
<c:set var="aberturaAtual" value="${repopular ? param.abertura : '07:00'}" />
<c:set var="fechamentoAtual" value="${repopular ? param.fechamento : '20:00'}" />
<main class="agenda">
	<section class="sala-resumo">
		<div>
			<h1>Salas</h1>
			<p class="suave">Cadastre salas e defina os recursos de cada uma.</p>
		</div>
	</section>

	<div class="agenda-corpo">
		<section class="lista-salas-admin">
			<c:if test="${empty salas}">
				<div class="cartao vazio-grande">
					<h2>Nenhuma sala cadastrada</h2>
					<p class="suave">Use o formulário ao lado para criar a primeira.</p>
				</div>
			</c:if>
			<c:forEach var="s" items="${salas}">
				<c:set var="editandoComErro" value="${not empty erroNaEdicao and erroNaEdicao == s.id()}" />
				<article class="cartao sala-admin">
					<div class="item-topo">
						<h2>
							<c:out value="${s.nome()}" />
							<c:choose>
								<c:when test="${s.ativa()}"><span class="tag tag-confirmada">Ativa</span></c:when>
								<c:otherwise><span class="tag tag-cancelada">Inativa</span></c:otherwise>
							</c:choose>
						</h2>
						<a class="botao botao-contorno botao-pequeno" href="${raiz}/agenda?salaId=${s.id()}">Ver agenda</a>
					</div>
					<ul class="sala-fatos">
						<li><span class="fato-rotulo">Capacidade</span><strong>${s.capacidade()} pessoas</strong></li>
						<li><span class="fato-rotulo">Funcionamento</span><strong>${s.funcionamento()}</strong></li>
						<li><span class="fato-rotulo">Dias</span><strong>${s.dias()}</strong></li>
						<li><span class="fato-rotulo">Fuso</span><strong>${s.fuso()}</strong></li>
					</ul>
					<div class="sala-admin-recursos">
						<span class="fato-rotulo">Recursos</span>
						<span class="tags">
							<c:forEach var="nome" items="${s.recursos()}"><span class="tag"><c:out value="${nome}" /></span></c:forEach>
							<c:if test="${empty s.recursos()}"><span class="suave">Nenhum</span></c:if>
						</span>
					</div>
					<details class="editar-recursos">
						<summary class="botao botao-contorno botao-pequeno">Alterar recursos</summary>
						<form method="post" action="${raiz}/admin/salas" class="formulario">
							<input type="hidden" name="acao" value="recursos">
							<input type="hidden" name="salaId" value="${s.id()}">
							<div class="opcoes-recurso">
								<c:forEach var="recurso" items="${recursos}">
									<label class="opcao-recurso">
										<input type="checkbox" name="recursoId" value="${recurso.id}" ${s.recursoIds().contains(recurso.id) ? 'checked' : ''}>
										<span><c:out value="${recurso.nome}" /></span>
									</label>
								</c:forEach>
								<c:if test="${empty recursos}"><span class="suave">Nenhum recurso cadastrado.</span></c:if>
							</div>
							<button type="submit" class="botao botao-primario botao-pequeno edicao-botao">Salvar recursos</button>
						</form>
					</details>
					<div class="item-acoes">
						<details class="editar-recursos" ${editandoComErro ? 'open' : ''}>
							<summary class="botao botao-contorno botao-pequeno">Editar sala</summary>
							<form method="post" action="${raiz}/admin/salas" class="formulario">
								<input type="hidden" name="acao" value="alterar">
								<input type="hidden" name="salaId" value="${s.id()}">
								<label class="campo">
									<span>Nome</span>
									<input type="text" name="nome" maxlength="120" required
										value="${fn:escapeXml(editandoComErro ? param.nome : s.nome())}">
								</label>
								<div class="campos-lado-a-lado">
									<label class="campo">
										<span>Capacidade</span>
										<input type="number" name="capacidade" min="1" required
											value="${fn:escapeXml(editandoComErro ? param.capacidade : s.capacidade())}">
									</label>
									<label class="campo">
										<span>Fuso</span>
										<c:set var="fusoSala" value="${editandoComErro ? param.fuso : s.fuso()}" />
										<select name="fuso">
											<c:forEach var="f" items="${fusos}">
												<option value="${f}" ${f == fusoSala ? 'selected' : ''}>${fn:replace(f, '_', ' ')}</option>
											</c:forEach>
										</select>
									</label>
								</div>
								<div class="campos-lado-a-lado">
									<label class="campo">
										<span>Abre às</span>
										<c:set var="aberturaSala" value="${editandoComErro ? param.abertura : s.abertura()}" />
										<select name="abertura">
											<c:forEach var="h" items="${horarios}">
												<option value="${h}" ${h == aberturaSala ? 'selected' : ''}>${h}</option>
											</c:forEach>
										</select>
									</label>
									<label class="campo">
										<span>Fecha às</span>
										<c:set var="fechamentoSala" value="${editandoComErro ? param.fechamento : s.fechamento()}" />
										<select name="fechamento">
											<c:forEach var="h" items="${horarios}">
												<option value="${h}" ${h == fechamentoSala ? 'selected' : ''}>${h}</option>
											</c:forEach>
										</select>
									</label>
								</div>
								<fieldset class="campo dias-semana">
									<legend>Dias de funcionamento</legend>
									<div class="opcoes-dia">
										<c:forTokens var="item" items="MONDAY:seg.,TUESDAY:ter.,WEDNESDAY:qua.,THURSDAY:qui.,FRIDAY:sex.,SATURDAY:sáb.,SUNDAY:dom." delims=",">
											<c:set var="partes" value="${fn:split(item, ':')}" />
											<c:set var="marcado" value="${s.dias().contains(partes[1])}" />
											<c:if test="${editandoComErro}">
												<c:set var="marcado" value="false" />
												<c:forEach var="d" items="${paramValues.dias}">
													<c:if test="${d == partes[0]}"><c:set var="marcado" value="true" /></c:if>
												</c:forEach>
											</c:if>
											<label class="opcao-dia">
												<input type="checkbox" name="dias" value="${partes[0]}" ${marcado ? 'checked' : ''}>
												<span>${partes[1]}</span>
											</label>
										</c:forTokens>
									</div>
								</fieldset>
								<button type="submit" class="botao botao-primario botao-pequeno edicao-botao">Salvar alterações</button>
							</form>
						</details>
						<c:choose>
							<c:when test="${s.ativa()}">
								<form method="post" action="${raiz}/admin/salas"
									data-confirmar="Desativar a sala &quot;${fn:escapeXml(s.nome())}&quot;? Ela deixa de aceitar novas reservas.">
									<input type="hidden" name="acao" value="desativar">
									<input type="hidden" name="salaId" value="${s.id()}">
									<button type="submit" class="botao botao-perigo-contorno botao-pequeno">Desativar</button>
								</form>
							</c:when>
							<c:otherwise>
								<form method="post" action="${raiz}/admin/salas">
									<input type="hidden" name="acao" value="ativar">
									<input type="hidden" name="salaId" value="${s.id()}">
									<button type="submit" class="botao botao-sucesso botao-pequeno">Ativar</button>
								</form>
							</c:otherwise>
						</c:choose>
					</div>
				</article>
			</c:forEach>
		</section>

		<aside class="agenda-lateral">
			<section class="cartao">
				<h2>Nova sala</h2>
				<form method="post" action="${raiz}/admin/salas" class="formulario">
					<input type="hidden" name="acao" value="criar">
					<label class="campo">
						<span>Nome</span>
						<input type="text" name="nome" maxlength="120" required placeholder="Ex.: Sala Cedro"
							value="${repopular ? fn:escapeXml(param.nome) : ''}">
					</label>
					<div class="campos-lado-a-lado">
						<label class="campo">
							<span>Capacidade</span>
							<input type="number" name="capacidade" min="1" required placeholder="Pessoas"
								value="${repopular ? fn:escapeXml(param.capacidade) : ''}">
						</label>
						<label class="campo">
							<span>Fuso</span>
							<select name="fuso">
								<c:forEach var="f" items="${fusos}">
									<option value="${f}" ${f == fusoAtual ? 'selected' : ''}>${fn:replace(f, '_', ' ')}</option>
								</c:forEach>
							</select>
						</label>
					</div>
					<div class="campos-lado-a-lado">
						<label class="campo">
							<span>Abre às</span>
							<select name="abertura">
								<c:forEach var="h" items="${horarios}">
									<option value="${h}" ${h == aberturaAtual ? 'selected' : ''}>${h}</option>
								</c:forEach>
							</select>
						</label>
						<label class="campo">
							<span>Fecha às</span>
							<select name="fechamento">
								<c:forEach var="h" items="${horarios}">
									<option value="${h}" ${h == fechamentoAtual ? 'selected' : ''}>${h}</option>
								</c:forEach>
							</select>
						</label>
					</div>
					<fieldset class="campo dias-semana">
						<legend>Dias de funcionamento</legend>
						<div class="opcoes-dia">
							<c:forTokens var="item" items="MONDAY:Seg:s,TUESDAY:Ter:s,WEDNESDAY:Qua:s,THURSDAY:Qui:s,FRIDAY:Sex:s,SATURDAY:Sáb:n,SUNDAY:Dom:n" delims=",">
								<c:set var="partes" value="${fn:split(item, ':')}" />
								<c:set var="marcado" value="${partes[2] == 's'}" />
								<c:if test="${repopular}">
									<c:set var="marcado" value="false" />
									<c:forEach var="d" items="${paramValues.dias}">
										<c:if test="${d == partes[0]}"><c:set var="marcado" value="true" /></c:if>
									</c:forEach>
								</c:if>
								<label class="opcao-dia">
									<input type="checkbox" name="dias" value="${partes[0]}" ${marcado ? 'checked' : ''}>
									<span>${partes[1]}</span>
								</label>
							</c:forTokens>
						</div>
					</fieldset>
					<fieldset class="campo busca-recursos">
						<legend>Recursos</legend>
						<div class="opcoes-recurso">
							<c:forEach var="recurso" items="${recursos}">
								<c:set var="marcado" value="false" />
								<c:if test="${repopular}">
									<c:forEach var="idMarcado" items="${paramValues.recursoId}">
										<c:if test="${idMarcado == recurso.id}"><c:set var="marcado" value="true" /></c:if>
									</c:forEach>
								</c:if>
								<label class="opcao-recurso">
									<input type="checkbox" name="recursoId" value="${recurso.id}" ${marcado ? 'checked' : ''}>
									<span><c:out value="${recurso.nome}" /></span>
								</label>
							</c:forEach>
							<c:if test="${empty recursos}"><span class="suave">Nenhum recurso cadastrado.</span></c:if>
						</div>
					</fieldset>
					<button type="submit" class="botao botao-primario">Criar sala</button>
				</form>
			</section>
		</aside>
	</div>
</main>
</body>
</html>
