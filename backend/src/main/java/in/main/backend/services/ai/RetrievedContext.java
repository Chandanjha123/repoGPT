package in.main.backend.services.ai;


import java.util.List;

import in.main.backend.dto.CitationDto;

public record RetrievedContext(
        List<CitationDto> citations,
        String contextText) {
}
