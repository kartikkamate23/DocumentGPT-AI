package com.DocumentGPT.document;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToOne;
import jakarta.validation.constraints.NotBlank;

@Entity
public class DocumentChunk {

	@Id
	private String id = UUID.randomUUID().toString();

	@ManyToOne(fetch = FetchType.LAZY)
	private DocumentAsset document;

	private int chunkIndex;

	private int wordCount;

	@Lob
	@Column(length = 12000)
	@NotBlank
	private String text;

	protected DocumentChunk() {
	}

	public DocumentChunk(int chunkIndex, String text, int wordCount) {
		this.chunkIndex = chunkIndex;
		this.text = text;
		this.wordCount = wordCount;
	}

	public String getId() {
		return id;
	}

	public DocumentAsset getDocument() {
		return document;
	}

	void setDocument(DocumentAsset document) {
		this.document = document;
	}

	public int getChunkIndex() {
		return chunkIndex;
	}

	public int getWordCount() {
		return wordCount;
	}

	public String getText() {
		return text;
	}
}
