package com.DocumentGPT.document;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Component;

@Component
public class TextChunker {

	private static final int CHUNK_WORDS = 180;
	private static final int OVERLAP_WORDS = 36;

	public List<DocumentChunk> chunk(String text) {
		String[] words = text == null ? new String[0] : text.split("\\s+");
		List<DocumentChunk> chunks = new ArrayList<>();
		if (words.length == 0 || text.isBlank()) {
			return chunks;
		}
		int index = 0;
		for (int start = 0; start < words.length; start += CHUNK_WORDS - OVERLAP_WORDS) {
			int end = Math.min(words.length, start + CHUNK_WORDS);
			String chunkText = String.join(" ", java.util.Arrays.copyOfRange(words, start, end));
			chunks.add(new DocumentChunk(index++, chunkText, end - start));
			if (end == words.length) {
				break;
			}
		}
		return chunks;
	}
}
