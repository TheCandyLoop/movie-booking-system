package com.moviebooking.web;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;

public final class Dtos {
    private Dtos() {}

    public record SeatDto(String label, String status) {}
    public record LockRequest(@NotEmpty @Size(max = 10) List<String> seats) {}
    public record LockResponse(String lockToken, long expiresInSeconds, List<String> seats) {}
    public record UnlockRequest(@NotEmpty List<String> seats, @NotBlank String lockToken) {}
    public record BookingRequest(@NotEmpty @Size(max = 10) List<String> seats,
                                 @NotBlank String lockToken,
                                 @NotBlank @Email String email) {}
    public record BookingResponse(String bookingRef, Long showId, List<String> seats,
                                  BigDecimal totalPrice, String email) {}
}
