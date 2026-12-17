package in.main.backend.dto;

public record ChatPreparationResponse(
        ChatMessageResponse userMessage,
        String systemPrompt,
        String userPrompt) {
}
