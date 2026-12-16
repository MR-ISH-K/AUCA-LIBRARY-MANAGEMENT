package rw.ac.auca.library.entity;

import jakarta.persistence.*;
import java.time.*;

/** Proof that a loan was returned (one per loan). */
@Entity
@Table(name = "return_records")
public class ReturnRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne
    @JoinColumn(name = "borrowing_id", unique = true, nullable = false)
    private Borrowing borrowing;

    @Column(nullable = false)
    private LocalDate returnDate;

    @ManyToOne
    @JoinColumn(name = "received_by")
    private User receivedBy;

    @Column(nullable = false)
    private int daysOverdue;

    public ReturnRecord() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Borrowing getBorrowing() { return borrowing; }
    public void setBorrowing(Borrowing borrowing) { this.borrowing = borrowing; }

    public LocalDate getReturnDate() { return returnDate; }
    public void setReturnDate(LocalDate returnDate) { this.returnDate = returnDate; }

    public User getReceivedBy() { return receivedBy; }
    public void setReceivedBy(User receivedBy) { this.receivedBy = receivedBy; }

    public int getDaysOverdue() { return daysOverdue; }
    public void setDaysOverdue(int daysOverdue) { this.daysOverdue = daysOverdue; }

}
