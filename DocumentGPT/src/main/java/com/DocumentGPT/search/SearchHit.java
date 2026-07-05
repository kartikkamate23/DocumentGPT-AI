package com.DocumentGPT.search;

public record SearchHit(
		String documentId,
		String filename,
		int chunkIndex,
		String text,
		double score) {
}
