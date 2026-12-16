package rw.ac.auca.library.dto;

import java.time.LocalDateTime;

/** Standard JSON body returned for every error. */
public record ApiError(int status, String message, LocalDateTime timestamp) {
    public static ApiError of(int status, String message) {
        return new ApiError(status, message, LocalDateTime.now());
    }
}
