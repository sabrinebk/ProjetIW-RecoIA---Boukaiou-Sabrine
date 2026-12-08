package com.recoia.bookservice.controller;

import com.recoia.bookservice.dto.BookMetadataDTO;
import com.recoia.bookservice.dto.ImportReport;
import com.recoia.bookservice.service.BookMediaService;
import com.recoia.bookservice.service.BookMetadataService;
import com.recoia.bookservice.service.CatalogImportService;
import org.springframework.core.io.Resource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/books")
public class CatalogAdminController {
    private final BookMediaService media; private final CatalogImportService importer; private final BookMetadataService metadata; private final com.recoia.bookservice.service.BookService books;
    public CatalogAdminController(BookMediaService media,CatalogImportService importer,BookMetadataService metadata,com.recoia.bookservice.service.BookService books){this.media=media;this.importer=importer;this.metadata=metadata;this.books=books;}
    @PostMapping("/media") public ResponseEntity<String> upload(@RequestParam("file") MultipartFile file) throws Exception { return ResponseEntity.status(HttpStatus.CREATED).body(media.store(file)); }
    @GetMapping("/media/{filename}") public ResponseEntity<Resource> media(@PathVariable String filename) throws Exception { Resource r=media.load(filename); return ResponseEntity.ok().contentType(MediaTypeFactory.getMediaType(r).orElse(MediaType.APPLICATION_OCTET_STREAM)).body(r); }
    @PostMapping(value="/import", consumes=MediaType.MULTIPART_FORM_DATA_VALUE) public ResponseEntity<ImportReport> importCatalog(@RequestParam("file") MultipartFile file) throws Exception { return ResponseEntity.ok(importer.importFile(file)); }
    @GetMapping("/metadata/{isbn}") public ResponseEntity<BookMetadataDTO> metadata(@PathVariable String isbn){return ResponseEntity.ok(metadata.findByIsbn(isbn));}
    @PostMapping("/{bookId}/enrich") public ResponseEntity<com.recoia.bookservice.dto.BookResponse> enrich(@PathVariable Long bookId, @RequestParam String isbn) {
        BookMetadataDTO found = metadata.findByIsbn(isbn);
        return ResponseEntity.ok(books.enrichBook(bookId, found));
    }
}
