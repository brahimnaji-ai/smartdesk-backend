package ai.brahim.smartdesk.analysis.config;

import com.google.genai.Client;
import com.google.genai.types.HttpOptions;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.google.genai.GoogleGenAiChatModel;
import org.springframework.ai.google.genai.GoogleGenAiChatOptions;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.util.Locale;

@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "smartdesk.ai.enabled", havingValue = "true")
public class AiWorkerConfiguration {
    @Bean
    ChatModel geminiChatModel(@Value("${smartdesk.ai.api-key:}") String apiKey,
                              @Value("${smartdesk.ai.model:gemini-2.5-flash}") String model,
                              @Value("${smartdesk.ai.request-timeout-ms:60000}") int requestTimeoutMs) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("SMARTDESK_GEMINI_API_KEY is required when SMARTDESK_AI_ENABLED=true");
        }
        if (requestTimeoutMs < 1000) throw new IllegalArgumentException("AI request timeout must be at least 1000 ms");
        Client client = Client.builder()
                .apiKey(apiKey)
                .httpOptions(HttpOptions.builder().timeout(requestTimeoutMs).build())
                .build();
        GoogleGenAiChatModel.ChatModel selectedModel;
        try {
            String modelName = model.toUpperCase(Locale.ROOT).replaceFirst("^GEMINI[-_]", "")
                    .replaceAll("[^A-Z0-9]+", "_").replace("FLASH_LITE", "FLASH_LIGHT");
            String enumName = "GEMINI_" + modelName;
            selectedModel = GoogleGenAiChatModel.ChatModel.valueOf(enumName);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Unsupported configured Gemini model: " + model, exception);
        }
        GoogleGenAiChatOptions options = GoogleGenAiChatOptions.builder()
                .model(selectedModel)
                .temperature(0.2)
                .responseMimeType("application/json")
                .build();
        return GoogleGenAiChatModel.builder().genAiClient(client).options(options).build();
    }

    @Bean
    ChatClient geminiChatClient(ChatModel geminiChatModel) {
        return ChatClient.builder(geminiChatModel).build();
    }
}
