package com.moviebooking.repo;

import com.moviebooking.model.Booking;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Collection;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    List<Booking> findByShowId(Long showId);
    boolean existsByShowIdAndSeatLabelIn(Long showId, Collection<String> seatLabels);
    List<Booking> findByUserEmailOrderByCreatedAtDesc(String userEmail);
}
