package rw.ac.auca.library.controller;

import rw.ac.auca.library.dto.BorrowingDtos.BorrowingResponse;
import rw.ac.auca.library.dto.BorrowingDtos.ReturnRequest;
import rw.ac.auca.library.entity.BorrowingStatus;
import rw.ac.auca.library.service.BorrowingService;
import rw.ac.auca.library.service.CurrentUserService;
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
@RequestMapping("/api/borrowings")
public class BorrowingController {

    private final BorrowingService service;
    private final CurrentUserService currentUser;

    public BorrowingController(BorrowingService service, CurrentUserService currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('STUDENT')")
    public List<BorrowingResponse> mine() {
        return service.listMine(currentUser.get());
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('LIBRARIAN','ADMIN')")
    public List<BorrowingResponse> all(@RequestParam(required = false) BorrowingStatus status) {
        return service.listAll(status);
    }

    @GetMapping("/overdue")
    @PreAuthorize("hasAnyRole('LIBRARIAN','ADMIN')")
    public List<BorrowingResponse> overdue() {
        return service.listOverdue();
    }

    @GetMapping("/{id}")
    public BorrowingResponse get(@PathVariable Long id) {
        return service.getForUser(id, currentUser.get());
    }

    @PostMapping("/{id}/return")
    @PreAuthorize("hasAnyRole('LIBRARIAN','ADMIN')")
    public BorrowingResponse recordReturn(@PathVariable Long id, @RequestBody(required = false) ReturnRequest body) {
        return service.recordReturn(id, body == null ? null : body.returnDate(), currentUser.get());
    }
}
