package com.bikeandbids.payment.repository;

import com.bikeandbids.payment.model.BookingFeePayment;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BookingFeePaymentRepository extends JpaRepository<BookingFeePayment, Long> {

    Optional<BookingFeePayment> findByBookingId(Long bookingId);
}
