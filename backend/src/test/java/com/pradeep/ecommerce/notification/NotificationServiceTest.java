package com.pradeep.ecommerce.notification;

import static org.junit.jupiter.api.Assertions.assertTrue;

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

        assertTrue(output.getOut().contains("subject=\"Order confirmation\""));
        assertTrue(output.getOut().contains("subject=\"Payment successful\""));
        assertTrue(output.getOut().contains("subject=\"Order status update\""));
        assertTrue(output.getOut().contains("buyer@example.com"));
    }
}
