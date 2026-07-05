package com.DocumentGPT.web;

import java.util.List;

import com.DocumentGPT.document.DocumentAsset;

public record DocumentDetail(DocumentSummary document, List<ChunkDetail> chunks) {

	public static DocumentDetail from(DocumentAsset asset) {
		return new DocumentDetail(DocumentSummary.from(asset),
				asset.getChunks().stream()
						.map(chunk -> new ChunkDetail(chunk.getChunkIndex(), chunk.getText(), chunk.getWordCount()))
						.toList());
	}
}
