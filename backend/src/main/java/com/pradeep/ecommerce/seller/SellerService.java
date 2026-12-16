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
import com.pradeep.ecommerce.order.OrderSalesProjection;
import com.pradeep.ecommerce.order.OrderRepository;
import com.pradeep.ecommerce.payment.PaymentRefundAllocationProjection;
import com.pradeep.ecommerce.payment.PaymentRepository;
import com.pradeep.ecommerce.product.CreateProductRequest;
import com.pradeep.ecommerce.product.Product;
import com.pradeep.ecommerce.product.ProductMapper;
import com.pradeep.ecommerce.product.ProductRepository;
import com.pradeep.ecommerce.product.UpdateProductRequest;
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
        return calculateSales(seller.getId());
    }

    private SellerSalesResponse calculateSales(Long sellerId) {
        Map<String, BigDecimal> daily = new LinkedHashMap<>();
        Map<String, BigDecimal> monthly = new LinkedHashMap<>();
        BigDecimal gross = BigDecimal.ZERO;
        int soldQuantity = 0;
        List<OrderSalesProjection> sales = orderRepository.findSellerSales(sellerId);
        for (OrderSalesProjection order : sales) {
            BigDecimal orderGross = order.getGrossSales();
            gross = gross.add(orderGross);
            soldQuantity = Math.addExact(soldQuantity, Math.toIntExact(order.getSoldQuantity()));
            String day = order.getCreatedAt().toLocalDate().toString();
            daily.merge(day, orderGross, BigDecimal::add);
            String month = YearMonth.from(order.getCreatedAt()).toString();
            monthly.merge(month, orderGross, BigDecimal::add);
        }
        return new SellerSalesResponse(sales.size(), soldQuantity, gross, daily, monthly);
    }

    public SellerEarningsResponse getEarnings(Principal principal) {
        User seller = getSeller(principal);
        SellerSalesResponse sales = calculateSales(seller.getId());
        BigDecimal refunds = calculateRefunds(seller.getId());
        BigDecimal net = sales.getGrossSales().subtract(refunds);
        return new SellerEarningsResponse(sales.getGrossSales(), refunds, net);
    }

    private BigDecimal calculateRefunds(Long sellerId) {
        BigDecimal refunds = BigDecimal.ZERO;
        Set<String> refundKeys = new HashSet<>();
        for (PaymentRefundAllocationProjection refund
                : paymentRepository.findRefundAllocationsForSeller(sellerId)) {
            if (!refundKeys.add(refund.getIdempotencyKey())
                    || refund.getOrderTotal().signum() == 0
                    || refund.getSellerSubtotal() == null
                    || refund.getSellerSubtotal().signum() == 0) {
                continue;
            }
            BigDecimal allocated = refund.getAmount().multiply(refund.getSellerSubtotal())
                    .divide(refund.getOrderTotal(), 2, RoundingMode.HALF_UP);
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
