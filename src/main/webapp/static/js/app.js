document.addEventListener("DOMContentLoaded", () => {
	enviarFiltrosAoMudar();
	confirmarAntesDeEnviar();
	manterFimDepoisDoInicio();
	limitarHorariosAoFuncionamentoDaSala();
	reservarAoClicarNaLinhaDoTempo();
	destacarNovaReservaVindaDaBusca();
	alternarRepeticao();
});

function enviarFiltrosAoMudar() {
	document.querySelectorAll("form[data-enviar-ao-mudar]").forEach(form => {
		form.addEventListener("change", () => form.submit());
	});
}

function confirmarAntesDeEnviar() {
	document.querySelectorAll("form[data-confirmar]").forEach(form => {
		form.addEventListener("submit", evento => {
			if (!confirm(form.dataset.confirmar)) {
				evento.preventDefault();
			}
		});
	});
}

function emMinutos(hora) {
	const [h, m] = hora.split(":").map(Number);
	return h * 60 + m;
}

function selecionarMaisProximo(select, minutos) {
	const opcoes = [...select.options];
	const escolhida = opcoes.find(o => emMinutos(o.value) >= minutos) || opcoes[opcoes.length - 1];
	select.value = escolhida.value;
}

function manterFimDepoisDoInicio() {
	const inicio = document.querySelector("[data-inicio]");
	const fim = document.querySelector("[data-fim]");
	if (!inicio || !fim) {
		return;
	}
	inicio.addEventListener("change", () => {
		if (!inicio.value) {
			return;
		}
		if (!fim.value || emMinutos(fim.value) <= emMinutos(inicio.value)) {
			selecionarMaisProximo(fim, emMinutos(inicio.value) + 60);
		}
	});
}

function reservarAoClicarNaLinhaDoTempo() {
	const linha = document.querySelector(".linha-do-tempo");
	const inicio = document.querySelector("[data-inicio]");
	const fim = document.querySelector("[data-fim]");
	const cartao = document.getElementById("nova-reserva");
	if (!linha || !inicio || !fim || !cartao) {
		return;
	}

	linha.addEventListener("click", evento => {
		if (evento.target !== linha) {
			return;
		}
		const abertura = Number(linha.dataset.abertura);
		const totalMinutos = Number(linha.dataset.totalMinutos);
		const proporcao = evento.offsetY / linha.clientHeight;
		const minutoClicado = abertura + Math.floor(proporcao * totalMinutos / 15) * 15;

		selecionarMaisProximo(inicio, minutoClicado);
		selecionarMaisProximo(fim, emMinutos(inicio.value) + 60);

		cartao.scrollIntoView({ behavior: "smooth", block: "center" });
		cartao.classList.remove("destaque");
		void cartao.offsetWidth;
		cartao.classList.add("destaque");
		cartao.querySelector("input[name=titulo]").focus({ preventScroll: true });
	});
}

function destacarNovaReservaVindaDaBusca() {
	const cartao = document.getElementById("nova-reserva");
	if (!cartao || location.hash !== "#nova-reserva") {
		return;
	}
	cartao.classList.add("destaque");
	cartao.querySelector("input[name=titulo]").focus();
}

function alternarRepeticao() {
	const form = document.querySelector("form[data-formulario-reserva]");
	if (!form) {
		return;
	}
	const repetir = form.querySelector("[data-repetir]");
	const repeticao = form.querySelector("[data-repeticao]");
	const tipo = form.querySelector("[data-tipo]");
	const dias = form.querySelector("[data-dias-semana]");
	const dataFim = form.querySelector("[data-data-fim]");
	const acao = form.querySelector("[data-campo-acao]");
	const botao = form.querySelector("[data-botao-reservar]");

	const atualizar = () => {
		const ligado = repetir.checked;
		repeticao.hidden = !ligado;
		dataFim.required = ligado;
		dias.hidden = tipo.value !== "SEMANAL";
		form.action = ligado ? form.dataset.acaoSerie : form.dataset.acaoSimples;
		acao.value = ligado ? "previa" : "reservar";
		botao.textContent = ligado ? "Ver ocorrências" : "Reservar";
	};

	repetir.addEventListener("change", atualizar);
	tipo.addEventListener("change", atualizar);
	atualizar();
}

function limitarHorariosAoFuncionamentoDaSala() {
	const sala = document.querySelector("[data-sala-com-horario]");
	const inicio = document.querySelector("[data-inicio]");
	const fim = document.querySelector("[data-fim]");
	if (!sala || !inicio || !fim) {
		return;
	}
	const todosOsHorarios = [...inicio.options].map(o => o.value);

	const preencher = (select, primeiro, ultimo) => {
		const atual = select.value;
		const permitidos = todosOsHorarios.filter(h => emMinutos(h) >= primeiro && emMinutos(h) <= ultimo);
		select.replaceChildren(...permitidos.map(h => new Option(h, h)));
		if (permitidos.includes(atual)) {
			select.value = atual;
		} else if (permitidos.length > 0) {
			selecionarMaisProximo(select, emMinutos(atual));
		}
	};

	const atualizar = () => {
		const escolhida = sala.selectedOptions[0];
		const abertura = emMinutos(escolhida.dataset.abertura);
		const fechamento = emMinutos(escolhida.dataset.fechamento);
		preencher(inicio, abertura, fechamento - 15);
		preencher(fim, abertura + 15, fechamento);
		if (emMinutos(fim.value) <= emMinutos(inicio.value)) {
			selecionarMaisProximo(fim, emMinutos(inicio.value) + 15);
		}
	};

	sala.addEventListener("change", atualizar);
	atualizar();
}
