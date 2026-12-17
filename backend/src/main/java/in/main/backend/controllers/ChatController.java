package in.main.backend.controllers;


import java.util.List;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import in.main.backend.dto.ChatPreparationResponse;
import in.main.backend.dto.ChatMessageRequest;
import in.main.backend.dto.ChatMessageResponse;
import in.main.backend.dto.ChatSessionResponse;
import in.main.backend.dto.CreateAssistantMessageRequest;
import in.main.backend.dto.CreateChatSessionRequest;
import in.main.backend.security.CurrentUser;
import in.main.backend.services.ChatService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {

    private final CurrentUser currentUser;
    private final ChatService chatService;

    @PostMapping("/sessions")
    public ResponseEntity<ChatSessionResponse> createSession(
            @Valid @RequestBody CreateChatSessionRequest request) {
        UUID userId = currentUser.require().getId();
        return ResponseEntity.ok(chatService.createSession(userId, request));
    }

    @GetMapping("/sessions")
    public List<ChatSessionResponse> listSessions(@RequestParam UUID repositoryId) {
        UUID userId = currentUser.require().getId();
        return chatService.listSessions(userId, repositoryId);
    }

    @GetMapping("/sessions/{id}")
    public List<ChatMessageResponse> getMessages(@PathVariable UUID id) {
        UUID userId = currentUser.require().getId();
        return chatService.getMessages(userId, id);
    }

    @PostMapping("/sessions/{id}/messages")
    public ChatPreparationResponse prepareMessage(
            @PathVariable UUID id,
            @Valid @RequestBody ChatMessageRequest request) {
        UUID userId = currentUser.require().getId();
        return chatService.prepareReply(userId, id, request.content());
    }

    @PostMapping("/sessions/{id}/messages/{messageId}/response")
    public ChatMessageResponse saveAssistantReply(
            @PathVariable UUID id,
            @PathVariable UUID messageId,
            @Valid @RequestBody CreateAssistantMessageRequest request) {
        UUID userId = currentUser.require().getId();
        return chatService.saveAssistantReply(userId, id, messageId, request);
    }
}
