package com.DocumentGPT.document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.validation.constraints.NotBlank;

@Entity
public class DocumentAsset {

	@Id
	private String id = UUID.randomUUID().toString();

	@NotBlank
	private String filename;

	private String contentType;

	private long sizeBytes;

	private Instant uploadedAt = Instant.now();

	@Enumerated(EnumType.STRING)
	private DocumentStatus status = DocumentStatus.PROCESSING;

	@Lob
	@Column(length = 20000)
	private String summary;

	private String errorMessage;

	@OneToMany(mappedBy = "document", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("chunkIndex ASC")
	private List<DocumentChunk> chunks = new ArrayList<>();

	protected DocumentAsset() {
	}

	public DocumentAsset(String filename, String contentType, long sizeBytes) {
		this.filename = filename;
		this.contentType = contentType;
		this.sizeBytes = sizeBytes;
	}

	public String getId() {
		return id;
	}

	public String getFilename() {
		return filename;
	}

	public String getContentType() {
		return contentType;
	}

	public long getSizeBytes() {
		return sizeBytes;
	}

	public Instant getUploadedAt() {
		return uploadedAt;
	}

	public DocumentStatus getStatus() {
		return status;
	}

	public void setStatus(DocumentStatus status) {
		this.status = status;
	}

	public String getSummary() {
		return summary;
	}

	public void setSummary(String summary) {
		this.summary = summary;
	}

	public String getErrorMessage() {
		return errorMessage;
	}

	public void setErrorMessage(String errorMessage) {
		this.errorMessage = errorMessage;
	}

	public List<DocumentChunk> getChunks() {
		return chunks;
	}

	public void replaceChunks(List<DocumentChunk> newChunks) {
		chunks.clear();
		newChunks.forEach(chunk -> {
			chunk.setDocument(this);
			chunks.add(chunk);
		});
	}
}
