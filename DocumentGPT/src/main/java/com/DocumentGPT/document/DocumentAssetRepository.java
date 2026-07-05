package com.DocumentGPT.document;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentAssetRepository extends JpaRepository<DocumentAsset, String> {

	@Override
	@EntityGraph(attributePaths = "chunks")
	List<DocumentAsset> findAll();

	@Override
	@EntityGraph(attributePaths = "chunks")
	Optional<DocumentAsset> findById(String id);
}
