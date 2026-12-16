package rw.ac.auca.library.entity;

import jakarta.persistence.*;
import java.time.*;

/** Payment of a fine. The unique fine_id column blocks duplicate payments. */
@Entity
@Table(name = "fine_payments")
public class FinePayment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne
    @JoinColumn(name = "fine_id", unique = true, nullable = false)
    private Fine fine;

    @Column(nullable = false)
    private long amount;

    @Column(nullable = false)
    private LocalDateTime paidAt = LocalDateTime.now();

    @ManyToOne
    @JoinColumn(name = "recorded_by")
    private User recordedBy;

    public FinePayment() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Fine getFine() { return fine; }
    public void setFine(Fine fine) { this.fine = fine; }

    public long getAmount() { return amount; }
    public void setAmount(long amount) { this.amount = amount; }

    public LocalDateTime getPaidAt() { return paidAt; }
    public void setPaidAt(LocalDateTime paidAt) { this.paidAt = paidAt; }

    public User getRecordedBy() { return recordedBy; }
    public void setRecordedBy(User recordedBy) { this.recordedBy = recordedBy; }

}
