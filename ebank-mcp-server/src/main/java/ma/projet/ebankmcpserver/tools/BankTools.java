
package ma.projet.ebankmcpserver.tools;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;

@Component
public class BankTools {

    private final RestClient restClient = RestClient.create();

    @McpTool(
            name = "lister_clients",
            description = "Afficher tous les clients de la banque"
    )
    public String listerClients() {
        return restClient.get()
                .uri("http://localhost:8081/customers")
                .retrieve()
                .body(String.class);
    }

    @McpTool(
            name = "lister_comptes",
            description = "Afficher tous les comptes bancaires avec leurs soldes"
    )
    public String listerComptes() {
        return restClient.get()
                .uri("http://localhost:8082/accounts")
                .retrieve()
                .body(String.class);
    }

    @McpTool(
            name = "chercher_client",
            description = "Rechercher un client par son identifiant"
    )
    public String chercherClient(
            @McpToolParam(
                    description = "Identifiant du client",
                    required = true
            ) Long id
    ) {
        return restClient.get()
                .uri("http://localhost:8081/customers/{id}", id)
                .retrieve()
                .body(String.class);
    }

    @McpTool(
            name = "consulter_solde_par_nom",
            description = """
                Consulter le solde bancaire d'un client
                à partir de son nom, sans identifiant.
                Utiliser cet outil pour toute question
                concernant le solde d'un client nommé.
                """
    )
    public String consulterSoldeParNom(
            @McpToolParam(
                    description = "Nom du client, par exemple Ahmed",
                    required = true
            ) String nom
    ) {

        if (nom == null || nom.isBlank()) {
            return "Veuillez fournir le nom du client.";
        }

        Map[] comptes = restClient.get()
                .uri("http://localhost:8082/accounts")
                .retrieve()
                .body(Map[].class);

        if (comptes == null) {
            return "Les comptes sont indisponibles.";
        }

        StringBuilder resultat = new StringBuilder();

        for (Map compte : comptes) {

            Map client = (Map) compte.get("customer");

            if (client == null) {
                continue;
            }

            String nomClient = String.valueOf(client.get("name"));

            if (nomClient.equalsIgnoreCase(nom.trim())) {

                resultat.append("Client : ")
                        .append(nomClient)
                        .append("\nCompte : ")
                        .append(compte.get("id"))
                        .append("\nType : ")
                        .append(compte.get("type"))
                        .append("\nSolde : ")
                        .append(compte.get("balance"))
                        .append(" ")
                        .append(compte.get("currency"))
                        .append("\n\n");
            }
        }

        if (resultat.length() == 0) {
            return "Aucun compte trouvé pour le client " + nom;
        }

        return resultat.toString();
    }
}
