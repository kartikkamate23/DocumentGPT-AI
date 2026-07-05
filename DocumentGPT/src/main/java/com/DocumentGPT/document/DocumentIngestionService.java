package com.DocumentGPT.document;

import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.DocumentGPT.ai.AiGateway;

@Service
public class DocumentIngestionService {

	private final DocumentAssetRepository documents;
	private final DocumentParserService parser;
	private final TextChunker chunker;
	private final AiGateway aiGateway;

	public DocumentIngestionService(DocumentAssetRepository documents, DocumentParserService parser,
			TextChunker chunker, AiGateway aiGateway) {
		this.documents = documents;
		this.parser = parser;
		this.chunker = chunker;
		this.aiGateway = aiGateway;
	}

	@Transactional
	public DocumentAsset ingest(MultipartFile file) {
		DocumentAsset asset = new DocumentAsset(cleanFilename(file.getOriginalFilename()), file.getContentType(),
				file.getSize());
		documents.save(asset);
		try {
			ParsedDocument parsed = parser.parse(file);
			List<DocumentChunk> chunks = chunker.chunk(parsed.text());
			if (chunks.isEmpty()) {
				throw new IllegalArgumentException("The document did not contain extractable text.");
			}
			asset.replaceChunks(chunks);
			asset.setSummary(aiGateway.summarize(asset.getFilename(), parsed.text())
					.orElseGet(() -> fallbackSummary(asset.getFilename(), parsed.text(), chunks.size())));
			asset.setStatus(DocumentStatus.READY);
		}
		catch (RuntimeException ex) {
			asset.setStatus(DocumentStatus.FAILED);
			asset.setErrorMessage(ex.getMessage());
		}
		return documents.save(asset);
	}

	@Transactional(readOnly = true)
	public List<DocumentAsset> list() {
		return documents.findAll().stream()
				.sorted(Comparator.comparing(DocumentAsset::getUploadedAt).reversed())
				.toList();
	}

	@Transactional(readOnly = true)
	public DocumentAsset get(String id) {
		return documents.findById(id).orElseThrow(() -> new IllegalArgumentException("Document not found."));
	}

	@Transactional
	public void delete(String id) {
		documents.deleteById(id);
	}

	private String cleanFilename(String filename) {
		return filename == null || filename.isBlank() ? "untitled-document" : filename.replaceAll("[\\\\/]+", "_");
	}

	private String fallbackSummary(String filename, String text, int chunkCount) {
		String preview = text.length() > 700 ? text.substring(0, 700) + "..." : text;
		return "Indexed %s into %d retrieval chunks. Preview: %s".formatted(filename, chunkCount, preview);
	}
}
