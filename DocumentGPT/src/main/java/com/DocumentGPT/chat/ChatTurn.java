package com.DocumentGPT.chat;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;

@Entity
public class ChatTurn {

	@Id
	private String id = UUID.randomUUID().toString();

	private Instant createdAt = Instant.now();

	@Lob
	@Column(length = 8000)
	private String question;

	@Lob
	@Column(length = 20000)
	private String answer;

	protected ChatTurn() {
	}

	public ChatTurn(String question, String answer) {
		this.question = question;
		this.answer = answer;
	}

	public String getId() {
		return id;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public String getQuestion() {
		return question;
	}

	public String getAnswer() {
		return answer;
	}
}
