package com.moviebooking.model;

import jakarta.persistence.*;

@Entity
@Table(name = "movies")
public class Movie {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String title;
    private String genre;
    private int durationMinutes;

    protected Movie() {}
    public Movie(String title, String genre, int durationMinutes) {
        this.title = title; this.genre = genre; this.durationMinutes = durationMinutes;
    }
    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getGenre() { return genre; }
    public int getDurationMinutes() { return durationMinutes; }
}
