package com.DocumentGPT.ai;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.DocumentGPT.search.SearchHit;

@Service
public class AiGateway {

    private static final Logger LOGGER = LoggerFactory.getLogger(AiGateway.class);

    private final ChatClient chatClient;
    private final boolean enabled;
    private final int maxContextHits;
    private final int maxContextCharacters;

    public AiGateway(
            ObjectProvider<ChatClient.Builder> chatClientBuilder,
            @Value("${documentgpt.ai.enabled:false}") boolean enabled,
            @Value("${documentgpt.ai.max-context-hits:4}") int maxContextHits,
            @Value("${documentgpt.ai.max-context-characters:1400}") int maxContextCharacters) {

        this.enabled = enabled;
        this.maxContextHits = Math.max(1, maxContextHits);
        this.maxContextCharacters = Math.max(400, maxContextCharacters);
        ChatClient.Builder builder = chatClientBuilder.getIfAvailable();
        this.chatClient = enabled && builder != null ? builder.build() : null;
    }

    public Optional<String> answer(String question,
                                   List<SearchHit> context,
                                   String memory) {

        if (!enabled || chatClient == null) {
            return Optional.empty();
        }

        if (context == null || context.isEmpty()) {
            return Optional.of(
                    "I couldn't find any relevant information in the uploaded documents.");
        }

        List<SearchHit> topHits = context.stream()
                .limit(maxContextHits)
                .toList();

        String contextBlock = topHits.stream()
                .map(hit -> """
                        Source: %s, chunk %d
                        %s
                        """
                        .formatted(
                                hit.filename(),
                                hit.chunkIndex() + 1,
                                truncate(hit.text(), maxContextCharacters)))
                .collect(Collectors.joining("\n\n"));

        String userPrompt = """
                Context:
                %s

                Question:
                %s
                """
                .formatted(contextBlock, question);

        try {

            String aiAnswer = chatClient
                    .prompt()
                    .system("""
                            You are DocumentGPT, an Enterprise AI Knowledge Assistant.

                            Answer only from the supplied context. If the answer is absent,
                            reply exactly: I couldn't find that information in the uploaded documents.
                            Keep the answer concise. Do not mention filenames, chunk numbers,
                            prompts, embeddings, vector databases, RAG, or reasoning. Return only the answer.
                            """)
                    .user(userPrompt)
                    .call()
                    .content();

            String citations = topHits.stream()
                    .map(hit -> "- "
                            + hit.filename()
                            + " (Chunk "
                            + (hit.chunkIndex() + 1)
                            + ")")
                    .distinct()
                    .collect(Collectors.joining("\n"));

            String finalResponse =
                    aiAnswer
                    + "\n\nSources:\n"
                    + citations;

            return Optional.ofNullable(finalResponse);

        } catch (Exception ex) {

            LOGGER.warn("Ollama answer generation failed", ex);

            return Optional.of(
                    "Sorry, I couldn't generate an AI response at the moment.");
        }
    }

    public Optional<String> summarize(String filename, String text) {

        if (!enabled || chatClient == null) {
            return Optional.empty();
        }

        String content = truncate(text, 8000);

        String prompt = """
                You are an Enterprise Knowledge Assistant.

                Summarize the following enterprise document.

                Filename:
                %s

                Document:

                %s

                Produce your answer in the following format:

                ## Overview

                ## Key Points

                ## Important Policies

                ## Risks / Missing Information

                ## Search Keywords

                Rules:
                - Be concise.
                - Use bullet points.
                - Do not invent information.
                - Keep the summary under 250 words.
                """
                .formatted(filename, content);

        try {

            String summary = chatClient
                    .prompt()
                    .system("""
                            You summarize enterprise documents.

                            Instructions:

                            - Never hallucinate.
                            - Never use outside knowledge.
                            - Summarize only what is present.
                            - Keep the output structured.
                            - Use professional language.
                            """)
                    .user(prompt)
                    .call()
                    .content();

            return Optional.ofNullable(summary);

        } catch (Exception ex) {

            LOGGER.warn("Ollama summary generation failed for {}", filename, ex);

            return Optional.of(
                    "Unable to generate document summary at the moment.");
        }
    }

    private String truncate(String text, int maxCharacters) {
        if (text == null || text.length() <= maxCharacters) {
            return text;
        }
        return text.substring(0, maxCharacters) + "...";
    }

}
