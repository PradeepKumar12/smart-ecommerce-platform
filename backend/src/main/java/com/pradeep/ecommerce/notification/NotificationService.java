package com.pradeep.ecommerce.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Service
public class NotificationService {

    private static final Logger LOGGER = LoggerFactory.getLogger(NotificationService.class);

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOrderConfirmation(OrderConfirmationEvent event) {
        LOGGER.info(
                "SIMULATED EMAIL to={} subject=\"Order confirmation\" body=\"Order {} created; total {}\"",
                event.getRecipientEmail(),
                event.getOrderId(),
                event.getTotalAmount());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onPaymentSuccess(PaymentSuccessEvent event) {
        LOGGER.info(
                "SIMULATED EMAIL to={} subject=\"Payment successful\" body=\"Payment for order {} succeeded; amount {}\"",
                event.getRecipientEmail(),
                event.getOrderId(),
                event.getAmount());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOrderStatusChanged(OrderStatusChangedEvent event) {
        LOGGER.info(
                "SIMULATED EMAIL to={} subject=\"Order status update\" body=\"Order {} status changed from {} to {}\"",
                event.getRecipientEmail(),
                event.getOrderId(),
                event.getPreviousStatus(),
                event.getNewStatus());
    }
}
