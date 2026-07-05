package com.DocumentGPT.web;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.DocumentGPT.search.SearchHit;
import com.DocumentGPT.search.SemanticSearchService;

@RestController
@RequestMapping("/api/search")
public class SearchController {

	private final SemanticSearchService search;

	public SearchController(SemanticSearchService search) {
		this.search = search;
	}

	@GetMapping
	List<SearchHit> search(@RequestParam String q, @RequestParam(defaultValue = "8") int limit) {
		return search.search(q, limit);
	}
}
