package rw.ac.auca.library.controller;

import rw.ac.auca.library.dto.ReportDtos.BorrowingReport;
import rw.ac.auca.library.dto.ReportDtos.InventoryReport;
import rw.ac.auca.library.dto.ReportDtos.LibraryStats;
import rw.ac.auca.library.dto.ReportDtos.OverdueReport;
import rw.ac.auca.library.service.ReportService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/reports")
@PreAuthorize("hasAnyRole('LIBRARIAN','ADMIN')")
public class ReportController {

    private final ReportService service;

    public ReportController(ReportService service) {
        this.service = service;
    }

    @GetMapping("/stats")
    public LibraryStats stats() {
        return service.stats();
    }

    @GetMapping("/borrowing")
    public BorrowingReport borrowing(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.borrowingReport(from, to);
    }

    @GetMapping("/overdue")
    public OverdueReport overdue() {
        return service.overdueReport();
    }

    @GetMapping("/inventory")
    public InventoryReport inventory() {
        return service.inventoryReport();
    }
}
