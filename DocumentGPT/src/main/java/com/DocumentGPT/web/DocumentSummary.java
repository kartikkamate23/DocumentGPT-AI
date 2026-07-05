package com.DocumentGPT.web;

import java.time.Instant;

import com.DocumentGPT.document.DocumentAsset;
import com.DocumentGPT.document.DocumentStatus;

public record DocumentSummary(
		String id,
		String filename,
		String contentType,
		long sizeBytes,
		Instant uploadedAt,
		DocumentStatus status,
		int chunks,
		String summary,
		String errorMessage) {

	public static DocumentSummary from(DocumentAsset asset) {
		return new DocumentSummary(asset.getId(), asset.getFilename(), asset.getContentType(), asset.getSizeBytes(),
				asset.getUploadedAt(), asset.getStatus(), asset.getChunks().size(), asset.getSummary(),
				asset.getErrorMessage());
	}
}
