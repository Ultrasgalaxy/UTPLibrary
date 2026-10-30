package com.utp.library.model;

public class Book {

    private final String id;
    private final String title;
    private final String author;
    private final String category;
    private final int year;
    private final String isbn;
    private final boolean available;

    public Book(String id, String title, String author, String category, int year, String isbn, boolean available) {
        this.id = id;
        this.title = title;
        this.author = author;
        this.category = category;
        this.year = year;
        this.isbn = isbn;
        this.available = available;
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getAuthor() {
        return author;
    }

    public String getCategory() {
        return category;
    }

    public int getYear() {
        return year;
    }

    public String getIsbn() {
        return isbn;
    }

    public boolean isAvailable() {
        return available;
    }
}