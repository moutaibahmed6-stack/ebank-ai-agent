
package ma.projet.aiagentservice.telegram;

import ma.projet.aiagentservice.controllers.AiController;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Service
public class TelegramBotService {

    private final AiController aiController;
    private final RestClient restClient = RestClient.create();

    private final String token =
            System.getenv("TELEGRAM_BOT_TOKEN");

    private long offset = 0;

    public TelegramBotService(AiController aiController) {
        this.aiController = aiController;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void startBot() {

        if (token == null || token.isBlank()) {
            System.out.println("Token Telegram manquant.");
            return;
        }

        Thread thread = new Thread(this::pollMessages);
        thread.setDaemon(true);
        thread.start();

        System.out.println("Bot Telegram demarre !");
    }

    private void pollMessages() {

        while (!Thread.currentThread().isInterrupted()) {

            try {

                Map response = restClient.get()
                        .uri("https://api.telegram.org/bot"
                                + token
                                + "/getUpdates?timeout=20&offset="
                                + offset)
                        .retrieve()
                        .body(Map.class);

                if (response == null) {
                    continue;
                }

                List<Map> updates =
                        (List<Map>) response.get("result");

                if (updates == null) {
                    continue;
                }

                for (Map update : updates) {

                    offset = ((Number) update.get("update_id"))
                            .longValue() + 1;

                    Map message = (Map) update.get("message");

                    if (message == null) {
                        continue;
                    }

                    Map chat = (Map) message.get("chat");

                    if (chat == null ||
                            !"private".equals(chat.get("type"))) {
                        continue;
                    }

                    long chatId =
                            ((Number) chat.get("id")).longValue();

                    String question =
                            (String) message.get("text");

                    if (question == null) {
                        continue;
                    }

                    if (question.equals("/start")) {

                        sendMessage(chatId,
                                "Bienvenue dans EBank AI Assistant ! "
                                        + "Posez-moi une question bancaire.");

                    } else {

                        try {

                            String answer = aiController.chat(
                                    question,
                                    "telegram-v2-" + chatId
                            );

                            sendMessage(chatId,
                                    answer == null || answer.isBlank()
                                            ? "Aucune réponse disponible."
                                            : answer);

                        } catch (Exception e) {

                            sendMessage(chatId,
                                    "Une erreur est survenue. "
                                            + "Veuillez réessayer.");
                        }
                    }
                }

            } catch (Exception e) {

                System.out.println(
                        "Erreur Telegram : "
                                + e.getClass().getSimpleName());

                try {
                    Thread.sleep(3000);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }
    }

    private void sendMessage(long chatId, String text) {

        text = text.replace("**", "");

        for (int i = 0; i < text.length(); i += 3500) {

            String part = text.substring(
                    i,
                    Math.min(i + 3500, text.length())
            );

            restClient.post()
                    .uri("https://api.telegram.org/bot"
                            + token + "/sendMessage")
                    .body(Map.of(
                            "chat_id", chatId,
                            "text", part
                    ))
                    .retrieve()
                    .toBodilessEntity();
        }
    }
}
