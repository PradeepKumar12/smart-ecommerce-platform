package com.pradeep.ecommerce.admin;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.Principal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import com.pradeep.ecommerce.exception.AdminCannotDisableSelfException;
import com.pradeep.ecommerce.exception.ProductNotFoundException;
import com.pradeep.ecommerce.exception.UserNotFoundException;
import com.pradeep.ecommerce.order.Order;
import com.pradeep.ecommerce.order.OrderItem;
import com.pradeep.ecommerce.order.OrderRepository;
import com.pradeep.ecommerce.order.OrderResponse;
import com.pradeep.ecommerce.order.OrderStatus;
import com.pradeep.ecommerce.payment.Payment;
import com.pradeep.ecommerce.payment.PaymentOperation;
import com.pradeep.ecommerce.payment.PaymentRepository;
import com.pradeep.ecommerce.payment.PaymentResponse;
import com.pradeep.ecommerce.payment.PaymentStatus;
import com.pradeep.ecommerce.product.Product;
import com.pradeep.ecommerce.product.ProductRepository;
import com.pradeep.ecommerce.seller.SellerProfile;
import com.pradeep.ecommerce.seller.SellerProfileRepository;
import com.pradeep.ecommerce.seller.SellerStatus;
import com.pradeep.ecommerce.user.User;
import com.pradeep.ecommerce.user.UserRepository;
import com.pradeep.ecommerce.user.UserRole;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AdminService {

    private final UserRepository userRepository;
    private final SellerProfileRepository sellerProfileRepository;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final AdminAuditService auditService;

    public AdminService(UserRepository userRepository,
                        SellerProfileRepository sellerProfileRepository,
                        ProductRepository productRepository,
                        OrderRepository orderRepository,
                        PaymentRepository paymentRepository,
                        AdminAuditService auditService) {
        this.userRepository = userRepository;
        this.sellerProfileRepository = sellerProfileRepository;
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
        this.paymentRepository = paymentRepository;
        this.auditService = auditService;
    }

    public AdminPageResponse<AdminUserResponse> listCustomers(int page, int size) {
        validatePagination(page, size);
        Page<User> users = userRepository.findByRole(UserRole.CUSTOMER,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id")));
        List<AdminUserResponse> content = users.getContent().stream()
                .map(AdminUserResponse::new)
                .collect(Collectors.toList());
        return new AdminPageResponse<>(users, content);
    }

    public AdminUserResponse getCustomer(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("User " + userId));
        if (user.getRole() != UserRole.CUSTOMER) {
            throw new UserNotFoundException("User " + userId);
        }
        return new AdminUserResponse(user);
    }

    @Transactional
    public AdminUserResponse setCustomerEnabled(Principal principal, Long userId,
                                               AdminStatusRequest request) {
        User actor = getActor(principal);
        if (actor.getId().equals(userId) && !request.getEnabled()) {
            throw new AdminCannotDisableSelfException();
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("User " + userId));
        if (user.getRole() != UserRole.CUSTOMER) {
            throw new UserNotFoundException("User " + userId);
        }
        user.setEnabled(request.getEnabled());
        User saved = userRepository.save(user);
        auditService.record(actor.getEmail(), "SET_USER_ENABLED", "USER", userId);
        return new AdminUserResponse(saved);
    }

    public AdminPageResponse<AdminSellerResponse> listSellers(int page, int size) {
        validatePagination(page, size);
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id"));
        Page<SellerProfile> profiles = sellerProfileRepository.findAll(pageable);
        List<AdminSellerResponse> content = profiles.getContent().stream()
                .map(AdminSellerResponse::new)
                .collect(Collectors.toList());
        return new AdminPageResponse<>(profiles, content);
    }

    public AdminSellerResponse getSeller(Long userId) {
        SellerProfile profile = sellerProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new UserNotFoundException("Seller " + userId));
        return new AdminSellerResponse(profile);
    }

    @Transactional
    public AdminSellerResponse setSellerStatus(Principal principal, Long userId,
                                               AdminStatusRequest request) {
        User actor = getActor(principal);
        SellerProfile profile = sellerProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new UserNotFoundException("Seller " + userId));
        profile.setStatus(request.getEnabled()
                ? SellerStatus.ACTIVE
                : SellerStatus.SUSPENDED);
        profile.getUser().setEnabled(request.getEnabled());
        SellerProfile saved = sellerProfileRepository.save(profile);
        auditService.record(actor.getEmail(),
                request.getEnabled() ? "ACTIVATE_SELLER" : "SUSPEND_SELLER",
                "SELLER", userId);
        return new AdminSellerResponse(saved);
    }

    public AdminPageResponse<AdminProductResponse> listProducts(int page, int size) {
        validatePagination(page, size);
        Page<Product> products = productRepository.findAll(
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id")));
        List<AdminProductResponse> content = products.getContent().stream()
                .map(AdminProductResponse::new)
                .collect(Collectors.toList());
        return new AdminPageResponse<>(products, content);
    }

    public AdminProductResponse getProduct(Long productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ProductNotFoundException(productId));
        return new AdminProductResponse(product);
    }

    @Transactional
    public AdminProductResponse setProductActive(Principal principal, Long productId,
                                                 AdminStatusRequest request) {
        User actor = getActor(principal);
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ProductNotFoundException(productId));
        product.setActive(request.getEnabled());
        Product saved = productRepository.save(product);
        auditService.record(actor.getEmail(),
                request.getEnabled() ? "ENABLE_PRODUCT" : "DISABLE_PRODUCT",
                "PRODUCT", productId);
        return new AdminProductResponse(saved);
    }

    @Transactional
    public void deleteProduct(Principal principal, Long productId) {
        User actor = getActor(principal);
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ProductNotFoundException(productId));
        productRepository.delete(product);
        auditService.record(actor.getEmail(), "DELETE_PRODUCT", "PRODUCT", productId);
    }

    public AdminPageResponse<OrderResponse> listOrders(int page, int size,
                                                       OrderStatus status,
                                                       LocalDate from,
                                                       LocalDate to) {
        validatePagination(page, size);
        LocalDateTime fromTime = from == null ? null : from.atStartOfDay();
        LocalDateTime toTime = to == null ? null : to.atTime(LocalTime.MAX);
        Page<Order> orders = orderRepository.findAdminOrders(
                status, fromTime, toTime,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id")));
        List<OrderResponse> content = orders.getContent().stream()
                .map(OrderResponse::new)
                .collect(Collectors.toList());
        return new AdminPageResponse<>(orders, content);
    }

    public OrderResponse getOrder(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new com.pradeep.ecommerce.exception.OrderNotFoundException(orderId));
        return new OrderResponse(order);
    }

    public AdminPageResponse<AdminProductResponse> listLowStock(int page, int size,
                                                                int threshold) {
        validatePagination(page, size);
        if (threshold < 0) {
            throw new com.pradeep.ecommerce.product.InvalidProductSearchException(
                    "Low-stock threshold must be zero or greater");
        }
        Page<Product> products = productRepository.findByStockQuantityLessThanEqual(
                threshold,
                PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "stockQuantity")
                        .and(Sort.by(Sort.Direction.ASC, "id"))));
        List<AdminProductResponse> content = products.getContent().stream()
                .map(AdminProductResponse::new)
                .collect(Collectors.toList());
        return new AdminPageResponse<>(products, content);
    }

    public AdminPageResponse<PaymentResponse> listPayments(int page, int size,
                                                           PaymentStatus status,
                                                           PaymentOperation operation,
                                                           LocalDate from,
                                                           LocalDate to,
                                                           com.pradeep.ecommerce.payment.PaymentMapper paymentMapper) {
        validatePagination(page, size);
        LocalDateTime fromTime = from == null ? null : from.atStartOfDay();
        LocalDateTime toTime = to == null ? null : to.atTime(LocalTime.MAX);
        Page<com.pradeep.ecommerce.payment.Payment> payments =
                paymentRepository.findAdminPayments(
                        status, operation, fromTime, toTime,
                        PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id")));
        List<PaymentResponse> content = payments.getContent().stream()
                .map(paymentMapper::toResponse)
                .collect(Collectors.toList());
        return new AdminPageResponse<>(payments, content);
    }

    public AdminSalesResponse getPlatformSales() {
        BigDecimal gross = BigDecimal.ZERO;
        BigDecimal refunds = BigDecimal.ZERO;
        Map<String, BigDecimal> daily = new LinkedHashMap<>();
        Map<String, BigDecimal> monthly = new LinkedHashMap<>();
        Map<Long, BigDecimal> sellerNet = new LinkedHashMap<>();

        for (Order order : orderRepository.findAll()) {
            if (order.getStatus() == OrderStatus.CANCELLED
                    || !paymentRepository.existsByOrder_IdAndStatus(
                    order.getId(), PaymentStatus.SUCCESS)) {
                continue;
            }
            BigDecimal orderGross = BigDecimal.ZERO;
            for (OrderItem item : order.getItems()) {
                orderGross = orderGross.add(item.getSubtotal());
                if (item.getSellerId() != null) {
                    sellerNet.merge(item.getSellerId(), item.getSubtotal(), BigDecimal::add);
                }
            }
            gross = gross.add(orderGross);
            String day = order.getCreatedAt().toLocalDate().toString();
            daily.merge(day, orderGross, BigDecimal::add);
            String month = YearMonth.from(order.getCreatedAt()).toString();
            monthly.merge(month, orderGross, BigDecimal::add);
        }

        Set<String> refundKeys = new HashSet<>();
        for (Payment payment : paymentRepository.findAll()) {
            if (payment.getOperation() != PaymentOperation.REFUND
                    || payment.getStatus() != PaymentStatus.REFUNDED
                    || !refundKeys.add(payment.getIdempotencyKey())) {
                continue;
            }
            refunds = refunds.add(payment.getAmount());
            Order order = orderRepository.findById(
                    payment.getOrderId()).orElse(null);
            if (order == null || order.getTotalAmount().signum() == 0) {
                continue;
            }
            Map<Long, BigDecimal> sellerSubtotals = new HashMap<>();
            for (OrderItem item : order.getItems()) {
                if (item.getSellerId() != null) {
                    sellerSubtotals.merge(item.getSellerId(), item.getSubtotal(), BigDecimal::add);
                }
            }
            for (Map.Entry<Long, BigDecimal> entry : sellerSubtotals.entrySet()) {
                BigDecimal allocated = payment.getAmount()
                        .multiply(entry.getValue())
                        .divide(order.getTotalAmount(), 2, RoundingMode.HALF_UP);
                sellerNet.merge(entry.getKey(), allocated.negate(), BigDecimal::add);
            }
        }
        return new AdminSalesResponse(
                gross, refunds, gross.subtract(refunds), daily, monthly, sellerNet);
    }

    private User getActor(Principal principal) {
        return userRepository.findByEmailIgnoreCase(principal.getName())
                .orElseThrow(() -> new UserNotFoundException(principal.getName()));
    }

    private void validatePagination(int page, int size) {
        if (page < 0) {
            throw new com.pradeep.ecommerce.product.InvalidProductSearchException(
                    "Page must be zero or greater");
        }
        if (size < 1 || size > 100) {
            throw new com.pradeep.ecommerce.product.InvalidProductSearchException(
                    "Page size must be between 1 and 100");
        }
    }
}
