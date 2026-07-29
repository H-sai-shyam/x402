package com.x402test.controller;

import com.x402test.model.PaymentSession;
import com.x402test.service.PaymentSessionService;
import com.x402test.service.SabbpePaymentGateway;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
public class PaymentController {

    private final PaymentSessionService paymentSessionService;
    private final SimpMessagingTemplate messagingTemplate;
    private final SabbpePaymentGateway sabbpePaymentGateway;

    @org.springframework.beans.factory.annotation.Value("${app.base-url}")
    private String appBaseUrl;

    public PaymentController(PaymentSessionService paymentSessionService, SimpMessagingTemplate messagingTemplate, SabbpePaymentGateway sabbpePaymentGateway) {
        this.paymentSessionService = paymentSessionService;
        this.messagingTemplate = messagingTemplate;
        this.sabbpePaymentGateway = sabbpePaymentGateway;
    }

    @GetMapping("/resource")
    public ResponseEntity<?> getResource(
            @RequestParam(value = "transaction_id", required = false) String transactionId,
            @RequestHeader(value = "x-transaction-id", required = false) String headerTransactionId) {

        String tid = transactionId != null ? transactionId : headerTransactionId;

        if (tid != null) {
            PaymentSession session = paymentSessionService.getSession(tid);
            if (session != null && "paid".equals(session.getStatus())) {
                return ResponseEntity.ok(Map.of(
                        "success", true,
                        "data", session.getProtectedData() != null ? session.getProtectedData() : "This is the protected resource you requested.",
                        "transaction_id", tid
                ));
            }
        }

        String sessionToken = paymentSessionService.createSession();
        String protectedData = "This is the protected resource you requested.";

        try {
            SabbpePaymentGateway.SabbpePaymentResult result = sabbpePaymentGateway.initiatePayment(sessionToken);

            paymentSessionService.markSabbpeInitiated(
                    sessionToken,
                    result.getSabbpeTransactionId(),
                    result.getSabbpeToken(),
                    result.getMerchantOrderRef(),
                    protectedData,
                    result.getSabbpePaymentTxnId()
            );

            return ResponseEntity.status(HttpStatus.PAYMENT_REQUIRED).body(Map.of(
                    "error", "Payment Required",
                    "message", "You must pay to access this resource.",
                    "payment_link", result.getPaymentUrl(),
                    "session", sessionToken,
                    "merchant_order_ref", result.getMerchantOrderRef()
            ));
        } catch (Exception e) {
            System.err.println("[Payment] Sabbpe initiation failed: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.PAYMENT_REQUIRED).body(Map.of(
                    "error", "Payment Required",
                    "message", "You must pay to access this resource. Sabbpe gateway temporarily unavailable.",
                    "payment_link", appBaseUrl + "/pay?session=" + sessionToken,
                    "session", sessionToken,
                    "note", "Fallback mock payment. Sabbpe error: " + e.getClass().getSimpleName() + " - " + e.getMessage()
            ));
        }
    }

    @GetMapping(value = "/pay", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> showPaymentForm(@RequestParam String session) {
        if (session == null || !paymentSessionService.hasSession(session)) {
            return ResponseEntity.badRequest().body("Invalid payment session.");
        }

        return ResponseEntity.ok(
                "<!DOCTYPE html>" +
                "<html>" +
                "<head>" +
                "<title>Payment Required</title>" +
                "<script src=\"https://cdnjs.cloudflare.com/ajax/libs/sockjs-client/1.6.1/sockjs.min.js\"></script>" +
                "<script src=\"https://cdnjs.cloudflare.com/ajax/libs/stomp.js/2.3.3/stomp.min.js\"></script>" +
                "</head>" +
                "<body style=\"font-family:sans-serif;display:flex;justify-content:center;align-items:center;height:100vh;margin:0;background:#f5f5f5;\">" +
                "<div id=\"payment-form\" style=\"background:white;padding:2rem;border-radius:8px;box-shadow:0 2px 10px rgba(0,0,0,0.1);text-align:center;max-width:400px;\">" +
                "<h1>Payment Required</h1>" +
                "<p>You need to pay <strong>$10.00</strong> to access this resource.</p>" +
                "<button id=\"pay-btn\" onclick=\"pay()\" style=\"background:#4f46e5;color:white;border:none;padding:12px 24px;border-radius:6px;font-size:16px;cursor:pointer;\">Pay $10.00</button>" +
                "<p id=\"pay-status\" style=\"margin-top:12px;color:#666;\"></p>" +
                "</div>" +
                "<div id=\"payment-success\" style=\"display:none;background:white;padding:2rem;border-radius:8px;box-shadow:0 2px 10px rgba(0,0,0,0.1);text-align:center;max-width:500px;\">" +
                "<h1>Payment Successful!</h1>" +
                "<p>Your transaction ID is: <strong id=\"txn-id\"></strong></p>" +
                "<p>You can now access the resource using this transaction ID.</p>" +
                "<a id=\"resource-link\" href=\"\" style=\"display:inline-block;background:#4f46e5;color:white;text-decoration:none;padding:12px 24px;border-radius:6px;font-size:16px;margin-top:10px;\">Access Resource</a>" +
                "</div>" +
                "<script>" +
                "var sessionId = '" + session + "';" +
                "var stompClient = null;" +
                "function connect() {" +
                "  var socket = new SockJS('/ws');" +
                "  stompClient = Stomp.over(socket);" +
                "  stompClient.connect({}, function() {" +
                "    stompClient.subscribe('/topic/payment/' + sessionId, function(msg) {" +
                "      var data = JSON.parse(msg.body);" +
                "      showSuccess(data.transaction_id);" +
                "    });" +
                "  });" +
                "}" +
                "function pay() {" +
                "  document.getElementById('pay-btn').disabled = true;" +
                "  document.getElementById('pay-status').textContent = 'Processing payment...';" +
                "  fetch('/pay', {" +
                "    method: 'POST'," +
                "    headers: {'Content-Type': 'application/x-www-form-urlencoded'}," +
                "    body: 'session=' + encodeURIComponent(sessionId)" +
                "  })" +
                "  .then(function(r) { return r.json(); })" +
                "  .then(function(data) {" +
                "    if (data.success) {" +
                "      showSuccess(data.transaction_id);" +
                "    }" +
                "  })" +
                "  .catch(function() {" +
                "    document.getElementById('pay-status').textContent = 'Payment failed.';" +
                "    document.getElementById('pay-btn').disabled = false;" +
                "  });" +
                "}" +
                "function showSuccess(txnId) {" +
                "  document.getElementById('payment-form').style.display = 'none';" +
                "  document.getElementById('payment-success').style.display = 'block';" +
                "  document.getElementById('txn-id').textContent = txnId;" +
                "  document.getElementById('resource-link').href = '/resource?transaction_id=' + txnId;" +
                "}" +
                "connect();" +
                "</script>" +
                "</body>" +
                "</html>"
        );
    }

    @PostMapping("/pay")
    public ResponseEntity<?> processPayment(@RequestParam String session) {
        if (session == null || !paymentSessionService.hasSession(session)) {
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid payment session."));
        }

        String transactionId = paymentSessionService.generateTransactionId();
        paymentSessionService.markPaid(session, transactionId);

        System.out.println("[Payment] Session " + session + " paid. Transaction ID: " + transactionId);

        messagingTemplate.convertAndSend("/topic/payment/" + session,
                Map.of("status", "paid", "transaction_id", transactionId));

        return ResponseEntity.ok(Map.of("success", true, "transaction_id", transactionId));
    }

    @PostMapping("/webhook/payment")
    public ResponseEntity<?> paymentWebhook(@RequestBody Map<String, Object> body) {
        String sessionId = (String) body.get("session_id");
        String transactionId = (String) body.get("transaction_id");
        String status = (String) body.get("status");

        System.out.println("[Webhook] Received payment callback: " + body);

        if (sessionId == null || !paymentSessionService.hasSession(sessionId)) {
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid session_id"));
        }

        if ("completed".equals(status) || "paid".equals(status)) {
            String tid = transactionId != null ? transactionId : paymentSessionService.generateTransactionId();
            paymentSessionService.markPaid(sessionId, tid);
            System.out.println("[Webhook] Session " + sessionId + " marked as paid with transaction " + tid);

            messagingTemplate.convertAndSend("/topic/payment/" + sessionId,
                    Map.of("status", "paid", "transaction_id", tid));

            return ResponseEntity.ok(Map.of("success", true, "transaction_id", tid));
        }

        return ResponseEntity.badRequest().body(Map.of("error", "Unsupported status"));
    }
}
