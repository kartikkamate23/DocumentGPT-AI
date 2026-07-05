package com.DocumentGPT.chat;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ChatTurnRepository extends JpaRepository<ChatTurn, String> {

	List<ChatTurn> findTop6ByOrderByCreatedAtDesc();
}
