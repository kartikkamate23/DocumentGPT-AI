package com.DocumentGPT.web;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.DocumentGPT.chat.AskResponse;
import com.DocumentGPT.chat.ChatTurn;
import com.DocumentGPT.chat.KnowledgeAssistantService;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

	private final KnowledgeAssistantService assistant;

	public ChatController(KnowledgeAssistantService assistant) {
		this.assistant = assistant;
	}

	@PostMapping
	AskResponse ask(@Valid @RequestBody AskRequest request) {
		return assistant.ask(request.question());
	}

	@GetMapping("/memory")
	List<ChatTurn> memory() {
		return assistant.memory();
	}

	public record AskRequest(@NotBlank String question) {
	}
}
