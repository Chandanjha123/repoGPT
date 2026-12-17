package in.main.backend.dto;

import java.util.UUID;

public record UserResponse(
        UUID id,
        long githubID,
        String githubUsername,
        String displayName,
        String avatarUrl) {
}
