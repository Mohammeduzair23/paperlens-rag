package com.paperlens.services;

import com.paperlens.exceptions.InvalidDocumentException;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class IngestionServiceTest {

    @Mock
    VectorStore vectorStore;
    @InjectMocks
    IngestionService ingestionService;
    @Captor
    ArgumentCaptor<List<Document>> captor;

    @Test
    void textFileIsChunkedAndStoredWithFilename() {
        var file = new MockMultipartFile("file", "notes.txt", "text/plain", "Spring AI makes RAG easy.".getBytes());

        var response = ingestionService.ingest(file, 15L);

        verify(vectorStore).add(captor.capture());
        List<Document> stored = captor.getValue();
        assertEquals(1, stored.size());
        assertEquals("notes.txt", stored.get(0).getMetadata().get(IngestionService.FILENAME_KEY));
        assertEquals(1, response.chunks());
        assertEquals(15L, stored.get(0).getMetadata()
                .get(IngestionService.USER_ID_KEY));
    }

    @Test
    void reUploadReplacesPreviousChunksBeforeAddingNewOnes() {
        var file = new MockMultipartFile("file", "notes.txt", "text/plain", "Spring AI makes RAG easy.".getBytes());

        ingestionService.ingest(file, 15L);

        InOrder order = inOrder(vectorStore);
        order.verify(vectorStore).delete(any(Filter.Expression.class));
        order.verify(vectorStore).add(anyList());
    }

    @Test
    void pdfFileIsReadAndStored() throws IOException {
        var file = new MockMultipartFile("file", "doc.pdf", "application/pdf", samplePdf("Hello PDF world"));

        ingestionService.ingest(file, 15L);
        verify(vectorStore).add(captor.capture());
        assertTrue(captor.getValue().get(0).getText().contains("Hello"));
    }

    @Test
    void corruptPdfIsRejectedAsInvalidDocument() {
        var file = new MockMultipartFile("file", "bad.pdf", "application/pdf", "this is not a pdf".getBytes());

        assertThrows(InvalidDocumentException.class, () -> ingestionService.ingest(file, 15L));
        verifyNoInteractions(vectorStore);
    }

    @Test
    void unsupportedTypeIsRejected() {
        var file = new MockMultipartFile("file", "a.docx", "application/msword", "x".getBytes());

        assertThrows(InvalidDocumentException.class, () -> ingestionService.ingest(file, 15L));
        verifyNoInteractions(vectorStore);
    }

    @Test
    void emptyFileIsRejected() {
        var file = new MockMultipartFile("file", "empty.txt", "text/plain", new byte[0]);

        assertThrows(InvalidDocumentException.class, () -> ingestionService.ingest(file, 15L));
        verifyNoInteractions(vectorStore);
    }
    @Test
    void longTextFileIsSplitIntoMultipleChunks() {
    	String content = """
    	        Employee ID: EMP101.
    	        Employee Name: Alex Morgan.
    	        Department: Finance.
    	        Office Location: Hyderabad.
    	        Designation: Software Engineer.
    	        Primary Programming Language: Java.
    	        Experience: 3 years.

    	        The employee works with the enterprise application development team.
    	        The employee is responsible for maintaining financial reporting systems.
    	        The employee also participates in code reviews and software testing.

    	        """.repeat(30);

        var file = new MockMultipartFile(
                "file",
                "employee.txt",
                "text/plain",
                content.getBytes()
        );

        ingestionService.ingest(file, 15L);

        verify(vectorStore).add(captor.capture());

        List<Document> stored = captor.getValue();
        
        assertTrue(stored.size() > 1);

        for (Document chunk : stored) {
            assertTrue(chunk.getText().length() > 5);
        }
    }
    
    private byte[] samplePdf(String text) throws IOException {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                cs.beginText();
                cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                cs.newLineAtOffset(50, 700);
                cs.showText(text);
                cs.endText();
            }
            doc.save(out);
            return out.toByteArray();
        }
    }
}