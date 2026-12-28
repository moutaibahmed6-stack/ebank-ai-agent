
package ma.projet.aiagentservice.discord;

import ma.projet.aiagentservice.controllers.AiController;

import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.requests.GatewayIntent;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

@Service
public class DiscordBotService extends ListenerAdapter {

    private final AiController aiController;

    public DiscordBotService(AiController aiController) {
        this.aiController = aiController;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void startBot() {

        String token = System.getenv("DISCORD_BOT_TOKEN");

        if (token == null || token.isBlank()) {
            System.out.println("Token Discord manquant.");
            return;
        }

        try {

            JDABuilder.createDefault(token)
                    .enableIntents(GatewayIntent.MESSAGE_CONTENT)
                    .addEventListeners(this)
                    .build()
                    .awaitReady();

            System.out.println("Bot Discord demarre !");

        } catch (Exception e) {

            System.out.println("Erreur Discord : "
                    + e.getClass().getSimpleName());
        }
    }

    @Override
    public void onMessageReceived(MessageReceivedEvent event) {

        if (event.getAuthor().isBot()) {
            return;
        }

        if (!event.isFromGuild()) {
            return;
        }

        String message = event.getMessage().getContentRaw();

        if (!message.startsWith("!bank ")) {
            return;
        }

        String question = message.substring(6).trim();

        if (question.isBlank()) {
            return;
        }

        String conversationId =
                "discord-"
                        + event.getGuild().getId()
                        + "-"
                        + event.getAuthor().getId();

        event.getChannel().sendTyping().queue();

        java.util.concurrent.CompletableFuture.runAsync(() -> {

            try {

                String answer = aiController.chat(
                        question,
                        conversationId
                );

                if (answer == null || answer.isBlank()) {
                    answer = "Aucune réponse disponible.";
                }

                for (int i = 0; i < answer.length(); i += 1900) {

                    String part = answer.substring(
                            i,
                            Math.min(i + 1900, answer.length())
                    );

                    event.getChannel()
                            .sendMessage(part)
                            .queue();
                }

            } catch (Exception e) {

                event.getChannel()
                        .sendMessage("Une erreur est survenue.")
                        .queue();
            }
        });
    }
}
