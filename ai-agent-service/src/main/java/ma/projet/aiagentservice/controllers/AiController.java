
package ma.projet.aiagentservice.controllers;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.ai.tool.ToolCallback;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/api/ai")
public class AiController {

    private final ChatClient chatClient;
    private final SyncMcpToolCallbackProvider mcpTools;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public AiController(
            ChatClient.Builder builder,
            SyncMcpToolCallbackProvider mcpTools,
            ChatMemory chatMemory) {

        this.mcpTools = mcpTools;

        this.chatClient = builder
                .defaultSystem("""
                    Tu es EBank AI Assistant.
                    Réponds toujours en français.

                    CONVERSATION :

                    Tu peux discuter normalement avec l'utilisateur.
                    Retiens les informations personnelles qu'il te donne.
                    Utilise les messages précédents pour lui répondre.
                    Son prénom ne correspond pas forcément
                    à un client bancaire.

                    RÈGLES BANCAIRES :

                    Pour afficher les clients, utilise lister_clients.

                    Pour consulter un solde par nom,
                    utilise consulter_solde_par_nom.

                    Pour afficher les comptes, utilise lister_comptes.

                    Pour rechercher un client par identifiant,
                    utilise chercher_client.

                    N'invente jamais de données bancaires.
                    Ne modifie jamais les montants retournés.
                    Respecte la devise retournée par les outils.

                    Si une information est indisponible,
                    indique-le clairement.

                    Réponds simplement, sans Markdown.
                    """)
                .defaultAdvisors(
                        MessageChatMemoryAdvisor
                                .builder(chatMemory)
                                .build()
                )
                .build();
    }

    @GetMapping("/chat")
    public String chat(
            @RequestParam String question,
            @RequestParam(defaultValue = "C1")
            String conversationId) {

        String q = question.toLowerCase(Locale.ROOT);

        // Consultation directe du solde via MCP
        if (q.contains("solde")) {

            Pattern pattern = Pattern.compile(
                    "(?:solde\\s+(?:du\\s+compte\\s+)?(?:de\\s+|d['’]))"
                            + "([\\p{L}][\\p{L} '’-]*)\\s*[?!.]*$",
                    Pattern.CASE_INSENSITIVE
                            | Pattern.UNICODE_CASE
            );

            Matcher matcher = pattern.matcher(question.trim());

            if (matcher.find()) {

                String nom = matcher.group(1).trim();

                return consulterSoldeExact(nom);
            }

            return "Pour consulter un solde, indiquez le nom "
                    + "du client. Exemple : Quel est le solde "
                    + "du compte de Ahmed ?";
        }

        boolean questionBancaire =
                q.contains("compte")
                        || q.contains("client")
                        || q.contains("banque")
                        || q.contains("bancaire")
                        || q.contains("mad")
                        || q.contains("identifiant")
                        || q.contains("épargne");

        var prompt = chatClient.prompt()
                .user(question)
                .advisors(a -> a.param(
                        ChatMemory.CONVERSATION_ID,
                        conversationId
                ));

        if (questionBancaire) {

            return prompt
                    .tools(mcpTools)
                    .call()
                    .content();
        }

        return prompt
                .call()
                .content();
    }

    private String consulterSoldeExact(String nom) {

        try {

            for (ToolCallback tool : mcpTools.getToolCallbacks()) {

                String toolName = tool.getToolDefinition().name();

                if (toolName.endsWith("consulter_solde_par_nom")) {

                    String arguments = objectMapper.writeValueAsString(
                            Map.of("nom", nom)
                    );

                    String resultat = tool.call(arguments);

                    if (resultat == null || resultat.isBlank()) {

                        return "Information bancaire indisponible.";
                    }

                    return nettoyerResultat(resultat);
                }
            }

            return "Outil de consultation du solde indisponible.";

        } catch (Exception e) {

            return "Impossible de consulter le solde actuellement.";
        }
    }

    // Extraction du texte retourné par le serveur MCP
    private String nettoyerResultat(String resultat) {

        try {

            JsonNode json = objectMapper.readTree(resultat);

            if (json.isArray()) {

                StringBuilder texte = new StringBuilder();

                for (JsonNode element : json) {

                    if (element.has("text")) {

                        texte.append(element.get("text").asText())
                                .append("\n");
                    }
                }

                if (!texte.toString().isBlank()) {

                    return texte.toString().trim();
                }
            }

            if (json.has("text")) {

                return json.get("text").asText().trim();
            }

            if (json.isTextual()) {

                return json.asText().trim();
            }

        } catch (Exception e) {

            return resultat.trim();
        }

        return resultat.trim();
    }
}
