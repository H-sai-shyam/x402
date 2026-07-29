package com.x402test.controller;

import com.x402test.model.PaymentSession;
import com.x402test.service.PaymentSessionService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class PaymentStatusController {

    private final PaymentSessionService paymentSessionService;

    public PaymentStatusController(PaymentSessionService paymentSessionService) {
        this.paymentSessionService = paymentSessionService;
    }

    @GetMapping(value = "/payment/status", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> paymentStatus(@RequestParam String session) {
        if (session == null) {
            return ResponseEntity.badRequest().body("Missing session parameter.");
        }

        PaymentSession ps = paymentSessionService.getSession(session);

        if (ps != null && "paid".equals(ps.getStatus())) {
            return ResponseEntity.ok(
                    "<!DOCTYPE html>" +
                    "<html>" +
                    "<head><title>Payment Successful</title></head>" +
                    "<body style=\"font-family:sans-serif;display:flex;justify-content:center;align-items:center;height:100vh;margin:0;background:#f5f5f5;\">" +
                    "<div style=\"background:white;padding:2rem;border-radius:8px;box-shadow:0 2px 10px rgba(0,0,0,0.1);text-align:center;max-width:500px;\">" +
                    "<h1 style=\"color:#16a34a;\">Payment Successful!</h1>" +
                    "<p>Your transaction ID is: <strong>" + (ps.getTransactionId() != null ? ps.getTransactionId() : "N/A") + "</strong></p>" +
                    "<p><strong>Data:</strong> " + (ps.getProtectedData() != null ? ps.getProtectedData() : "This is the protected resource you requested.") + "</p>" +
                    "<a href=\"/resource?transaction_id=" + (ps.getTransactionId() != null ? ps.getTransactionId() : session) + "\" " +
                    "style=\"display:inline-block;background:#4f46e5;color:white;text-decoration:none;padding:12px 24px;border-radius:6px;font-size:16px;margin-top:10px;\">Access Resource</a>" +
                    "</div>" +
                    "</body>" +
                    "</html>"
            );
        }

        return ResponseEntity.ok(
                "<!DOCTYPE html>" +
                "<html>" +
                "<head>" +
                "<title>Payment Processing</title>" +
                "<script src=\"https://cdnjs.cloudflare.com/ajax/libs/sockjs-client/1.6.1/sockjs.min.js\"></script>" +
                "<script src=\"https://cdnjs.cloudflare.com/ajax/libs/stomp.js/2.3.3/stomp.min.js\"></script>" +
                "</head>" +
                "<body style=\"font-family:sans-serif;display:flex;justify-content:center;align-items:center;height:100vh;margin:0;background:#f5f5f5;\">" +
                "<div id=\"waiting\" style=\"background:white;padding:2rem;border-radius:8px;box-shadow:0 2px 10px rgba(0,0,0,0.1);text-align:center;max-width:500px;\">" +
                "<h1>Processing Payment</h1>" +
                "<p>Waiting for payment confirmation...</p>" +
                "<p style=\"color:#666;font-size:14px;\">Please complete the payment on Sabbpe. This page will update automatically once payment is confirmed.</p>" +
                "<div id=\"spinner\" style=\"margin:20px auto;width:40px;height:40px;border:4px solid #e0e0e0;border-top:4px solid #4f46e5;border-radius:50%;animation:spin 1s linear infinite;\"></div>" +
                "</div>" +
                "<div id=\"success\" style=\"display:none;background:white;padding:2rem;border-radius:8px;box-shadow:0 2px 10px rgba(0,0,0,0.1);text-align:center;max-width:500px;\">" +
                "<h1 style=\"color:#16a34a;\">Payment Successful!</h1>" +
                "<p>Your transaction ID is: <strong id=\"txn-id\"></strong></p>" +
                "<p>You can now access the resource.</p>" +
                "<p><strong>Data:</strong> <span id=\"paid-data\"></span></p>" +
                "<a id=\"resource-link\" href=\"\" style=\"display:inline-block;background:#4f46e5;color:white;text-decoration:none;padding:12px 24px;border-radius:6px;font-size:16px;margin-top:10px;\">Access Resource</a>" +
                "</div>" +
                "<style>@keyframes spin{0%{transform:rotate(0deg)}100%{transform:rotate(360deg)}}</style>" +
                "<script>" +
                "var sessionId = '" + session + "';" +
                "var socket = new SockJS('/ws');" +
                "var stompClient = Stomp.over(socket);" +
                "stompClient.connect({}, function() {" +
                "  stompClient.subscribe('/topic/payment/' + sessionId, function(msg) {" +
                "    var data = JSON.parse(msg.body);" +
                "    document.getElementById('waiting').style.display = 'none';" +
                "    document.getElementById('success').style.display = 'block';" +
                "    document.getElementById('txn-id').textContent = data.transaction_id;" +
                "    if (data.data) document.getElementById('paid-data').textContent = data.data;" +
                "    document.getElementById('resource-link').href = '/resource?transaction_id=' + data.transaction_id;" +
                "  });" +
                "});" +
                "</script>" +
                "</body>" +
                "</html>"
        );
    }
}
