package com.DocumentGPT.chat;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.DocumentGPT.ai.AiGateway;
import com.DocumentGPT.search.SearchHit;
import com.DocumentGPT.search.SemanticSearchService;

@Service
public class KnowledgeAssistantService {

	private final SemanticSearchService search;
	private final AiGateway aiGateway;
	private final ChatTurnRepository chatTurns;

	public KnowledgeAssistantService(SemanticSearchService search, AiGateway aiGateway, ChatTurnRepository chatTurns) {
		this.search = search;
		this.aiGateway = aiGateway;
		this.chatTurns = chatTurns;
	}

	@Transactional
	public AskResponse ask(String question) {
		List<SearchHit> hits = search.search(question, 4);
		String memory = chatTurns.findTop6ByOrderByCreatedAtDesc().stream()
				.map(turn -> "Q: %s\nA: %s".formatted(turn.getQuestion(), turn.getAnswer()))
				.collect(Collectors.joining("\n\n"));
		String answer = aiGateway.answer(question, hits, memory).orElseGet(() -> fallbackAnswer(question, hits));
		chatTurns.save(new ChatTurn(question, answer));
		return new AskResponse(answer, hits);
	}

	@Transactional(readOnly = true)
	public List<ChatTurn> memory() {
		return chatTurns.findTop6ByOrderByCreatedAtDesc();
	}

	private String fallbackAnswer(String question, List<SearchHit> hits) {
		if (hits.isEmpty()) {
			return "I could not find enough document context for: \"%s\". Upload more documents or try a more specific question."
					.formatted(question);
		}
		String citations = hits.stream()
				.limit(3)
				.map(hit -> "- %s, chunk %d: %s".formatted(hit.filename(), hit.chunkIndex() + 1, abbreviate(hit.text())))
				.collect(Collectors.joining("\n"));
		return "Here are the most relevant passages I found:\n\n" + citations
				+ "\n\nStart Ollama and keep `documentgpt.ai.enabled=true` to generate a natural-language RAG answer from these citations.";
	}

	private String abbreviate(String text) {
		return text.length() > 420 ? text.substring(0, 420) + "..." : text;
	}
}
