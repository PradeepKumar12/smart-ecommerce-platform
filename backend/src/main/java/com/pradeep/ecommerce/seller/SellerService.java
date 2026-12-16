package com.pradeep.ecommerce.seller;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.Principal;
import java.time.YearMonth;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import com.pradeep.ecommerce.exception.DuplicateEmailException;
import com.pradeep.ecommerce.exception.ProductNotFoundException;
import com.pradeep.ecommerce.exception.SellerProfileNotFoundException;
import com.pradeep.ecommerce.exception.SellerSuspendedException;
import com.pradeep.ecommerce.exception.UserNotFoundException;
import com.pradeep.ecommerce.inventory.InventoryService;
import com.pradeep.ecommerce.order.Order;
import com.pradeep.ecommerce.order.OrderItem;
import com.pradeep.ecommerce.order.OrderRepository;
import com.pradeep.ecommerce.order.OrderStatus;
import com.pradeep.ecommerce.payment.Payment;
import com.pradeep.ecommerce.payment.PaymentRepository;
import com.pradeep.ecommerce.payment.PaymentStatus;
import com.pradeep.ecommerce.product.CreateProductRequest;
import com.pradeep.ecommerce.product.Product;
import com.pradeep.ecommerce.product.ProductMapper;
import com.pradeep.ecommerce.product.ProductRepository;
import com.pradeep.ecommerce.product.UpdateProductRequest;
import com.pradeep.ecommerce.user.RegisterUserRequest;
import com.pradeep.ecommerce.user.User;
import com.pradeep.ecommerce.user.UserRepository;
import com.pradeep.ecommerce.user.UserRole;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class SellerService {

    private final UserRepository userRepository;
    private final SellerProfileRepository sellerProfileRepository;
    private final PasswordEncoder passwordEncoder;
    private final ProductRepository productRepository;
    private final ProductMapper productMapper;
    private final InventoryService inventoryService;
    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;

    public SellerService(UserRepository userRepository,
                         SellerProfileRepository sellerProfileRepository,
                         PasswordEncoder passwordEncoder,
                         ProductRepository productRepository,
                         ProductMapper productMapper,
                         InventoryService inventoryService,
                         OrderRepository orderRepository,
                         PaymentRepository paymentRepository) {
        this.userRepository = userRepository;
        this.sellerProfileRepository = sellerProfileRepository;
        this.passwordEncoder = passwordEncoder;
        this.productRepository = productRepository;
        this.productMapper = productMapper;
        this.inventoryService = inventoryService;
        this.orderRepository = orderRepository;
        this.paymentRepository = paymentRepository;
    }

    @Transactional
    public SellerProfileResponse register(SellerRegisterRequest request) {
        String email = request.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateEmailException(email);
        }
        User user = new User(
                request.getFirstName().trim(),
                request.getLastName().trim(),
                email,
                passwordEncoder.encode(request.getPassword()),
                UserRole.SELLER);
        User saved = userRepository.save(user);
        SellerProfile profile = new SellerProfile(saved, request.getStoreName().trim());
        return new SellerProfileResponse(sellerProfileRepository.save(profile));
    }

    public SellerProfileResponse getProfile(Principal principal) {
        return new SellerProfileResponse(getSellerProfile(principal));
    }

    @Transactional
    public SellerProfileResponse updateProfile(Principal principal, SellerProfileRequest request) {
        SellerProfile profile = getSellerProfile(principal);
        profile.setStoreName(request.getStoreName().trim());
        return new SellerProfileResponse(sellerProfileRepository.save(profile));
    }

    public List<SellerProductResponse> findProducts(Principal principal) {
        User seller = getSeller(principal);
        return productRepository.findBySellerIdOrderByIdAsc(seller.getId()).stream()
                .map(SellerProductResponse::new)
                .collect(Collectors.toList());
    }

    public SellerProductResponse findProduct(Principal principal, Long productId) {
        User seller = getSeller(principal);
        Product product = productRepository.findByIdAndSellerId(productId, seller.getId())
                .orElseThrow(() -> new ProductNotFoundException(productId));
        return new SellerProductResponse(product);
    }

    @Transactional
    public SellerProductResponse createProduct(Principal principal, CreateProductRequest request) {
        User seller = getSeller(principal);
        requireActive(seller);
        String name = request.getName().trim();
        if (productRepository.existsByName(name)) {
            throw new com.pradeep.ecommerce.exception.DuplicateProductException(name);
        }
        Product product = productMapper.toEntity(request);
        product.setSellerId(seller.getId());
        Product saved = productRepository.save(product);
        inventoryService.recordOpeningStock(saved);
        return new SellerProductResponse(saved);
    }

    @Transactional
    public SellerProductResponse updateProduct(Principal principal, Long productId,
                                               UpdateProductRequest request) {
        User seller = getSeller(principal);
        requireActive(seller);
        Product product = productRepository.findByIdAndSellerId(productId, seller.getId())
                .orElseThrow(() -> new ProductNotFoundException(productId));
        String name = request.getName().trim();
        if (productRepository.existsByNameAndIdNot(name, productId)) {
            throw new com.pradeep.ecommerce.exception.DuplicateProductException(name);
        }
        int previousStock = product.getStockQuantity();
        productMapper.updateEntity(product, request);
        inventoryService.recordStockAdjustment(product, previousStock);
        return new SellerProductResponse(productRepository.save(product));
    }

    @Transactional
    public void deleteProduct(Principal principal, Long productId) {
        User seller = getSeller(principal);
        requireActive(seller);
        Product product = productRepository.findByIdAndSellerId(productId, seller.getId())
                .orElseThrow(() -> new ProductNotFoundException(productId));
        inventoryService.recordProductRemoval(product);
        productRepository.delete(product);
    }

    @Transactional
    public SellerProductResponse updateStock(Principal principal, Long productId,
                                             StockUpdateRequest request) {
        User seller = getSeller(principal);
        requireActive(seller);
        Product product = productRepository.findByIdAndSellerId(productId, seller.getId())
                .orElseThrow(() -> new ProductNotFoundException(productId));
        int previousStock = product.getStockQuantity();
        product.setStockQuantity(request.getStockQuantity());
        inventoryService.recordStockAdjustment(product, previousStock);
        return new SellerProductResponse(productRepository.save(product));
    }

    public List<SellerProductResponse> findLowStock(Principal principal, int threshold) {
        if (threshold < 0) {
            throw new com.pradeep.ecommerce.product.InvalidProductSearchException(
                    "Low-stock threshold must be zero or greater");
        }
        User seller = getSeller(principal);
        return productRepository.findBySellerIdAndStockQuantityLessThanEqualOrderByStockQuantityAscIdAsc(
                        seller.getId(), threshold).stream()
                .map(SellerProductResponse::new)
                .collect(Collectors.toList());
    }

    public List<SellerOrderResponse> findOrders(Principal principal) {
        User seller = getSeller(principal);
        return orderRepository.findSellerOrders(seller.getId()).stream()
                .map(order -> new SellerOrderResponse(order, seller.getId()))
                .collect(Collectors.toList());
    }

    public SellerOrderResponse findOrder(Principal principal, Long orderId) {
        User seller = getSeller(principal);
        Order order = orderRepository.findSellerOrder(orderId, seller.getId())
                .orElseThrow(() -> new com.pradeep.ecommerce.exception.OrderNotFoundException(orderId));
        return new SellerOrderResponse(order, seller.getId());
    }

    public SellerSalesResponse getSales(Principal principal) {
        User seller = getSeller(principal);
        Map<String, BigDecimal> daily = new LinkedHashMap<>();
        Map<String, BigDecimal> monthly = new LinkedHashMap<>();
        BigDecimal gross = BigDecimal.ZERO;
        int soldQuantity = 0;
        Set<Long> paidOrderIds = new HashSet<>();

        for (Order order : orderRepository.findSellerOrders(seller.getId())) {
            if (order.getStatus() == OrderStatus.CANCELLED
                    || !paymentRepository.existsByOrder_IdAndStatus(
                    order.getId(), PaymentStatus.SUCCESS)) {
                continue;
            }
            paidOrderIds.add(order.getId());
            BigDecimal orderGross = BigDecimal.ZERO;
            int orderQuantity = 0;
            for (OrderItem item : order.getItems()) {
                if (seller.getId().equals(item.getSellerId())) {
                    orderGross = orderGross.add(item.getSubtotal());
                    orderQuantity += item.getQuantity();
                }
            }
            gross = gross.add(orderGross);
            soldQuantity += orderQuantity;
            String day = order.getCreatedAt().toLocalDate().toString();
            daily.merge(day, orderGross, BigDecimal::add);
            String month = YearMonth.from(order.getCreatedAt()).toString();
            monthly.merge(month, orderGross, BigDecimal::add);
        }
        return new SellerSalesResponse(paidOrderIds.size(), soldQuantity, gross, daily, monthly);
    }

    public SellerEarningsResponse getEarnings(Principal principal) {
        SellerSalesResponse sales = getSales(principal);
        User seller = getSeller(principal);
        BigDecimal refunds = calculateRefunds(seller.getId());
        BigDecimal net = sales.getGrossSales().subtract(refunds);
        return new SellerEarningsResponse(sales.getGrossSales(), refunds, net);
    }

    private BigDecimal calculateRefunds(Long sellerId) {
        BigDecimal refunds = BigDecimal.ZERO;
        Set<String> refundKeys = new HashSet<>();
        for (Payment refund : paymentRepository.findRefundPaymentsForSeller(sellerId)) {
            if (!refundKeys.add(refund.getIdempotencyKey())) {
                continue;
            }
            Order order = orderRepository.findSellerOrder(refund.getOrderId(), sellerId).orElse(null);
            if (order == null) {
                continue;
            }
            BigDecimal sellerSubtotal = order.getItems().stream()
                    .filter(item -> sellerId.equals(item.getSellerId()))
                    .map(OrderItem::getSubtotal)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            if (order.getTotalAmount().signum() == 0 || sellerSubtotal.signum() == 0) {
                continue;
            }
            BigDecimal allocated = refund.getAmount()
                    .multiply(sellerSubtotal)
                    .divide(order.getTotalAmount(), 2, RoundingMode.HALF_UP);
            refunds = refunds.add(allocated);
        }
        return refunds;
    }

    private User getSeller(Principal principal) {
        User user = userRepository.findByEmailIgnoreCase(principal.getName())
                .orElseThrow(() -> new UserNotFoundException(principal.getName()));
        if (user.getRole() != UserRole.SELLER) {
            throw new SellerProfileNotFoundException(user.getId());
        }
        return user;
    }

    private SellerProfile getSellerProfile(Principal principal) {
        User seller = getSeller(principal);
        return sellerProfileRepository.findByUserId(seller.getId())
                .orElseThrow(() -> new SellerProfileNotFoundException(seller.getId()));
    }

    private void requireActive(User seller) {
        SellerProfile profile = sellerProfileRepository.findByUserId(seller.getId())
                .orElseThrow(() -> new SellerProfileNotFoundException(seller.getId()));
        if (profile.getStatus() != SellerStatus.ACTIVE) {
            throw new SellerSuspendedException();
        }
    }
}
