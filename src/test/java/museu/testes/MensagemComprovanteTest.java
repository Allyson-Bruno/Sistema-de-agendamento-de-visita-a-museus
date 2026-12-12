package museu.testes;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import museu.dto.DadosComprovante;
import museu.dto.DadosVisitante;
import museu.modelo.TipoIngresso;
import museu.servico.MensagemComprovante;

public class MensagemComprovanteTest {

	@Test
	public void deveMontarAssuntoDaConfirmacao() {
		MensagemComprovante mensagem = new MensagemComprovante();

		assertEquals("Confirmação de agendamento de visita", mensagem.assunto());
	}

	@Test
	public void deveMontarCorpoComDadosDaVisitaEDosDoisVisitantes() {
		UUID codigo = UUID.fromString("00000000-0000-0000-0000-000000000001");

		DadosComprovante comprovante = new DadosComprovante(codigo, "responsavel@example.com", "Museu da Loucura",
				LocalDate.of(2026, 12, 22), LocalTime.of(9, 0),
				List.of(new DadosVisitante("Ana", "52998224725", TipoIngresso.INTEIRO),
						new DadosVisitante("Bruno", "11144477735", TipoIngresso.MEIA_ENTRADA)));

		String esperado = """
				Sua visita foi confirmada.

				Museu: Museu da Loucura
				Data: 22/12/2026
				Horário: 09:00
				Quantidade de pessoas: 2

				Visitantes:
				- Ana | CPF: 52998224725
				- Bruno | CPF: 11144477735

				Código de confirmação: 00000000-0000-0000-0000-000000000001""";

		MensagemComprovante mensagem = new MensagemComprovante();

		assertEquals(esperado, mensagem.montarCorpo(comprovante));
	}

	@Test
	public void deveMontarMensagemDeAgendamentoAlteradoComVisitanteRestante() {
		UUID codigo = UUID.fromString("00000000-0000-0000-0000-000000000001");

		DadosVisitante bruno = new DadosVisitante("Bruno", "11144477735", TipoIngresso.MEIA_ENTRADA);

		DadosComprovante resultado = new DadosComprovante(codigo, "responsavel@example.com", "Museu da Loucura",
				LocalDate.of(2026, 12, 22), LocalTime.of(9, 0), List.of(bruno));

		MensagemComprovante mensagem = new MensagemComprovante();

		String esperado = """
				Agendamento Alterado

				Museu: Museu da Loucura
				Data: 22/12/2026
				Horário: 09:00

				Visitantes que permanecem no agendamento:
				- Bruno | CPF: 11144477735

				Código de confirmação: 00000000-0000-0000-0000-000000000001""";

		assertEquals("Agendamento Alterado", mensagem.assuntoCancelamento(resultado));
		assertEquals(esperado, mensagem.montarCorpoCancelamento(resultado));
	}

	@Test
	public void deveMontarMensagemDeAgendamentoCanceladoQuandoGrupoFicarVazio() {
		DadosComprovante resultado = new DadosComprovante(UUID.randomUUID(), "responsavel@example.com",
				"Museu da Loucura", LocalDate.of(2026, 12, 22), LocalTime.of(9, 0), List.of());

		MensagemComprovante mensagem = new MensagemComprovante();

		String esperado = """
				Agendamento Cancelado

				Museu: Museu da Loucura
				Data: 22/12/2026
				Horário: 09:00""";

		assertEquals("Agendamento Cancelado", mensagem.assuntoCancelamento(resultado));
		assertEquals(esperado, mensagem.montarCorpoCancelamento(resultado));
	}

}// class MensagemComprovanteTest