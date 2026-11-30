package com.resumescreening.service;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;

/**
 * Extracts plain text from uploaded resume files (.pdf via PDFBox, .txt as UTF-8 text).
 */
@Service
public class ResumeParserService {

    public String extractText(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded file is empty");
        }
        String filename = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase();
        String contentType = file.getContentType() == null ? "" : file.getContentType().toLowerCase();
        try {
            if (filename.endsWith(".pdf") || contentType.contains("pdf")) {
                try (PDDocument doc = PDDocument.load(file.getBytes())) {
                    String text = new PDFTextStripper().getText(doc);
                    if (text == null || text.isBlank()) {
                        throw new IllegalArgumentException("No readable text found in the PDF (it may be a scanned image)");
                    }
                    return text.strip();
                }
            }
            if (filename.endsWith(".txt") || contentType.startsWith("text/") || filename.isEmpty()) {
                return new String(file.getBytes(), StandardCharsets.UTF_8).strip();
            }
            throw new IllegalArgumentException("Unsupported file type. Please upload a .pdf or .txt file");
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalArgumentException("Could not read the uploaded file: " + e.getMessage());
        }
    }
}
