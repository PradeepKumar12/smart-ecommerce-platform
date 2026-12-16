package com.pradeep.ecommerce.payment;

import java.math.BigDecimal;

public interface PaymentRefundAllocationProjection {

    Long getPaymentId();

    String getIdempotencyKey();

    BigDecimal getAmount();

    BigDecimal getOrderTotal();

    Long getSellerId();

    BigDecimal getSellerSubtotal();
}
