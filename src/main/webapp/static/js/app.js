document.addEventListener("DOMContentLoaded", () => {
	enviarFiltrosAoMudar();
	confirmarAntesDeEnviar();
	manterFimDepoisDoInicio();
	reservarAoClicarNaLinhaDoTempo();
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
		if (emMinutos(fim.value) <= emMinutos(inicio.value)) {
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
