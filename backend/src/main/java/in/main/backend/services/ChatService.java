package in.main.backend.services;


import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import in.main.backend.dto.ChatPreparationResponse;
import in.main.backend.dto.ChatMessageResponse;
import in.main.backend.dto.ChatSessionResponse;
import in.main.backend.dto.CreateAssistantMessageRequest;
import in.main.backend.dto.CreateChatSessionRequest;
import in.main.backend.entity.ChatMessage;
import in.main.backend.entity.ChatSession;
import in.main.backend.entity.IndexStatus;
import in.main.backend.entity.MessageRole;
import in.main.backend.entity.Repository;
import in.main.backend.exceptions.BadRequestException;
import in.main.backend.exceptions.UserNotFoundException;
import in.main.backend.repository.ChatMessageRepository;
import in.main.backend.repository.ChatSessionRepository;
import in.main.backend.services.ai.ChatPromptBuilder;
import in.main.backend.services.ai.CitationMapper;
import in.main.backend.services.ai.CodeContextRetriever;
import lombok.RequiredArgsConstructor;

/**
 * Chat sessions and the RAG chat pipeline entry point.
 *
 * <p>{@link #prepareReply} prepares the prompt and context for browser-side AI generation.
 * Each step is implemented in a dedicated class under {@code service.ai}.
 */
@Service
@RequiredArgsConstructor
public class ChatService {

    private final ChatSessionRepository chatSessionRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final RepoService repoService;
    private final CodeContextRetriever codeContextRetriever;
    private final ChatPromptBuilder chatPromptBuilder;
    private final CitationMapper citationMapper;

    @Transactional
    public ChatSessionResponse createSession(UUID userId, CreateChatSessionRequest request) {
        Repository repo = repoService.requireOwned(request.repositoryId(), userId);
        if (repo.getIndexStatus() != IndexStatus.READY) {
            throw new BadRequestException("Repository must be indexed before chatting");
        }

        String title = request.title() != null && !request.title().isBlank()
                ? request.title()
                : "Chat with " + repo.getFullName();

        ChatSession session = ChatSession.builder()
                .userId(userId)
                .repositoryId(repo.getId())
                .title(title)
                .build();
        session = chatSessionRepository.save(session);
        return toSessionResponse(session);
    }

    @Transactional(readOnly = true)
    public List<ChatSessionResponse> listSessions(UUID userId, UUID repositoryId) {
        repoService.requireOwned(repositoryId, userId);
        return chatSessionRepository
                .findByUserIdAndRepositoryIdOrderByCreatedAtDesc(userId, repositoryId)
                .stream()
                .map(this::toSessionResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ChatMessageResponse> getMessages(UUID userId, UUID sessionId) {
        ChatSession session = requireSession(userId, sessionId);
        return chatMessageRepository.findBySessionIdOrderByCreatedAtAsc(session.getId()).stream()
                .map(this::toMessageResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ChatSession requireSession(UUID userId, UUID sessionId) {
        return chatSessionRepository.findByIdAndUserId(sessionId, userId)
                .orElseThrow(() -> new UserNotFoundException("Chat session not found"));
    }

    @Transactional
    public ChatPreparationResponse prepareReply(UUID userId, UUID sessionId, String userContent) {
        ChatSession session = requireSession(userId, sessionId);
        Repository repo = repoService.requireOwned(session.getRepositoryId(), userId);
        if (repo.getIndexStatus() != IndexStatus.READY) {
            throw new BadRequestException("Repository is not ready for chat");
        }

        var retrievedContext = codeContextRetriever.retrieve(repo.getId(), userContent);
        String systemPrompt = chatPromptBuilder.systemPrompt(repo.getFullName());
        String userPrompt = chatPromptBuilder.userPrompt(retrievedContext.contextText(), userContent);

        ChatMessage userMessage = chatMessageRepository.save(ChatMessage.builder()
                .sessionId(session.getId())
                .role(MessageRole.USER)
                .content(userContent)
                .citations(citationMapper.toJson(retrievedContext.citations()))
                .build());

        return new ChatPreparationResponse(
                toMessageResponse(userMessage),
                systemPrompt,
                userPrompt);
    }

    @Transactional
    public ChatMessageResponse saveAssistantReply(
            UUID userId,
            UUID sessionId,
            UUID userMessageId,
            CreateAssistantMessageRequest request) {
        requireSession(userId, sessionId);
        ChatMessage userMessage = chatMessageRepository.findByIdAndSessionId(userMessageId, sessionId)
                .orElseThrow(() -> new UserNotFoundException("User message not found"));
        if (userMessage.getRole() != MessageRole.USER) {
            throw new BadRequestException("Assistant reply must reference a user message");
        }

        ChatMessage assistantMessage = chatMessageRepository.save(ChatMessage.builder()
                .sessionId(sessionId)
                .role(MessageRole.ASSISTANT)
                .content(request.content())
                .citations(userMessage.getCitations())
                .build());
        return toMessageResponse(assistantMessage);
    }

    private ChatSessionResponse toSessionResponse(ChatSession session) {
        return new ChatSessionResponse(
                session.getId(),
                session.getRepositoryId(),
                session.getTitle(),
                session.getCreatedAt());
    }

    private ChatMessageResponse toMessageResponse(ChatMessage message) {
        return new ChatMessageResponse(
                message.getId(),
                message.getRole(),
                message.getContent(),
                message.getRole() == MessageRole.ASSISTANT
                        ? citationMapper.fromJson(message.getCitations())
                        : List.of(),
                message.getCreatedAt());
    }
}
