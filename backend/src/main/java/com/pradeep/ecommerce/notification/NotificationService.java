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
                "SIMULATED EMAIL event=order_confirmation orderId={}",
                event.getOrderId());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onPaymentSuccess(PaymentSuccessEvent event) {
        LOGGER.info(
                "SIMULATED EMAIL event=payment_success orderId={}",
                event.getOrderId());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOrderStatusChanged(OrderStatusChangedEvent event) {
        LOGGER.info(
                "SIMULATED EMAIL event=order_status_changed orderId={} from={} to={}",
                event.getOrderId(),
                event.getPreviousStatus(),
                event.getNewStatus());
    }
}
