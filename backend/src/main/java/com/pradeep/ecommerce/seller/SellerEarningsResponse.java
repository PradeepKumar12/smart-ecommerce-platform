package com.pradeep.ecommerce.seller;

import java.math.BigDecimal;

public class SellerEarningsResponse {
    private final BigDecimal grossSales;
    private final BigDecimal refunds;
    private final BigDecimal netRevenue;

    public SellerEarningsResponse(BigDecimal grossSales, BigDecimal refunds, BigDecimal netRevenue) {
        this.grossSales = grossSales;
        this.refunds = refunds;
        this.netRevenue = netRevenue;
    }

    public BigDecimal getGrossSales() { return grossSales; }
    public BigDecimal getRefunds() { return refunds; }
    public BigDecimal getNetRevenue() { return netRevenue; }
}
