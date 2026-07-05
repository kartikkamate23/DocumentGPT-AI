package com.DocumentGPT.web;

import java.util.List;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.DocumentGPT.document.DocumentAsset;
import com.DocumentGPT.document.DocumentIngestionService;

@RestController
@RequestMapping("/api/documents")
public class DocumentController {

	private final DocumentIngestionService ingestion;

	public DocumentController(DocumentIngestionService ingestion) {
		this.ingestion = ingestion;
	}

	@GetMapping
	List<DocumentSummary> list() {
		return ingestion.list().stream().map(DocumentSummary::from).toList();
	}

	@PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	DocumentSummary upload(@RequestParam("file") MultipartFile file) {
		return DocumentSummary.from(ingestion.ingest(file));
	}

	@GetMapping("/{id}")
	DocumentDetail detail(@PathVariable String id) {
		return DocumentDetail.from(ingestion.get(id));
	}

	@DeleteMapping("/{id}")
	void delete(@PathVariable String id) {
		ingestion.delete(id);
	}
}
