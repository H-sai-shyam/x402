package com.x402test.controller;

import com.x402test.model.PaymentSession;
import com.x402test.service.PaymentSessionService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
public class PaymentResultController {

    private final PaymentSessionService paymentSessionService;
    private final SimpMessagingTemplate messagingTemplate;

    public PaymentResultController(PaymentSessionService paymentSessionService, SimpMessagingTemplate messagingTemplate) {
        this.paymentSessionService = paymentSessionService;
        this.messagingTemplate = messagingTemplate;
    }

    @GetMapping(value = "/payment-result", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> paymentResult(
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "txnid", required = false) String txnid) {

        if ("SUCCESS".equalsIgnoreCase(status)) {
            String sessionId = null;

            if (txnid != null) {
                sessionId = paymentSessionService.findBySabbpePaymentTxnId(txnid);
            }

            if (sessionId != null) {
                PaymentSession session = paymentSessionService.getSession(sessionId);
                if (session != null && !"paid".equals(session.getStatus())) {
                    paymentSessionService.markPaid(sessionId, txnid);
                    messagingTemplate.convertAndSend("/topic/payment/" + sessionId,
                            Map.of("status", "paid", "transaction_id", txnid));
                }
            }

            return ResponseEntity.ok(
                    "<!DOCTYPE html>" +
                    "<html>" +
                    "<head><title>Payment Successful</title></head>" +
                    "<body style=\"font-family:sans-serif;display:flex;justify-content:center;align-items:center;height:100vh;margin:0;background:#f5f5f5;\">" +
                    "<div style=\"background:white;padding:2rem;border-radius:8px;box-shadow:0 2px 10px rgba(0,0,0,0.1);text-align:center;max-width:500px;\">" +
                    "<h1 style=\"color:#16a34a;\">Payment Successful!</h1>" +
                    "<p>Your transaction ID is: <strong>" + (txnid != null ? txnid : "N/A") + "</strong></p>" +
                    "<p>You can now access the resource using this transaction ID.</p>" +
                    "<button onclick=\"fetchResource('" + (txnid != null ? txnid : "") + "')\" " +
                    "style=\"display:inline-block;background:#4f46e5;color:white;border:none;padding:12px 24px;border-radius:6px;font-size:16px;margin-top:10px;cursor:pointer;\">View Resource</button>" +
                    "<div id=\"resourceData\" style=\"margin-top:1rem;\"></div>" +
                    "</div>" +
                    "<script>" +
                    "function fetchResource(txnId) {" +
                    "  var d = document.getElementById('resourceData');" +
                    "  d.innerHTML = '<div style=\"width:28px;height:28px;border:3px solid #e0e0e0;border-top:3px solid #4f46e5;border-radius:50%;animation:spin 0.8s linear infinite;margin:1rem auto;\"></div>';" +
                    "  fetch('/resource?transaction_id=' + encodeURIComponent(txnId))" +
                    "    .then(function(r) { return r.json(); })" +
                    "    .then(function(data) {" +
                    "      d.innerHTML = '<div style=\"background:#f0fdf4;border:1px solid #86efac;border-radius:8px;padding:1rem;text-align:left;margin-top:0.5rem;\">' +" +
                    "        '<h3 style=\"margin:0 0 0.75rem 0;color:#166534;font-size:1rem;\">Protected Resource</h3>' +" +
                    "        '<table style=\"width:100%;border-collapse:collapse;\">' +" +
                    "        '<tr><td style=\"padding:6px 8px;color:#6b7280;font-size:0.85rem;width:80px;\">Status</td><td style=\"padding:6px 8px;color:#166534;font-weight:600;\">' + (data.success ? 'Success' : 'Failed') + '</td></tr>' +" +
                    "        '<tr><td style=\"padding:6px 8px;color:#6b7280;font-size:0.85rem;\">Data</td><td style=\"padding:6px 8px;font-size:0.9rem;font-weight:500;\">' + (data.data||'').replace(/&/g,'&amp;').replace(/</g,'&lt;') + '</td></tr>' +" +
                    "        '<tr><td style=\"padding:6px 8px;color:#6b7280;font-size:0.85rem;\">Txn ID</td><td style=\"padding:6px 8px;font-family:monospace;font-size:0.8rem;\">' + (data.transaction_id||'').replace(/&/g,'&amp;').replace(/</g,'&lt;') + '</td></tr>' +" +
                    "        '</table></div>';" +
                    "    })" +
                    "    .catch(function() {" +
                    "      d.innerHTML = '<div style=\"background:#fee2e2;border:1px solid #fca5a5;border-radius:8px;padding:0.75rem;margin-top:0.5rem;color:#991b1b;font-size:0.85rem;\">Error loading resource</div>';" +
                    "    });" +
                    "}" +
                    "<style>@keyframes spin{to{transform:rotate(360deg)}}</style>" +
                    "</script>" +
                    "</body>" +
                    "</html>"
            );
        }

        return ResponseEntity.ok(
                "<!DOCTYPE html>" +
                "<html>" +
                "<head><title>Payment Status</title></head>" +
                "<body style=\"font-family:sans-serif;display:flex;justify-content:center;align-items:center;height:100vh;margin:0;background:#f5f5f5;\">" +
                "<div style=\"background:white;padding:2rem;border-radius:8px;box-shadow:0 2px 10px rgba(0,0,0,0.1);text-align:center;max-width:500px;\">" +
                "<h1 style=\"color:#dc2626;\">Payment " + (status != null ? status : "Unknown") + "</h1>" +
                "<p>Your payment did not complete successfully. Please try again.</p>" +
                "<a href=\"/\" style=\"display:inline-block;background:#4f46e5;color:white;text-decoration:none;padding:12px 24px;border-radius:6px;font-size:16px;margin-top:10px;\">Try Again</a>" +
                "</div>" +
                "</body>" +
                "</html>"
        );
    }
}
