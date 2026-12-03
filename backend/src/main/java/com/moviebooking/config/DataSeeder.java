package com.moviebooking.config;

import com.moviebooking.model.Movie;
import com.moviebooking.model.Show;
import com.moviebooking.repo.MovieRepository;
import com.moviebooking.repo.ShowRepository;
import org.springframework.boot.CommandLineRunner;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/** Seeds demo data on first start so the UI has something to show. */
@Component
public class DataSeeder implements CommandLineRunner {
    private final MovieRepository movies;
    private final ShowRepository shows;

    public DataSeeder(MovieRepository movies, ShowRepository shows) {
        this.movies = movies; this.shows = shows;
    }

    @Override
    public void run(String... args) {
        if (movies.count() > 0) return;
        List<Movie> saved = movies.saveAll(List.of(
                new Movie("Interstellar", "Sci-Fi", 169),
                new Movie("The Dark Knight", "Action", 152),
                new Movie("Inception", "Sci-Fi", 148),
                new Movie("Spider-Man: Into the Spider-Verse", "Animation", 117)));
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        int i = 0;
        for (Movie m : saved) {
            for (LocalTime t : List.of(LocalTime.of(13, 0), LocalTime.of(18, 30), LocalTime.of(21, 45))) {
                shows.save(new Show(m, LocalDateTime.of(tomorrow, t), "Screen " + (1 + (i++ % 3)),
                        new BigDecimal(t.getHour() >= 18 ? "350" : "250"), 6, 10));
            }
        }
    }
}
