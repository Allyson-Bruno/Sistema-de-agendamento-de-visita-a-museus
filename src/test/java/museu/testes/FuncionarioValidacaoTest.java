package museu.testes;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import museu.dto.DadosCadastroFuncionario;
import museu.validacao.FuncionarioValidacao;
import museu.validacao.FuncionarioValidacao.Resultado;

public class FuncionarioValidacaoTest {

	private static final String NOME = "Ana Silva";
	private static final String CPF = "529.982.247-25";
	private static final Long MUSEU_ID = 1L;
	private static final String LOGIN = "ana silva";
	private static final String SENHA = "senha-de-teste";

	@Test
	public void deveAceitarCadastroComCpfFormatado() {
		var dados = new DadosCadastroFuncionario(NOME, CPF, MUSEU_ID, LOGIN, SENHA);

		assertEquals(Resultado.VALIDO, FuncionarioValidacao.verificarCadastro(dados));
	}

	@Test
	public void deveRecusarDadosAusentes() {
		assertEquals(Resultado.DADOS_AUSENTES, FuncionarioValidacao.verificarCadastro(null));
	}

	@Test
	public void deveRecusarNomeEmBranco() {
		var dados = new DadosCadastroFuncionario("   ", CPF, MUSEU_ID, LOGIN, SENHA);

		assertEquals(Resultado.NOME_INVALIDO, FuncionarioValidacao.verificarCadastro(dados));
	}

	@Test
	public void deveRecusarCpfComDigitoIncorreto() {
		var dados = new DadosCadastroFuncionario(NOME, "529.982.247-26", MUSEU_ID, LOGIN, SENHA);

		assertEquals(Resultado.CPF_INVALIDO, FuncionarioValidacao.verificarCadastro(dados));
	}

	@Test
	public void deveRecusarMuseuNaoSelecionado() {
		var dados = new DadosCadastroFuncionario(NOME, CPF, null, LOGIN, SENHA);

		assertEquals(Resultado.MUSEU_INVALIDO, FuncionarioValidacao.verificarCadastro(dados));
	}

	@Test
	public void deveRecusarLoginEmBranco() {
		var dados = new DadosCadastroFuncionario(NOME, CPF, MUSEU_ID, "   ", SENHA);

		assertEquals(Resultado.LOGIN_INVALIDO, FuncionarioValidacao.verificarCadastro(dados));
	}

	@Test
	public void deveAceitarLoginCom60Caracteres() {
		var dados = new DadosCadastroFuncionario(NOME, CPF, MUSEU_ID, "a".repeat(60), SENHA);

		assertEquals(Resultado.VALIDO, FuncionarioValidacao.verificarCadastro(dados));
	}

	@Test
	public void deveRecusarLoginCom61Caracteres() {
		var dados = new DadosCadastroFuncionario(NOME, CPF, MUSEU_ID, "a".repeat(61), SENHA);

		assertEquals(Resultado.LOGIN_INVALIDO, FuncionarioValidacao.verificarCadastro(dados));
	}

	@Test
	public void deveRecusarSenhaEmBranco() {
		var dados = new DadosCadastroFuncionario(NOME, CPF, MUSEU_ID, LOGIN, "   ");

		assertEquals(Resultado.SENHA_INVALIDA, FuncionarioValidacao.verificarCadastro(dados));
	}
	
}//class FuncionarioValidacaoTest.