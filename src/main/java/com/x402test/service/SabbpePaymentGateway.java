package com.x402test.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

@Service
public class SabbpePaymentGateway {

    private final RestTemplate restTemplate;

    @Value("${app.base-url}")
    private String appBaseUrl;

    @Value("${sabbpe.base-url}")
    private String baseUrl;

    @Value("${sabbpe.userid}")
    private String userid;

    @Value("${sabbpe.merchantid}")
    private String merchantid;

    @Value("${sabbpe.password}")
    private String password;

    @Value("${sabbpe.amount}")
    private int amount;

    @Value("${sabbpe.productinfo:test}")
    private String productinfo;

    @Value("${sabbpe.customer.firstname:Customer}")
    private String customerFirstname;

    @Value("${sabbpe.customer.email:customer@example.com}")
    private String customerEmail;

    @Value("${sabbpe.customer.phone:9999999999}")
    private String customerPhone;

    private static final DateTimeFormatter TIMESTAMP_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public SabbpePaymentGateway(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public SabbpePaymentResult initiatePayment(String sessionToken) {
        String merchantOrderRef = "SABBPE-" + sessionToken.substring(0, 12).toUpperCase() + "-" + System.currentTimeMillis();
        String timestamp = LocalDateTime.now().format(TIMESTAMP_FMT);

        Map<String, Object> tokenResponse = generateToken(timestamp, merchantOrderRef);
        String sabbpeToken = (String) tokenResponse.get("sabbpe_token");
        String sabbpeTransactionId = (String) tokenResponse.get("transaction_id");

        if (sabbpeToken == null) {
            throw new RuntimeException("Failed to get sabbpe_token. Response: " + tokenResponse);
        }

        String frontendUrl = appBaseUrl + "/payment/status?session=" + sessionToken;
        Map<String, Object> initiateResponse = initiateTransaction(sabbpeToken, merchantOrderRef, frontendUrl);

        String paymentUrl = extractPaymentUrl(initiateResponse);
        String sabbpePaymentTxnId = (String) initiateResponse.get("txnid");

        SabbpePaymentResult result = new SabbpePaymentResult();
        result.setPaymentUrl(paymentUrl);
        result.setSabbpeToken(sabbpeToken);
        result.setSabbpeTransactionId(sabbpeTransactionId);
        result.setSabbpePaymentTxnId(sabbpePaymentTxnId);
        result.setMerchantOrderRef(merchantOrderRef);
        result.setInitiativeResponse(initiateResponse);
        return result;
    }

    private Map<String, Object> generateToken(String timestamp, String merchantOrderRef) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("sabbpe_userid", userid);
        payload.put("sabbpe_merchantid", merchantid);
        payload.put("sabbpe_password", password);
        payload.put("timestamp", timestamp);
        payload.put("merchant_order_ref", merchantOrderRef);

        System.out.println("[Sabbpe] Requesting token... order_ref=" + merchantOrderRef);

        ResponseEntity<Map> response = restTemplate.postForEntity(
                baseUrl + "/token", buildRequest(payload), Map.class);

        System.out.println("[Sabbpe] Token response: " + response.getBody());
        return response.getBody();
    }

    private Map<String, Object> initiateTransaction(String sabbpeToken, String merchantOrderRef, String frontendUrl) {
        Map<String, Object> customer = new HashMap<>();
        customer.put("firstname", customerFirstname);
        customer.put("email", customerEmail);
        customer.put("phone", customerPhone);

        Map<String, Object> payload = new HashMap<>();
        payload.put("sabbpe_token", sabbpeToken);
        payload.put("amount", amount);
        payload.put("productinfo", productinfo);
        payload.put("frontend_url", frontendUrl);
        payload.put("customer", customer);

        System.out.println("[Sabbpe] Initiating payment... order_ref=" + merchantOrderRef);

        ResponseEntity<Map> response = restTemplate.postForEntity(
                baseUrl + "/initiate", buildRequest(payload), Map.class);

        System.out.println("[Sabbpe] Initiate response: " + response.getBody());
        return response.getBody();
    }

    private String extractPaymentUrl(Map<String, Object> response) {
        if (response.containsKey("payment_url")) {
            return (String) response.get("payment_url");
        }
        if (response.containsKey("redirect_url")) {
            return (String) response.get("redirect_url");
        }
        if (response.containsKey("data") && response.get("data") instanceof Map) {
            @SuppressWarnings("unchecked")
            Map<String, Object> data = (Map<String, Object>) response.get("data");
            if (data.containsKey("payment_url")) return (String) data.get("payment_url");
            if (data.containsKey("redirect_url")) return (String) data.get("redirect_url");
        }
        System.out.println("[Sabbpe] Could not find payment_url in response. Full body: " + response);
        throw new RuntimeException("Could not find payment_url in Sabbpe initiate response");
    }

    private HttpEntity<Map<String, Object>> buildRequest(Map<String, Object> body) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return new HttpEntity<>(body, headers);
    }

    public static class SabbpePaymentResult {
        private String paymentUrl;
        private String sabbpeToken;
        private String sabbpeTransactionId;
        private String sabbpePaymentTxnId;
        private String merchantOrderRef;
        private Map<String, Object> initiativeResponse;

        public String getPaymentUrl() { return paymentUrl; }
        public void setPaymentUrl(String paymentUrl) { this.paymentUrl = paymentUrl; }
        public String getSabbpeToken() { return sabbpeToken; }
        public void setSabbpeToken(String sabbpeToken) { this.sabbpeToken = sabbpeToken; }
        public String getSabbpeTransactionId() { return sabbpeTransactionId; }
        public void setSabbpeTransactionId(String sabbpeTransactionId) { this.sabbpeTransactionId = sabbpeTransactionId; }
        public String getSabbpePaymentTxnId() { return sabbpePaymentTxnId; }
        public void setSabbpePaymentTxnId(String sabbpePaymentTxnId) { this.sabbpePaymentTxnId = sabbpePaymentTxnId; }
        public String getMerchantOrderRef() { return merchantOrderRef; }
        public void setMerchantOrderRef(String merchantOrderRef) { this.merchantOrderRef = merchantOrderRef; }
        public Map<String, Object> getInitiativeResponse() { return initiativeResponse; }
        public void setInitiativeResponse(Map<String, Object> initiativeResponse) { this.initiativeResponse = initiativeResponse; }
    }
}
