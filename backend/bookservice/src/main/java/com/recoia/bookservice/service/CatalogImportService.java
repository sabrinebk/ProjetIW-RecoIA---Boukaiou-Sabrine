package com.recoia.bookservice.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.recoia.bookservice.dto.BookRequest;
import com.recoia.bookservice.dto.ImportReport;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Service
public class CatalogImportService {
    private final BookService bookService;
    private final ObjectMapper mapper;
    public CatalogImportService(BookService bookService, ObjectMapper mapper) { this.bookService=bookService; this.mapper=mapper; }

    public ImportReport importFile(MultipartFile file) throws Exception {
        if (file == null || file.isEmpty()) throw new IllegalArgumentException("Veuillez sélectionner un fichier CSV ou JSON non vide.");
        String name = Objects.toString(file.getOriginalFilename(), "").toLowerCase(Locale.ROOT);
        if (name.endsWith(".json")) return importJson(file);
        if (name.endsWith(".csv")) return importCsv(file);
        throw new IllegalArgumentException("Format non pris en charge. Utilisez un fichier .csv ou .json.");
    }
    private ImportReport importJson(MultipartFile file) throws Exception {
        List<BookRequest> rows = mapper.readValue(file.getInputStream(), new TypeReference<List<BookRequest>>(){});
        ImportReport report = new ImportReport(); report.setTotalRows(rows.size());
        int i=0;
        for (BookRequest row: rows) { i++; try { bookService.createBook(row); report.setImported(report.getImported()+1); } catch(Exception e) { report.setRejected(report.getRejected()+1); report.addError("Ligne/élément "+i+" : "+safe(e)); } }
        return report;
    }
    private ImportReport importCsv(MultipartFile file) throws Exception {
        ImportReport report = new ImportReport();
        try (Reader reader = new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8);
             CSVParser parser = CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).setIgnoreEmptyLines(true).setTrim(true).build().parse(reader)) {
            int line=1;
            for (CSVRecord r: parser) { line++; report.setTotalRows(report.getTotalRows()+1); try {
                BookRequest b = new BookRequest();
                b.setTitle(value(r,"title")); b.setIsbn(value(r,"isbn")); b.setDescription(value(r,"description"));
                b.setPublicationYear(integer(r,"publication_year")); b.setPageCount(integer(r,"page_count"));
                b.setLanguage(value(r,"language")); b.setCoverUrl(value(r,"cover_url")); b.setPreviewUrl(value(r,"preview_url"));
                b.setAuthors(split(value(r,"authors"))); b.setCategories(split(value(r,"categories")));
                bookService.createBook(b); report.setImported(report.getImported()+1);
            } catch(Exception e) { report.setRejected(report.getRejected()+1); report.addError("Ligne "+line+" : "+safe(e)); } }
        }
        return report;
    }
    private String value(CSVRecord r,String key) { return r.isMapped(key) ? blankToNull(r.get(key)) : null; }
    private Integer integer(CSVRecord r,String key) { String v=value(r,key); return v==null?null:Integer.valueOf(v); }
    private List<String> split(String v) { return v==null?List.of():Arrays.stream(v.split("[;|]")).map(String::trim).filter(x->!x.isBlank()).toList(); }
    private String blankToNull(String s) { return s==null||s.isBlank()?null:s.trim(); }
    private String safe(Exception e) { return e.getMessage()==null?e.getClass().getSimpleName():e.getMessage(); }
}
