package com.pradeep.ecommerce.notification;

import java.util.Locale;
import java.util.function.Supplier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Service
public class NotificationService {

    private static final Logger LOGGER = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationWriter writer;

    public NotificationService(NotificationWriter writer) {
        this.writer = writer;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOrderConfirmation(OrderConfirmationEvent event) {
        saveNotification(NotificationType.ORDER_CONFIRMATION, event.getOrderId(), () -> new Notification(
                NotificationType.ORDER_CONFIRMATION, event.getRecipientEmail(), "Order confirmation",
                "Order #" + event.getOrderId() + " was placed. Total: " + event.getTotalAmount().toPlainString()));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onPaymentSuccess(PaymentSuccessEvent event) {
        saveNotification(NotificationType.PAYMENT_SUCCESS, event.getOrderId(), () -> new Notification(
                NotificationType.PAYMENT_SUCCESS, event.getRecipientEmail(), "Payment successful",
                "Payment for order #" + event.getOrderId() + " succeeded. Amount: "
                        + event.getAmount().toPlainString()));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOrderStatusChanged(OrderStatusChangedEvent event) {
        saveNotification(NotificationType.ORDER_STATUS_CHANGED, event.getOrderId(), () -> new Notification(
                NotificationType.ORDER_STATUS_CHANGED, event.getRecipientEmail(), "Order status update",
                "Order #" + event.getOrderId() + " changed from "
                        + event.getPreviousStatus() + " to " + event.getNewStatus() + "."));
        LOGGER.info("Order status event orderId={} from={} to={}",
                event.getOrderId(), event.getPreviousStatus(), event.getNewStatus());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onPaymentRefunded(PaymentRefundedEvent event) {
        saveNotification(NotificationType.PAYMENT_REFUNDED, event.getOrderId(), () -> new Notification(
                NotificationType.PAYMENT_REFUNDED, event.getRecipientEmail(), "Payment refunded",
                "Payment for order #" + event.getOrderId() + " was refunded. Amount: "
                        + event.getAmount().toPlainString()));
    }

    private void saveNotification(NotificationType type, Long orderId, Supplier<Notification> notification) {
        try {
            writer.save(notification.get());
            if (LOGGER.isInfoEnabled()) {
                LOGGER.info("SIMULATED EMAIL event={} orderId={}", type.name().toLowerCase(Locale.ROOT), orderId);
            }
        } catch (RuntimeException exception) {
            LOGGER.error("Simulated notification failed event={} orderId={} errorType={}",
                    type, orderId, exception.getClass().getName());
        }
    }
}
