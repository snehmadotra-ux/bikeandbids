package com.bikeandbids.payment.gateway;

import java.math.BigDecimal;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.payment.provider", havingValue = "live")
public class LivePaymentGateway implements PaymentGateway {

    @Override
    public PaymentReceipt chargeBookingFee(Long bookingId, BigDecimal amount, String buyerEmail) {
        throw new IllegalStateException("Live payment gateway adapter is not configured with production credentials");
    }

    @Override
    public void refundBookingFee(String gatewayRef, BigDecimal amount) {
        throw new IllegalStateException("Live payment gateway adapter is not configured with production credentials");
    }
}
