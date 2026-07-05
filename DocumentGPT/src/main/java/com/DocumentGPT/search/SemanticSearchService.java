package com.DocumentGPT.search;

import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.DocumentGPT.document.DocumentChunk;
import com.DocumentGPT.document.DocumentChunkRepository;
import com.DocumentGPT.document.DocumentStatus;

@Service
public class SemanticSearchService {

	private static final Set<String> STOP_WORDS = Set.of("a", "an", "and", "are", "as", "at", "be", "by", "for",
			"from", "has", "in", "is", "it", "of", "on", "or", "that", "the", "this", "to", "was", "were", "with");

	private final DocumentChunkRepository chunks;

	public SemanticSearchService(DocumentChunkRepository chunks) {
		this.chunks = chunks;
	}

	public List<SearchHit> search(String query, int limit) {
		Map<String, Double> queryVector = vectorize(query);
		String normalizedQuery = normalize(query);
		return chunks.findAllByDocumentStatus(DocumentStatus.READY).stream()
				.map(chunk -> toHit(chunk, queryVector, normalizedQuery))
				.filter(hit -> hit.score() > 0.02)
				.sorted(Comparator.comparingDouble(SearchHit::score).reversed())
				.limit(Math.max(1, Math.min(limit, 12)))
				.toList();
	}

	private SearchHit toHit(DocumentChunk chunk, Map<String, Double> queryVector, String normalizedQuery) {
		Map<String, Double> chunkVector = vectorize(chunk.getText());
		double score = cosine(queryVector, chunkVector);
		if (!normalizedQuery.isBlank() && normalize(chunk.getText()).contains(normalizedQuery)) {
			score += 0.25;
		}
		return new SearchHit(chunk.getDocument().getId(), chunk.getDocument().getFilename(), chunk.getChunkIndex(),
				chunk.getText(), score);
	}

	private Map<String, Double> vectorize(String text) {
		List<String> tokens = tokenize(text);
		if (tokens.isEmpty()) {
			return Map.of();
		}
		Map<String, Long> counts = tokens.stream()
				.collect(Collectors.groupingBy(Function.identity(), LinkedHashMap::new, Collectors.counting()));
		double length = tokens.size();
		return counts.entrySet().stream()
				.collect(Collectors.toMap(Map.Entry::getKey, entry -> entry.getValue() / length));
	}

	private List<String> tokenize(String text) {
		return Arrays.stream(normalize(text).split("[^a-z0-9]+"))
				.filter(token -> token.length() > 2)
				.filter(token -> !STOP_WORDS.contains(token))
				.toList();
	}

	private String normalize(String text) {
		return text == null ? "" : text.toLowerCase(Locale.ROOT);
	}

	private double cosine(Map<String, Double> left, Map<String, Double> right) {
		if (left.isEmpty() || right.isEmpty()) {
			return 0;
		}
		double dot = 0;
		for (Map.Entry<String, Double> entry : left.entrySet()) {
			dot += entry.getValue() * right.getOrDefault(entry.getKey(), 0.0);
		}
		double leftMagnitude = Math.sqrt(left.values().stream().mapToDouble(v -> v * v).sum());
		double rightMagnitude = Math.sqrt(right.values().stream().mapToDouble(v -> v * v).sum());
		if (leftMagnitude == 0 || rightMagnitude == 0) {
			return 0;
		}
		return dot / (leftMagnitude * rightMagnitude);
	}
}
