package museu.testes;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

import javax.mail.MessagingException;

import org.junit.jupiter.api.Test;

import museu.dto.DadosComprovante;
import museu.servico.EmailServico;
import museu.servico.MensagemComprovante;

public class EmailServicoTest {

	@Test
	public void deveEnviarCancelamentoAoEmailDoResponsavel() throws MessagingException {

		DadosComprovante resultado = new DadosComprovante(UUID.randomUUID(), "responsavel@example.com",
				"Museu da Loucura", LocalDate.of(2026, 12, 22), LocalTime.of(9, 0), List.of());

		EmailServicoDeTeste servico = new EmailServicoDeTeste();

		servico.enviarCancelamento(resultado);

		assertEquals(resultado.emailResponsavel(), servico.destinatario);
		assertEquals("Agendamento Cancelado", servico.assunto);
		assertEquals(new MensagemComprovante().montarCorpoCancelamento(resultado), servico.corpo);
	}

	private static class EmailServicoDeTeste extends EmailServico {

		private String destinatario;
		private String assunto;
		private String corpo;

		@Override
		public void enviar(String destinatario, String assunto, String corpo) {
			this.destinatario = destinatario;
			this.assunto = assunto;
			this.corpo = corpo;
		}
	}
	
}//class EmailServicoTest.