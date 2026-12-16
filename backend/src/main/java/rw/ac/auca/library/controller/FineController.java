package rw.ac.auca.library.controller;

import rw.ac.auca.library.dto.FineDtos.FineResponse;
import rw.ac.auca.library.entity.FineStatus;
import rw.ac.auca.library.service.CurrentUserService;
import rw.ac.auca.library.service.FineService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/fines")
public class FineController {

    private final FineService service;
    private final CurrentUserService currentUser;

    public FineController(FineService service, CurrentUserService currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('STUDENT')")
    public List<FineResponse> mine() {
        return service.listMine(currentUser.get());
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('LIBRARIAN','ADMIN')")
    public List<FineResponse> all(@RequestParam(required = false) FineStatus status) {
        return service.listAll(status);
    }

    @PostMapping("/{id}/pay")
    @PreAuthorize("hasAnyRole('LIBRARIAN','ADMIN')")
    public FineResponse pay(@PathVariable Long id) {
        return service.recordPayment(id, currentUser.get());
    }
}
