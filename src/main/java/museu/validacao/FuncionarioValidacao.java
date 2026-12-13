package museu.validacao;

import museu.dto.DadosCadastroFuncionario;

public class FuncionarioValidacao {

	public enum Resultado {
		VALIDO, DADOS_AUSENTES, NOME_INVALIDO, CPF_INVALIDO, MUSEU_INVALIDO, LOGIN_INVALIDO, SENHA_INVALIDA
	}

	public static Resultado verificarCadastro(DadosCadastroFuncionario dados) {
		if (dados == null) {
			return Resultado.DADOS_AUSENTES;
		}

		if (!PessoaAgendadaValidacao.nomeValido(dados.nome())) {
			return Resultado.NOME_INVALIDO;
		}

		if (!PessoaAgendadaValidacao.cpfValido(dados.cpf())) {
			return Resultado.CPF_INVALIDO;
		}

		if (dados.museuId() == null || dados.museuId() <= 0) {
			return Resultado.MUSEU_INVALIDO;
		}

		if (dados.login() == null || dados.login().isBlank() || dados.login().strip().length() > 60) {
			return Resultado.LOGIN_INVALIDO;
		}

		if (dados.senha() == null || dados.senha().isBlank()) {
			return Resultado.SENHA_INVALIDA;
		}

		return Resultado.VALIDO;
	}
	
}//class FuncionarioValidacao.