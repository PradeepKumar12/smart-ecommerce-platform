package com.pradeep.ecommerce.seller;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

public class SellerSalesResponse {
    private final long totalOrders;
    private final int soldQuantity;
    private final BigDecimal grossSales;
    private final Map<String, BigDecimal> dailySales;
    private final Map<String, BigDecimal> monthlySales;

    public SellerSalesResponse(long totalOrders, int soldQuantity, BigDecimal grossSales,
                               Map<String, BigDecimal> dailySales,
                               Map<String, BigDecimal> monthlySales) {
        this.totalOrders = totalOrders;
        this.soldQuantity = soldQuantity;
        this.grossSales = grossSales;
        this.dailySales = new LinkedHashMap<>(dailySales);
        this.monthlySales = new LinkedHashMap<>(monthlySales);
    }

    public long getTotalOrders() { return totalOrders; }
    public int getSoldQuantity() { return soldQuantity; }
    public BigDecimal getGrossSales() { return grossSales; }
    public Map<String, BigDecimal> getDailySales() { return dailySales; }
    public Map<String, BigDecimal> getMonthlySales() { return monthlySales; }
}
