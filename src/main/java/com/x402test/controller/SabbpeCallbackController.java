package com.x402test.controller;

import com.x402test.model.PaymentSession;
import com.x402test.service.PaymentSessionService;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/sabbpe")
public class SabbpeCallbackController {

    private final PaymentSessionService paymentSessionService;
    private final SimpMessagingTemplate messagingTemplate;

    public SabbpeCallbackController(PaymentSessionService paymentSessionService, SimpMessagingTemplate messagingTemplate) {
        this.paymentSessionService = paymentSessionService;
        this.messagingTemplate = messagingTemplate;
    }

    @PostMapping("/callback")
    public ResponseEntity<?> handleCallback(@RequestBody Map<String, Object> body) {
        System.out.println("[Sabbpe Callback] Received: " + body);

        String merchantOrderRef = (String) body.get("merchant_order_ref");
        if (merchantOrderRef == null) {
            merchantOrderRef = (String) body.get("order_ref");
        }

        String sessionId = null;

        if (merchantOrderRef != null) {
            sessionId = paymentSessionService.findByMerchantOrderRef(merchantOrderRef);
        }

        if (sessionId == null) {
            String session = (String) body.get("session");
            if (session != null && paymentSessionService.hasSession(session)) {
                sessionId = session;
            }
        }

        if (sessionId == null) {
            System.out.println("[Sabbpe Callback] No session found. merchant_order_ref=" + merchantOrderRef);
            return ResponseEntity.badRequest().body(Map.of("error", "Unknown session"));
        }

        String status = (String) body.get("status");
        if (status == null) {
            status = (String) body.get("payment_status");
        }

        boolean isSuccess = "success".equalsIgnoreCase(status)
                || "completed".equalsIgnoreCase(status)
                || "paid".equalsIgnoreCase(status);

        if (!isSuccess) {
            System.out.println("[Sabbpe Callback] Payment not successful. Status: " + status);
            return ResponseEntity.ok(Map.of("received", true, "message", "Callback processed, payment not completed"));
        }

        String transactionId = (String) body.get("transaction_id");
        if (transactionId == null) {
            transactionId = (String) body.get("sabbpe_transaction_id");
        }
        if (transactionId == null) {
            transactionId = paymentSessionService.generateTransactionId();
        }

        paymentSessionService.markPaid(sessionId, transactionId);

        PaymentSession session = paymentSessionService.getSession(sessionId);
        String data = session != null && session.getProtectedData() != null
                ? session.getProtectedData()
                : "This is the protected resource you requested.";

        System.out.println("[Sabbpe Callback] Payment successful. Session: " + sessionId + " TXN: " + transactionId);

        messagingTemplate.convertAndSend("/topic/payment/" + sessionId,
                Map.of("status", "paid", "transaction_id", transactionId, "data", data));

        return ResponseEntity.ok(Map.of("success", true, "transaction_id", transactionId));
    }
}
