package com.x402test.service;

import com.x402test.model.PaymentSession;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Service
public class PaymentSessionService {

    private final ConcurrentMap<String, PaymentSession> sessions = new ConcurrentHashMap<>();
    private final ConcurrentMap<String, String> transactionToSession = new ConcurrentHashMap<>();
    private final ConcurrentMap<String, String> merchantOrderRefToSession = new ConcurrentHashMap<>();
    private final ConcurrentMap<String, String> sabbpePaymentTxnIdToSession = new ConcurrentHashMap<>();
    private final SecureRandom secureRandom = new SecureRandom();

    public String createSession() {
        String token = generateToken();
        sessions.put(token, new PaymentSession("pending", System.currentTimeMillis()));
        return token;
    }

    public boolean hasSession(String id) {
        return sessions.containsKey(id) || transactionToSession.containsKey(id) || merchantOrderRefToSession.containsKey(id) || sabbpePaymentTxnIdToSession.containsKey(id);
    }

    public PaymentSession getSession(String id) {
        PaymentSession session = sessions.get(id);
        if (session != null) return session;
        String sessionId = transactionToSession.get(id);
        if (sessionId != null) return sessions.get(sessionId);
        sessionId = merchantOrderRefToSession.get(id);
        if (sessionId != null) return sessions.get(sessionId);
        sessionId = sabbpePaymentTxnIdToSession.get(id);
        return sessionId != null ? sessions.get(sessionId) : null;
    }

    public void markSabbpeInitiated(String sessionId, String sabbpeTransactionId, String sabbpeToken, String merchantOrderRef, String protectedData, String sabbpePaymentTxnId) {
        PaymentSession session = sessions.get(sessionId);
        if (session != null) {
            session.setSabbpeTransactionId(sabbpeTransactionId);
            session.setSabbpeToken(sabbpeToken);
            session.setMerchantOrderRef(merchantOrderRef);
            session.setProtectedData(protectedData);
            session.setSabbpePaymentTxnId(sabbpePaymentTxnId);
            merchantOrderRefToSession.put(merchantOrderRef, sessionId);
            if (sabbpePaymentTxnId != null) {
                sabbpePaymentTxnIdToSession.put(sabbpePaymentTxnId, sessionId);
            }
        }
    }

    public String findByMerchantOrderRef(String merchantOrderRef) {
        return merchantOrderRefToSession.get(merchantOrderRef);
    }

    public String findBySabbpePaymentTxnId(String sabbpePaymentTxnId) {
        return sabbpePaymentTxnIdToSession.get(sabbpePaymentTxnId);
    }

    public void markPaid(String sessionId, String transactionId) {
        PaymentSession session = sessions.get(sessionId);
        if (session != null) {
            session.setStatus("paid");
            session.setTransactionId(transactionId);
            transactionToSession.put(transactionId, sessionId);
        }
    }

    public String generateTransactionId() {
        return generateToken();
    }

    private String generateToken() {
        byte[] bytes = new byte[16];
        secureRandom.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }
}
