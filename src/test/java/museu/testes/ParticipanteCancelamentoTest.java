package museu.testes;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import museu.dto.ParticipanteCancelamento;

public class ParticipanteCancelamentoTest {

	@Test
	public void deveExibirApenasOsQuatroUltimosDigitos() {
		ParticipanteCancelamento participante = new ParticipanteCancelamento(1L, "Visitante", "12345678901");

		assertEquals("***.***.*89-01", participante.cpfMascarado());
		assertEquals("12345678901", participante.cpf());
	}

	@Test
	public void devePreservarZerosNosDigitosVisiveis() {
		ParticipanteCancelamento participante = new ParticipanteCancelamento(1L, "Visitante", "12345670005");

		assertEquals("***.***.*00-05", participante.cpfMascarado());
	}

	@Test
	public void deveOcultarTodosOsDigitosSeOFormatoForInesperado() {
		String[] valores = { null, "", "1234", "123.456.789-01", "1234567ABCD" };

		for (String valor : valores) {
			ParticipanteCancelamento participante = new ParticipanteCancelamento(1L, "Visitante", valor);

			assertEquals("***.***.***-**", participante.cpfMascarado());
		}
	}
	
}//class ParticipanteCancelamentoTest.