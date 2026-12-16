package com.pradeep.ecommerce.admin;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

public class AdminSalesResponse {
    private final BigDecimal grossSales;
    private final BigDecimal refunds;
    private final BigDecimal netRevenue;
    private final Map<String, BigDecimal> dailySales;
    private final Map<String, BigDecimal> monthlySales;
    private final Map<Long, BigDecimal> sellerNetRevenue;

    public AdminSalesResponse(BigDecimal grossSales, BigDecimal refunds, BigDecimal netRevenue,
                              Map<String, BigDecimal> dailySales,
                              Map<String, BigDecimal> monthlySales,
                              Map<Long, BigDecimal> sellerNetRevenue) {
        this.grossSales = grossSales;
        this.refunds = refunds;
        this.netRevenue = netRevenue;
        this.dailySales = new LinkedHashMap<>(dailySales);
        this.monthlySales = new LinkedHashMap<>(monthlySales);
        this.sellerNetRevenue = new LinkedHashMap<>(sellerNetRevenue);
    }

    public BigDecimal getGrossSales() { return grossSales; }
    public BigDecimal getRefunds() { return refunds; }
    public BigDecimal getNetRevenue() { return netRevenue; }
    public Map<String, BigDecimal> getDailySales() { return dailySales; }
    public Map<String, BigDecimal> getMonthlySales() { return monthlySales; }
    public Map<Long, BigDecimal> getSellerNetRevenue() { return sellerNetRevenue; }
}
