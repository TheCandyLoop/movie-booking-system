package com.moviebooking.service;

import com.moviebooking.model.Booking;
import com.moviebooking.model.Show;
import com.moviebooking.repo.BookingRepository;
import com.moviebooking.repo.ShowRepository;
import com.moviebooking.web.ApiException;
import com.moviebooking.web.Dtos.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;

@Service
public class BookingService {

    private final ShowRepository shows;
    private final BookingRepository bookings;
    private final SeatLockService locks;

    public BookingService(ShowRepository shows, BookingRepository bookings, SeatLockService locks) {
        this.shows = shows; this.bookings = bookings; this.locks = locks;
    }

    private Show getShow(Long id) {
        return shows.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Show not found"));
    }

    static List<String> seatLabels(Show show) {
        List<String> labels = new ArrayList<>();
        for (int r = 0; r < show.getRowsCount(); r++) {
            for (int n = 1; n <= show.getSeatsPerRow(); n++) {
                labels.add((char) ('A' + r) + String.valueOf(n));
            }
        }
        return labels;
    }

    private List<String> validate(Show show, List<String> requested) {
        List<String> seats = requested.stream().map(String::trim).map(String::toUpperCase).distinct().toList();
        Set<String> valid = new HashSet<>(seatLabels(show));
        for (String s : seats) {
            if (!valid.contains(s)) throw new ApiException(HttpStatus.BAD_REQUEST, "Unknown seat: " + s);
        }
        return seats;
    }

    public List<SeatDto> seatMap(Long showId) {
        Show show = getShow(showId);
        List<String> labels = seatLabels(show);
        Set<String> booked = new HashSet<>();
        bookings.findByShowId(showId).forEach(b -> booked.add(b.getSeatLabel()));
        Set<String> locked = locks.lockedSeats(showId, labels);
        return labels.stream()
                .map(l -> new SeatDto(l, booked.contains(l) ? "BOOKED" : locked.contains(l) ? "LOCKED" : "AVAILABLE"))
                .toList();
    }

    public LockResponse lockSeats(Long showId, LockRequest req) {
        Show show = getShow(showId);
        List<String> seats = validate(show, req.seats());

        if (bookings.existsByShowIdAndSeatLabelIn(showId, seats)) {
            throw new ApiException(HttpStatus.CONFLICT, "One or more seats are already booked");
        }
        String token = locks.tryLock(showId, seats).orElseThrow(() ->
                new ApiException(HttpStatus.CONFLICT, "One or more seats are being held by another customer"));

        // Re-check after locking: a booking may have been confirmed between the first check and the lock.
        if (bookings.existsByShowIdAndSeatLabelIn(showId, seats)) {
            locks.release(showId, seats, token);
            throw new ApiException(HttpStatus.CONFLICT, "One or more seats are already booked");
        }
        return new LockResponse(token, locks.ttlSeconds(), seats);
    }

    public void unlockSeats(Long showId, UnlockRequest req) {
        locks.release(showId, req.seats().stream().map(String::toUpperCase).toList(), req.lockToken());
    }

    public BookingResponse confirm(Long showId, BookingRequest req) {
        Show show = getShow(showId);
        List<String> seats = validate(show, req.seats());

        if (!locks.ownsAll(showId, seats, req.lockToken())) {
            throw new ApiException(HttpStatus.GONE, "Your seat hold has expired. Please select your seats again.");
        }
        String ref = "MB-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        List<Booking> rows = seats.stream().map(s -> new Booking(showId, s, req.email(), ref)).toList();
        try {
            bookings.saveAll(rows);
        } catch (DataIntegrityViolationException e) {
            locks.release(showId, seats, req.lockToken());
            throw new ApiException(HttpStatus.CONFLICT, "One or more seats were just booked by someone else");
        }
        locks.release(showId, seats, req.lockToken());
        BigDecimal total = show.getPrice().multiply(BigDecimal.valueOf(seats.size()));
        return new BookingResponse(ref, showId, seats, total, req.email());
    }

    public List<Booking> bookingsFor(String email) {
        return bookings.findByUserEmailOrderByCreatedAtDesc(email);
    }
}
