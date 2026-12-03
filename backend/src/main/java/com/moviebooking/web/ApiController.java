package com.moviebooking.web;

import com.moviebooking.model.Booking;
import com.moviebooking.model.Movie;
import com.moviebooking.model.Show;
import com.moviebooking.repo.MovieRepository;
import com.moviebooking.repo.ShowRepository;
import com.moviebooking.service.BookingService;
import com.moviebooking.web.Dtos.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ApiController {

    private final MovieRepository movies;
    private final ShowRepository shows;
    private final BookingService service;

    public ApiController(MovieRepository movies, ShowRepository shows, BookingService service) {
        this.movies = movies; this.shows = shows; this.service = service;
    }

    @GetMapping("/movies")
    public List<Movie> movies() { return movies.findAll(); }

    @GetMapping("/movies/{id}/shows")
    public List<Show> showsForMovie(@PathVariable Long id) { return shows.findByMovieIdOrderByStartTimeAsc(id); }

    @GetMapping("/shows/{id}/seats")
    public List<SeatDto> seats(@PathVariable Long id) { return service.seatMap(id); }

    @PostMapping("/shows/{id}/lock")
    public LockResponse lock(@PathVariable Long id, @Valid @RequestBody LockRequest req) {
        return service.lockSeats(id, req);
    }

    @PostMapping("/shows/{id}/unlock")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unlock(@PathVariable Long id, @Valid @RequestBody UnlockRequest req) {
        service.unlockSeats(id, req);
    }

    @PostMapping("/shows/{id}/book")
    @ResponseStatus(HttpStatus.CREATED)
    public BookingResponse book(@PathVariable Long id, @Valid @RequestBody BookingRequest req) {
        return service.confirm(id, req);
    }

    @GetMapping("/bookings")
    public List<Booking> myBookings(@RequestParam String email) { return service.bookingsFor(email); }
}
