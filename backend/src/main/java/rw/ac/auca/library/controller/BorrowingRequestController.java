package rw.ac.auca.library.controller;

import rw.ac.auca.library.dto.BorrowingDtos.BorrowRequestCreate;
import rw.ac.auca.library.dto.BorrowingDtos.BorrowingRequestResponse;
import rw.ac.auca.library.dto.BorrowingDtos.BorrowingResponse;
import rw.ac.auca.library.dto.BorrowingDtos.RejectRequest;
import rw.ac.auca.library.entity.RequestStatus;
import rw.ac.auca.library.service.BorrowingRequestService;
import rw.ac.auca.library.service.CurrentUserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/borrowing-requests")
public class BorrowingRequestController {

    private final BorrowingRequestService service;
    private final CurrentUserService currentUser;

    public BorrowingRequestController(BorrowingRequestService service, CurrentUserService currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @PostMapping
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<BorrowingRequestResponse> create(@Valid @RequestBody BorrowRequestCreate body) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(currentUser.get(), body.bookId()));
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('STUDENT')")
    public List<BorrowingRequestResponse> mine() {
        return service.listMine(currentUser.get());
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('LIBRARIAN','ADMIN')")
    public List<BorrowingRequestResponse> all(@RequestParam(required = false) RequestStatus status) {
        return service.listAll(status);
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('LIBRARIAN','ADMIN')")
    public BorrowingResponse approve(@PathVariable Long id) {
        return service.approve(id, currentUser.get());
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAnyRole('LIBRARIAN','ADMIN')")
    public BorrowingRequestResponse reject(@PathVariable Long id, @Valid @RequestBody(required = false) RejectRequest body) {
        return service.reject(id, body == null ? null : body.reason(), currentUser.get());
    }
}
