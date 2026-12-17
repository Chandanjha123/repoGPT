package in.main.backend.services.ai;

public final class RagSettings {
    /** How many code chunks to fetch from the vector database per question. */
    public static final int TOP_K_CHUNKS = 8;

    /** Metadata key stored on each indexed document. */
    public static final String METADATA_REPO_ID = "repoId";

    public static final String EMBEDDING_VERSION = "local-code-hash-v1";

    private RagSettings() {
    }
}
