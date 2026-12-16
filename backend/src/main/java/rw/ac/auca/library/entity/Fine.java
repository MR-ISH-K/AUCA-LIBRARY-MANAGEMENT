package rw.ac.auca.library.entity;

import jakarta.persistence.*;
import java.time.*;

/** Fine for a late return, in RWF (one per loan). */
@Entity
@Table(name = "fines")
public class Fine {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne
    @JoinColumn(name = "borrowing_id", unique = true, nullable = false)
    private Borrowing borrowing;

    @Column(nullable = false)
    private long amount;

    @Column(nullable = false)
    private int daysOverdue;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FineStatus status;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Fine() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Borrowing getBorrowing() { return borrowing; }
    public void setBorrowing(Borrowing borrowing) { this.borrowing = borrowing; }

    public long getAmount() { return amount; }
    public void setAmount(long amount) { this.amount = amount; }

    public int getDaysOverdue() { return daysOverdue; }
    public void setDaysOverdue(int daysOverdue) { this.daysOverdue = daysOverdue; }

    public FineStatus getStatus() { return status; }
    public void setStatus(FineStatus status) { this.status = status; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

}
