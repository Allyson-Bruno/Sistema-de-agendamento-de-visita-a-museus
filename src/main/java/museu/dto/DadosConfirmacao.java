package museu.dto;

public record DadosConfirmacao(
        String email,
        boolean termoAceito,
        int totalVisitantes,
        Long vagasDisponiveis) {

}//record DadosConfirmacao.