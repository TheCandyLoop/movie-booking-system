package com.moviebooking.model;

import jakarta.persistence.*;
import java.time.Instant;

/** The unique constraint is the last line of defence against double booking, even if Redis fails. */
@Entity
@Table(name = "bookings", uniqueConstraints = @UniqueConstraint(columnNames = {"show_id", "seat_label"}))
public class Booking {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "show_id", nullable = false)
    private Long showId;
    @Column(name = "seat_label", nullable = false)
    private String seatLabel;
    @Column(nullable = false)
    private String userEmail;
    @Column(nullable = false)
    private String bookingRef;
    private Instant createdAt = Instant.now();

    protected Booking() {}
    public Booking(Long showId, String seatLabel, String userEmail, String bookingRef) {
        this.showId = showId; this.seatLabel = seatLabel; this.userEmail = userEmail; this.bookingRef = bookingRef;
    }
    public Long getId() { return id; }
    public Long getShowId() { return showId; }
    public String getSeatLabel() { return seatLabel; }
    public String getUserEmail() { return userEmail; }
    public String getBookingRef() { return bookingRef; }
    public Instant getCreatedAt() { return createdAt; }
}
