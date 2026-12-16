package rw.ac.auca.library.controller;

import rw.ac.auca.library.dto.ReservationDtos.ReservationCreate;
import rw.ac.auca.library.dto.ReservationDtos.ReservationResponse;
import rw.ac.auca.library.service.CurrentUserService;
import rw.ac.auca.library.service.ReservationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/reservations")
public class ReservationController {

    private final ReservationService service;
    private final CurrentUserService currentUser;

    public ReservationController(ReservationService service, CurrentUserService currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @PostMapping
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ReservationResponse> create(@Valid @RequestBody ReservationCreate body) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(currentUser.get(), body.bookId()));
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('STUDENT')")
    public List<ReservationResponse> mine() {
        return service.listMine(currentUser.get());
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('LIBRARIAN','ADMIN')")
    public List<ReservationResponse> all() {
        return service.listAll();
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasRole('STUDENT')")
    public ReservationResponse cancel(@PathVariable Long id) {
        return service.cancel(id, currentUser.get());
    }
}
