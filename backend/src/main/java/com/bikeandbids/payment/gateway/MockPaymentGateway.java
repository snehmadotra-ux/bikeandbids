package com.bikeandbids.payment.gateway;

import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.payment.provider", havingValue = "mock", matchIfMissing = true)
public class MockPaymentGateway implements PaymentGateway {

    @Override
    public PaymentReceipt chargeBookingFee(Long bookingId, BigDecimal amount, String buyerEmail) {
        String ref = "mock_pay_" + bookingId + "_" + UUID.randomUUID().toString().substring(0, 8);
        return new PaymentReceipt(ref, true);
    }

    @Override
    public void refundBookingFee(String gatewayRef, BigDecimal amount) {
        // Mock refund succeeds immediately in dev/sandbox mode.
    }
}
