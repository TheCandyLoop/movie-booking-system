package com.moviebooking.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "shows")
public class Show {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false)
    private Movie movie;
    private LocalDateTime startTime;
    private String screen;
    private BigDecimal price;
    private int rowsCount;
    private int seatsPerRow;

    protected Show() {}
    public Show(Movie movie, LocalDateTime startTime, String screen, BigDecimal price, int rowsCount, int seatsPerRow) {
        this.movie = movie; this.startTime = startTime; this.screen = screen;
        this.price = price; this.rowsCount = rowsCount; this.seatsPerRow = seatsPerRow;
    }
    public Long getId() { return id; }
    public Movie getMovie() { return movie; }
    public LocalDateTime getStartTime() { return startTime; }
    public String getScreen() { return screen; }
    public BigDecimal getPrice() { return price; }
    public int getRowsCount() { return rowsCount; }
    public int getSeatsPerRow() { return seatsPerRow; }
}
