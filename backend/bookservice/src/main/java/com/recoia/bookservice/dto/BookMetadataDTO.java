package com.recoia.bookservice.dto;

import java.util.List;

public class BookMetadataDTO {
    private String source;
    private String title;
    private String isbn;
    private String description;
    private Integer publicationYear;
    private Integer pageCount;
    private String language;
    private String coverUrl;
    private String previewUrl;
    private List<String> authors;
    private List<String> categories;
    public String getSource(){return source;} public void setSource(String v){source=v;}
    public String getTitle(){return title;} public void setTitle(String v){title=v;}
    public String getIsbn(){return isbn;} public void setIsbn(String v){isbn=v;}
    public String getDescription(){return description;} public void setDescription(String v){description=v;}
    public Integer getPublicationYear(){return publicationYear;} public void setPublicationYear(Integer v){publicationYear=v;}
    public Integer getPageCount(){return pageCount;} public void setPageCount(Integer v){pageCount=v;}
    public String getLanguage(){return language;} public void setLanguage(String v){language=v;}
    public String getCoverUrl(){return coverUrl;} public void setCoverUrl(String v){coverUrl=v;}
    public String getPreviewUrl(){return previewUrl;} public void setPreviewUrl(String v){previewUrl=v;}
    public List<String> getAuthors(){return authors;} public void setAuthors(List<String> v){authors=v;}
    public List<String> getCategories(){return categories;} public void setCategories(List<String> v){categories=v;}
}
