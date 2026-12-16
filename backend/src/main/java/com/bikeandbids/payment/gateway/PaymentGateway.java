package com.bikeandbids.payment.gateway;

import java.math.BigDecimal;

public interface PaymentGateway {

    PaymentReceipt chargeBookingFee(Long bookingId, BigDecimal amount, String buyerEmail);

    void refundBookingFee(String gatewayRef, BigDecimal amount);

    record PaymentReceipt(String gatewayRef, boolean success) {
    }
}
