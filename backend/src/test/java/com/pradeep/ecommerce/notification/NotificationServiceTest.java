package com.pradeep.ecommerce.notification;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.math.BigDecimal;

import com.pradeep.ecommerce.order.OrderStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

@ExtendWith(OutputCaptureExtension.class)
class NotificationServiceTest {

    private final NotificationService notificationService = new NotificationService();

    @Test
    void logsSimulatedEmailsForOrderPaymentAndStatusEvents(CapturedOutput output) {
        notificationService.onOrderConfirmation(
                new OrderConfirmationEvent(11L, "buyer@example.com", new BigDecimal("25.50")));
        notificationService.onPaymentSuccess(
                new PaymentSuccessEvent(11L, "buyer@example.com", new BigDecimal("25.50")));
        notificationService.onOrderStatusChanged(
                new OrderStatusChangedEvent(
                        11L, "buyer@example.com", OrderStatus.PENDING, OrderStatus.SHIPPED));

        assertTrue(output.getOut().contains("event=order_confirmation orderId=11"));
        assertTrue(output.getOut().contains("event=payment_success orderId=11"));
        assertTrue(output.getOut().contains("event=order_status_changed orderId=11"));
        assertTrue(output.getOut().contains("from=PENDING to=SHIPPED"));
        assertFalse(output.getOut().contains("buyer@example.com"));
        assertFalse(output.getOut().contains("25.50"));
    }
}
