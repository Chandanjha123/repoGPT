package in.main.backend.services.ai;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.Embedding;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;
import org.springframework.stereotype.Component;

@Component
public class LocalCodeEmbeddingModel implements EmbeddingModel {

    public static final int DIMENSIONS = 1536;

    @Override
    public EmbeddingResponse call(EmbeddingRequest request) {
        List<String> instructions = request.getInstructions();
        List<Embedding> embeddings = new ArrayList<>(instructions.size());
        for (int i = 0; i < instructions.size(); i++) {
            embeddings.add(new Embedding(embedText(instructions.get(i)), i));
        }
        return new EmbeddingResponse(embeddings);
    }

    @Override
    public float[] embed(Document document) {
        return embedText(document.getText());
    }

    @Override
    public int dimensions() {
        return DIMENSIONS;
    }

    private float[] embedText(String text) {
        float[] vector = new float[DIMENSIONS];
        String normalized = text.replaceAll("([a-z0-9])([A-Z])", "$1 $2")
                .toLowerCase(Locale.ROOT);
        String[] tokens = normalized.split("[^\\p{L}\\p{N}]+");
        List<String> features = new ArrayList<>();

        for (int i = 0; i < tokens.length; i++) {
            if (tokens[i].isBlank()) {
                continue;
            }
            features.add(tokens[i]);
            if (i + 1 < tokens.length && !tokens[i + 1].isBlank()) {
                features.add(tokens[i] + "_" + tokens[i + 1]);
            }
        }

        for (String feature : features) {
            int hash = feature.hashCode();
            int index = Math.floorMod(hash, DIMENSIONS);
            vector[index] += hash < 0 ? -1.0f : 1.0f;
        }

        double magnitude = 0;
        for (float value : vector) {
            magnitude += value * value;
        }
        if (magnitude > 0) {
            float scale = (float) (1.0 / Math.sqrt(magnitude));
            for (int i = 0; i < vector.length; i++) {
                vector[i] *= scale;
            }
        }
        return vector;
    }
}
