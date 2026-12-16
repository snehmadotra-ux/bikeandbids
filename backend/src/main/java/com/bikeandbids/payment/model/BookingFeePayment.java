package com.bikeandbids.payment.model;

import com.bikeandbids.common.model.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "booking_fee_payments")
public class BookingFeePayment extends BaseEntity {

    @Column(name = "booking_id", nullable = false, unique = true)
    private Long bookingId;

    @Column(name = "amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(name = "gateway_ref", nullable = false, length = 128)
    private String gatewayRef;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 24)
    private PaymentStatus status;

    @Column(name = "paid_at")
    private Instant paidAt;

    protected BookingFeePayment() {
    }

    public BookingFeePayment(Long bookingId, BigDecimal amount, String gatewayRef, PaymentStatus status, Instant paidAt) {
        this.bookingId = bookingId;
        this.amount = amount;
        this.gatewayRef = gatewayRef;
        this.status = status;
        this.paidAt = paidAt;
    }

    public Long getBookingId() {
        return bookingId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getGatewayRef() {
        return gatewayRef;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public Instant getPaidAt() {
        return paidAt;
    }

    public void markRefunded() {
        this.status = PaymentStatus.REFUNDED;
    }
}
