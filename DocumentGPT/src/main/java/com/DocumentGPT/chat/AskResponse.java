package com.DocumentGPT.chat;

import java.util.List;

import com.DocumentGPT.search.SearchHit;

public record AskResponse(String answer, List<SearchHit> citations) {
}
