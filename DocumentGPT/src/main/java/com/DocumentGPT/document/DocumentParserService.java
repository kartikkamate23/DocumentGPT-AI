package com.DocumentGPT.document;

import java.io.InputStream;

import org.apache.tika.Tika;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class DocumentParserService {

	private static final int MAX_CHARACTERS = 1_000_000;

	private final Tika tika = new Tika();

	public ParsedDocument parse(MultipartFile file) {
		try (InputStream inputStream = file.getInputStream()) {
			String text = tika.parseToString(inputStream);
			if (text.length() > MAX_CHARACTERS) {
				text = text.substring(0, MAX_CHARACTERS);
			}
			return new ParsedDocument(normalize(text));
		}
		catch (Exception ex) {
			throw new IllegalArgumentException("Could not read " + file.getOriginalFilename() + ": " + ex.getMessage(), ex);
		}
	}

	private String normalize(String value) {
		if (value == null) {
			return "";
		}
		return value.replace('\u0000', ' ')
				.replaceAll("[\\t\\x0B\\f\\r]+", " ")
				.replaceAll(" *\\n{2,} *", "\n\n")
				.replaceAll(" {2,}", " ")
				.trim();
	}
}
