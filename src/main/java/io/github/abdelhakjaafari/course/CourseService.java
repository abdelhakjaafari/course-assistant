package io.github.abdelhakjaafari.course;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.ai.document.Document;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class CourseService {

    static final String COURSE_ID = "courseId";
    static final String PAGE = "page";

    private final VectorStore passages;
    private final JdbcClient jdbc;
    private final TokenTextSplitter splitter = TokenTextSplitter.builder().withChunkSize(300).build();

    CourseService(VectorStore passages, JdbcClient jdbc) {
        this.passages = passages;
        this.jdbc = jdbc;
    }

    /** Pages are split separately, so each passage belongs to exactly one page and can be cited. */
    @Transactional
    Course add(String title, byte[] pdf) {
        List<String> pages = readPages(pdf);
        Course course = new Course(UUID.randomUUID(), title.strip(), pages.size());
        List<Document> documents = new ArrayList<>();
        for (int i = 0; i < pages.size(); i++) {
            if (!pages.get(i).isBlank()) {
                documents.add(new Document(pages.get(i), Map.of(COURSE_ID, course.id().toString(), PAGE, i + 1)));
            }
        }
        if (documents.isEmpty()) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_CONTENT,
                    "This PDF has no readable text. Scanned pages are not supported");
        }
        jdbc.sql("insert into course (id, title, pages, created_at) values (?, ?, ?, now())")
                .params(course.id(), course.title(), course.pages()).update();
        passages.add(splitter.apply(documents));
        return course;
    }

    List<Course> findAll() {
        return jdbc.sql("select id, title, pages from course order by created_at desc").query(Course.class).list();
    }

    Course find(UUID id) {
        return jdbc.sql("select id, title, pages from course where id = ?").param(id).query(Course.class).optional()
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Course not found"));
    }

    @Transactional
    void delete(UUID id) {
        find(id);
        jdbc.sql("delete from vector_store where metadata ->> 'courseId' = ?").param(id.toString()).update();
        jdbc.sql("delete from course where id = ?").param(id).update();
    }

    private static List<String> readPages(byte[] pdf) {
        try (PDDocument document = Loader.loadPDF(pdf)) {
            PDFTextStripper stripper = new PDFTextStripper();
            List<String> pages = new ArrayList<>();
            for (int page = 1; page <= document.getNumberOfPages(); page++) {
                stripper.setStartPage(page);
                stripper.setEndPage(page);
                pages.add(stripper.getText(document));
            }
            return pages;
        } catch (IOException e) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, "This file is not a readable PDF");
        }
    }
}
