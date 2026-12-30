package io.github.abdelhakjaafari.course;

import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;

import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.Embedding;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/** Replaces the AI models, so the tests are fast and always give the same result. */
@TestConfiguration(proxyBeanMethods = false)
class FakeModels {

    /** Returns the prepared reply and remembers what it was asked. */
    static class FakeChat implements ChatModel {

        String reply;
        String lastPrompt;

        @Override
        public ChatResponse call(Prompt prompt) {
            lastPrompt = prompt.getContents();
            if (reply == null) {
                throw new IllegalStateException("The model is down");
            }
            return new ChatResponse(List.of(new Generation(new AssistantMessage(reply))));
        }
    }

    /** Counts words: two texts are similar when they share words. */
    static class WordEmbeddings implements EmbeddingModel {

        @Override
        public EmbeddingResponse call(EmbeddingRequest request) {
            List<String> texts = request.getInstructions();
            return new EmbeddingResponse(IntStream.range(0, texts.size())
                    .mapToObj(i -> new Embedding(vector(texts.get(i)), i)).toList());
        }

        @Override
        public float[] embed(Document document) {
            return vector(document.getText());
        }

        @Override
        public int dimensions() {
            return 1024;
        }

        private static float[] vector(String text) {
            float[] vector = new float[1024];
            vector[0] = 0.01f;
            for (String word : text.toLowerCase(Locale.ROOT).split("[^\\p{L}]+")) {
                if (word.length() > 3) {
                    vector[1 + Math.floorMod(word.hashCode(), 1023)] += 1;
                }
            }
            return vector;
        }
    }

    @Bean
    @Primary
    FakeChat fakeChat() {
        return new FakeChat();
    }

    @Bean
    @Primary
    WordEmbeddings wordEmbeddings() {
        return new WordEmbeddings();
    }
}
