package com.pradeep.ecommerce.notification;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

import java.math.BigDecimal;

import com.pradeep.ecommerce.order.OrderStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.dao.DataAccessResourceFailureException;

@ExtendWith({MockitoExtension.class, OutputCaptureExtension.class})
class NotificationServiceTest {

    @Mock
    private NotificationWriter writer;

    @Test
    void logsMetadataWithoutRecipientOrAmount(CapturedOutput output) {
        NotificationService service = new NotificationService(writer);
        service.onPaymentSuccess(new PaymentSuccessEvent(
                11L, "buyer@example.com", new BigDecimal("25.50")));

        verify(writer).save(any(Notification.class));
        assertTrue(output.getOut().contains("event=payment_success orderId=11"));
        assertFalse(output.getOut().contains("buyer@example.com"));
        assertFalse(output.getOut().contains("25.50"));
    }

    @Test
    void logsOrderStatusTransitionsWithoutRecipient(CapturedOutput output) {
        NotificationService service = new NotificationService(writer);
        service.onOrderStatusChanged(new OrderStatusChangedEvent(
                11L, "buyer@example.com", OrderStatus.PENDING, OrderStatus.CONFIRMED));

        assertTrue(output.getOut().contains("event=order_status_changed orderId=11"));
        assertTrue(output.getOut().contains("from=PENDING to=CONFIRMED"));
        assertFalse(output.getOut().contains("buyer@example.com"));
    }

    @Test
    void logsPersistenceFailureWithoutSensitiveExceptionMessage(CapturedOutput output) {
        doThrow(new DataAccessResourceFailureException("buyer@example.com"))
                .when(writer).save(any(Notification.class));
        NotificationService service = new NotificationService(writer);
        service.onPaymentRefunded(new PaymentRefundedEvent(
                11L, "buyer@example.com", new BigDecimal("25.50")));

        assertTrue(output.getOut().contains("Simulated notification failed"));
        assertTrue(output.getOut().contains("DataAccessResourceFailureException"));
        assertFalse(output.getOut().contains("buyer@example.com"));
        assertFalse(output.getOut().contains("25.50"));
    }
}
