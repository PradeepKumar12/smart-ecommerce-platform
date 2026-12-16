package com.pradeep.ecommerce.order;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public interface OrderSalesProjection {

    Long getOrderId();

    LocalDateTime getCreatedAt();

    Long getSellerId();

    BigDecimal getGrossSales();

    Long getSoldQuantity();
}
