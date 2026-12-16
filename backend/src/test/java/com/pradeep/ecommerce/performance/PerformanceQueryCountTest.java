package com.pradeep.ecommerce.performance;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.security.Principal;
import java.util.UUID;

import javax.persistence.EntityManager;
import javax.persistence.EntityManagerFactory;

import com.pradeep.ecommerce.admin.AdminSalesResponse;
import com.pradeep.ecommerce.admin.AdminService;
import com.pradeep.ecommerce.order.Order;
import com.pradeep.ecommerce.order.OrderItem;
import com.pradeep.ecommerce.order.OrderRepository;
import com.pradeep.ecommerce.order.OrderStatus;
import com.pradeep.ecommerce.payment.Payment;
import com.pradeep.ecommerce.payment.PaymentOperation;
import com.pradeep.ecommerce.payment.PaymentRepository;
import com.pradeep.ecommerce.payment.PaymentStatus;
import com.pradeep.ecommerce.product.Product;
import com.pradeep.ecommerce.product.ProductRepository;
import com.pradeep.ecommerce.seller.SellerSalesResponse;
import com.pradeep.ecommerce.seller.SellerEarningsResponse;
import com.pradeep.ecommerce.seller.SellerService;
import com.pradeep.ecommerce.user.User;
import com.pradeep.ecommerce.user.UserRepository;
import com.pradeep.ecommerce.user.UserRole;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class PerformanceQueryCountTest {

    private static final int ORDER_COUNT = 5;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private SellerService sellerService;

    @Autowired
    private AdminService adminService;

    private Statistics statistics;
    private String sellerEmail;
    private Long sellerId;
    private BigDecimal baselineAdminGross;
    private BigDecimal baselineAdminRefunds;
    private BigDecimal baselineAdminNet;

    @BeforeEach
    void setUp() {
        SessionFactory sessionFactory = entityManagerFactory.unwrap(SessionFactory.class);
        statistics = sessionFactory.getStatistics();
        statistics.setStatisticsEnabled(true);

        AdminSalesResponse baseline = adminService.getPlatformSales();
        baselineAdminGross = baseline.getGrossSales();
        baselineAdminRefunds = baseline.getRefunds();
        baselineAdminNet = baseline.getNetRevenue();

        String suffix = UUID.randomUUID().toString();
        sellerEmail = "seller-" + suffix + "@example.com";
        User seller = userRepository.save(new User(
                "Perf", "Seller", sellerEmail, "not-used", UserRole.SELLER));
        sellerId = seller.getId();
        User customer = userRepository.save(new User(
                "Perf", "Customer", "customer-" + suffix + "@example.com",
                "not-used", UserRole.CUSTOMER));
        Product product = new Product(
                "Performance product " + suffix, null, new BigDecimal("10.00"), 100);
        product.setSellerId(seller.getId());
        product = productRepository.save(product);

        for (int index = 1; index <= ORDER_COUNT; index++) {
            Order order = new Order(customer);
            order.addItem(new OrderItem(product, index));
            order.setStatus(OrderStatus.CONFIRMED);
            Order savedOrder = orderRepository.save(order);
            paymentRepository.save(new Payment(order, "performance-" + suffix + "-" + index,
                    PaymentOperation.INITIATE, PaymentStatus.SUCCESS));
            if (index == 1) {
                paymentRepository.save(new Payment(savedOrder, "performance-" + suffix + "-refund",
                        PaymentOperation.REFUND, PaymentStatus.REFUNDED, new BigDecimal("5.00")));
            }
        }

        Order cancelledOrder = new Order(customer);
        cancelledOrder.addItem(new OrderItem(product, 10));
        cancelledOrder.setStatus(OrderStatus.CANCELLED);
        cancelledOrder = orderRepository.save(cancelledOrder);
        paymentRepository.save(new Payment(cancelledOrder,
                "performance-" + suffix + "-cancelled",
                PaymentOperation.INITIATE, PaymentStatus.SUCCESS));

        Order unpaidOrder = new Order(customer);
        unpaidOrder.addItem(new OrderItem(product, 10));
        unpaidOrder.setStatus(OrderStatus.CONFIRMED);
        orderRepository.save(unpaidOrder);

        entityManager.flush();
        entityManager.clear();
        statistics.clear();
    }

    @AfterEach
    void disableStatistics() {
        if (statistics != null) {
            statistics.setStatisticsEnabled(false);
        }
    }

    @Test
    void sellerSalesUsesConstantQueriesAndPreservesTotals() {
        Principal principal = () -> sellerEmail;

        SellerSalesResponse response = sellerService.getSales(principal);

        assertEquals(ORDER_COUNT, response.getTotalOrders());
        assertEquals(15, response.getSoldQuantity());
        assertEquals(new BigDecimal("150.00"), response.getGrossSales());
        assertEquals(2, statistics.getPrepareStatementCount());
    }

    @Test
    void sellerEarningsDeductRefundsWithConstantQueries() {
        SellerEarningsResponse response = sellerService.getEarnings(() -> sellerEmail);

        assertEquals(new BigDecimal("150.00"), response.getGrossSales());
        assertEquals(new BigDecimal("5.00"), response.getRefunds());
        assertEquals(new BigDecimal("145.00"), response.getNetRevenue());
        assertEquals(3, statistics.getPrepareStatementCount());
    }

    @Test
    void adminPlatformSalesUsesAggregateQueriesAndAllocatesRefunds() {
        AdminSalesResponse response = adminService.getPlatformSales();

        assertEquals(baselineAdminGross.add(new BigDecimal("150.00")), response.getGrossSales());
        assertEquals(baselineAdminRefunds.add(new BigDecimal("5.00")), response.getRefunds());
        assertEquals(baselineAdminNet.add(new BigDecimal("145.00")), response.getNetRevenue());
        assertEquals(new BigDecimal("145.00"), response.getSellerNetRevenue().get(sellerId));
        assertEquals(2, statistics.getPrepareStatementCount());
    }
}
