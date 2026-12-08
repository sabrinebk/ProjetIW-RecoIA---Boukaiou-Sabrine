package com.recoia.bookservice.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.recoia.bookservice.dto.BookMetadataDTO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriUtils;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Service
public class BookMetadataService {
    private final RestClient client=RestClient.create();
    @Value("${recoia.catalog.google-books-url:https://www.googleapis.com/books/v1/volumes}") private String googleUrl;
    @Value("${recoia.catalog.open-library-url:https://openlibrary.org/search.json}") private String openUrl;

    public BookMetadataDTO findByIsbn(String isbn) {
        if(isbn==null||isbn.isBlank()) throw new IllegalArgumentException("ISBN obligatoire.");
        BookMetadataDTO google=google(isbn.trim()); if(google!=null) return google;
        BookMetadataDTO open=openLibrary(isbn.trim()); if(open!=null) return open;
        throw new IllegalArgumentException("Aucune métadonnée trouvée pour cet ISBN dans Google Books ou Open Library.");
    }
    private BookMetadataDTO google(String isbn) {
        try {
            JsonNode root=client.get().uri(googleUrl+"?q=isbn:"+UriUtils.encodeQueryParam(isbn, StandardCharsets.UTF_8)).retrieve().body(JsonNode.class);
            JsonNode info=root.path("items").path(0).path("volumeInfo"); if(info.isMissingNode()) return null;
            BookMetadataDTO d=new BookMetadataDTO(); d.setSource("Google Books"); d.setTitle(text(info,"title")); d.setDescription(text(info,"description"));
            d.setPublicationYear(year(text(info,"publishedDate"))); d.setPageCount(info.path("pageCount").isInt()?info.path("pageCount").asInt():null);
            d.setLanguage(text(info,"language")); d.setPreviewUrl(text(info,"previewLink"));
            JsonNode image=info.path("imageLinks"); d.setCoverUrl(text(image,"thumbnail")); d.setAuthors(strings(info.path("authors"))); d.setCategories(strings(info.path("categories"))); d.setIsbn(isbn); return d;
        } catch(Exception ignored) { return null; }
    }
    private BookMetadataDTO openLibrary(String isbn) {
        try {
            JsonNode root=client.get().uri(openUrl+"?isbn="+UriUtils.encodeQueryParam(isbn, StandardCharsets.UTF_8)+"&limit=1").retrieve().body(JsonNode.class);
            JsonNode doc=root.path("docs").path(0); if(doc.isMissingNode()) return null;
            BookMetadataDTO d=new BookMetadataDTO(); d.setSource("Open Library"); d.setIsbn(isbn); d.setTitle(text(doc,"title"));
            d.setPublicationYear(doc.path("first_publish_year").isInt()?doc.path("first_publish_year").asInt():null);
            d.setPageCount(doc.path("number_of_pages_median").isInt()?doc.path("number_of_pages_median").asInt():null);
            d.setLanguage(first(doc.path("language"))); d.setAuthors(strings(doc.path("author_name"))); d.setCategories(strings(doc.path("subject")));
            String key=text(doc,"cover_i"); if(key!=null) d.setCoverUrl("https://covers.openlibrary.org/b/id/"+key+"-L.jpg"); return d;
        } catch(Exception ignored) { return null; }
    }
    private String text(JsonNode n,String f){JsonNode x=n.path(f);return x.isMissingNode()||x.isNull()?null:x.asText();}
    private Integer year(String v){if(v==null||v.length()<4)return null;try{return Integer.valueOf(v.substring(0,4));}catch(Exception e){return null;}}
    private List<String> strings(JsonNode n){List<String> a=new ArrayList<>();if(n.isArray())n.forEach(x->{if(x.isTextual())a.add(x.asText());});return a;}
    private String first(JsonNode n){return n.isArray()&&!n.isEmpty()?n.get(0).asText():null;}
}
