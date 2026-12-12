package museu.servico;

import java.util.Properties;

import javax.enterprise.context.ApplicationScoped;
import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.Session;
import javax.mail.Transport;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeMessage;

import museu.dto.DadosComprovante;

@ApplicationScoped
public class EmailServico {

	public void enviar(String destinatario, String assunto, String corpo) throws MessagingException {

		String host = lerVariavel("MUSEU_SMTP_HOST");
		String porta = lerVariavel("MUSEU_SMTP_PORT");
		String usuario = lerVariavel("MUSEU_SMTP_USER");
		String senha = lerVariavel("MUSEU_SMTP_PASSWORD");

		Properties propriedades = new Properties();
		propriedades.setProperty("mail.smtp.host", host);
		propriedades.setProperty("mail.smtp.port", porta);
		propriedades.setProperty("mail.smtp.auth", "true");
		propriedades.setProperty("mail.smtp.starttls.enable", "true");
		propriedades.setProperty("mail.smtp.starttls.required", "true");
		propriedades.setProperty("mail.smtp.ssl.checkserveridentity", "true");
		propriedades.setProperty("mail.smtp.connectiontimeout", "10000");
		propriedades.setProperty("mail.smtp.timeout", "15000");
		propriedades.setProperty("mail.smtp.writetimeout", "15000");

		Session sessao = Session.getInstance(propriedades);
		MimeMessage mensagem = new MimeMessage(sessao);

		mensagem.setFrom(new InternetAddress(usuario));
		mensagem.setRecipient(Message.RecipientType.TO, new InternetAddress(destinatario, true));
		mensagem.setSubject(assunto, "UTF-8");
		mensagem.setText(corpo, "UTF-8");

		Transport.send(mensagem, usuario, senha);
	}

	public void enviarCancelamento(DadosComprovante resultado) throws MessagingException {

		MensagemComprovante mensagem = new MensagemComprovante();

		enviar(resultado.emailResponsavel(), mensagem.assuntoCancelamento(resultado),
				mensagem.montarCorpoCancelamento(resultado));
	}

	private String lerVariavel(String nome) {
		String valor = System.getenv(nome);

		if (valor == null || valor.isBlank()) {
			throw new IllegalStateException("Variável de ambiente ausente: " + nome);
		}

		return valor;
	}

}// class EmailServico.