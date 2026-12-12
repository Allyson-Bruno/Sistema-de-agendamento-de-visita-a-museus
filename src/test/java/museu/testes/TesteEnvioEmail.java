package museu.testes;

import javax.mail.MessagingException;

import museu.servico.EmailServico;

public class TesteEnvioEmail {

	public static void main(String[] args) throws MessagingException {
		String meuEmail = System.getenv("MUSEU_SMTP_USER");

		EmailServico servico = new EmailServico();
		servico.enviar(meuEmail, "VisitaMuseu - Teste de envio",
				"Envio de teste concluído. Próxima etapa: confirmação da visita.");

		System.out.println("Mensagem aceita pelo servidor SMTP.");
	}
	
}//class TesteEnvioEmail.