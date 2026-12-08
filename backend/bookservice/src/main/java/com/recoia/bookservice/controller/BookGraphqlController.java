package com.recoia.bookservice.controller;

import com.recoia.bookservice.dto.BookResponse;
import com.recoia.bookservice.dto.BookSearchRequest;
import com.recoia.bookservice.service.BookService;
import org.springframework.data.domain.Page;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

@Controller
public class BookGraphqlController {
    private final BookService service;
    public BookGraphqlController(BookService service){this.service=service;}
    @QueryMapping public Page<BookResponse> books(@Argument Integer page,@Argument Integer size){return service.getAllBooks(page==null?0:page,size==null?10:size,"title","ASC");}
    @QueryMapping public BookResponse book(@Argument Long id){return service.getBookById(id);}
    @QueryMapping public Page<BookResponse> searchBooks(@Argument String keyword,@Argument String author,@Argument String category,@Argument String language,@Argument Integer year,@Argument Integer page,@Argument Integer size){
        BookSearchRequest r=new BookSearchRequest();r.setKeyword(keyword);r.setAuthor(author);r.setCategory(category);r.setLanguage(language);r.setPublicationYear(year);
        return service.searchBooks(r,page==null?0:page,size==null?10:size,"title","ASC");
    }
}
