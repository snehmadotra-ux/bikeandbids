package com.bikeandbids.payment.service;

import com.bikeandbids.common.exception.BusinessRuleException;
import com.bikeandbids.common.util.TimeProvider;
import com.bikeandbids.payment.gateway.PaymentGateway;
import com.bikeandbids.payment.model.BookingFeePayment;
import com.bikeandbids.payment.model.PaymentStatus;
import com.bikeandbids.payment.repository.BookingFeePaymentRepository;
import java.math.BigDecimal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookingPaymentService {

    private final BookingFeePaymentRepository paymentRepository;
    private final PaymentGateway paymentGateway;
    private final TimeProvider timeProvider;

    public BookingPaymentService(
            BookingFeePaymentRepository paymentRepository,
            PaymentGateway paymentGateway,
            TimeProvider timeProvider
    ) {
        this.paymentRepository = paymentRepository;
        this.paymentGateway = paymentGateway;
        this.timeProvider = timeProvider;
    }

    @Transactional
    public BookingFeePayment collectBookingFee(Long bookingId, BigDecimal amount, String buyerEmail) {
        if (paymentRepository.findByBookingId(bookingId).isPresent()) {
            throw new BusinessRuleException("Inspection booking fee has already been processed for booking " + bookingId);
        }
        PaymentGateway.PaymentReceipt receipt = paymentGateway.chargeBookingFee(bookingId, amount, buyerEmail);
        if (!receipt.success()) {
            throw new BusinessRuleException("Booking fee payment failed");
        }
        BookingFeePayment payment = new BookingFeePayment(
                bookingId,
                amount,
                receipt.gatewayRef(),
                PaymentStatus.PAID,
                timeProvider.now()
        );
        return paymentRepository.save(payment);
    }

    @Transactional
    public void refundIfPaid(Long bookingId) {
        paymentRepository.findByBookingId(bookingId).ifPresent(payment -> {
            if (payment.getStatus() == PaymentStatus.PAID) {
                paymentGateway.refundBookingFee(payment.getGatewayRef(), payment.getAmount());
                payment.markRefunded();
                paymentRepository.save(payment);
            }
        });
    }
}
