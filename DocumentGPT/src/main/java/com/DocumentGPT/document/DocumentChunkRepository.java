package com.DocumentGPT.document;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentChunkRepository extends JpaRepository<DocumentChunk, String> {

	@EntityGraph(attributePaths = "document")
	List<DocumentChunk> findAllByDocumentStatus(DocumentStatus status);
}
