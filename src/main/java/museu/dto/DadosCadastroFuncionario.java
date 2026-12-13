package museu.dto;

public record DadosCadastroFuncionario(
        String nome,
        String cpf,
        Long museuId,
        String login,
        String senha) {
	
}//record DadosCadastroFuncionario