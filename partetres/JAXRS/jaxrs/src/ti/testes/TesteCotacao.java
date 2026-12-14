package ti.testes;

import jakarta.ws.rs.client.Client;
import jakarta.ws.rs.client.ClientBuilder;
import jakarta.ws.rs.client.WebTarget;
import jakarta.ws.rs.core.Response;

public class TesteCotacao {
	public static void main(String[] args) {
		Client client = ClientBuilder.newClient();
		WebTarget target = client.target("http://localhost:8080/cotacao/10");
		
		Response response = target.request().get();
		System.out.println(response.readEntity(String.class));
		
	}
}
