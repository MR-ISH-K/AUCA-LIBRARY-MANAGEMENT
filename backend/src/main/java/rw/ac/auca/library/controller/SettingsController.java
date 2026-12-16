package rw.ac.auca.library.controller;

import rw.ac.auca.library.dto.SettingsDtos.SettingsRequest;
import rw.ac.auca.library.dto.SettingsDtos.SettingsResponse;
import rw.ac.auca.library.service.SettingsService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/settings")
public class SettingsController {

    private final SettingsService service;

    public SettingsController(SettingsService service) {
        this.service = service;
    }

    /** Any logged-in user can read the loan period and fine rate. */
    @GetMapping
    public SettingsResponse get() {
        return service.get();
    }

    /** Only administrators can change them. */
    @PutMapping
    @PreAuthorize("hasRole('ADMIN')")
    public SettingsResponse update(@Valid @RequestBody SettingsRequest request) {
        return service.update(request.loanDays(), request.finePerDay());
    }
}
