package in.main.backend.services.ai;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;

class LocalCodeEmbeddingModelTest {

    private final LocalCodeEmbeddingModel embeddingModel = new LocalCodeEmbeddingModel();

    @Test
    void createsStableNormalizedVectorsForCode() {
        float[] first = embeddingModel.embed(new Document("getUserDetails(userId)"));
        float[] second = embeddingModel.embed(new Document("getUserDetails(userId)"));

        assertEquals(LocalCodeEmbeddingModel.DIMENSIONS, first.length);
        assertArrayEquals(first, second);

        double magnitude = 0;
        for (float value : first) {
            magnitude += value * value;
        }
        assertTrue(Math.abs(magnitude - 1.0) < 0.0001);
    }

    @Test
    void sharesFeaturesBetweenCamelCaseIdentifiersAndPlainWords() {
        float[] identifier = embeddingModel.embed(new Document("getUserDetails"));
        float[] phrase = embeddingModel.embed(new Document("user details"));

        double similarity = 0;
        for (int i = 0; i < identifier.length; i++) {
            similarity += identifier[i] * phrase[i];
        }
        assertTrue(similarity > 0);
    }
}
