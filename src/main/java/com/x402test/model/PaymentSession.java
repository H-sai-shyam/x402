package com.x402test.model;

public class PaymentSession {

    private String status;
    private String transactionId;
    private long createdAt;
    private String sabbpeTransactionId;
    private String sabbpeToken;
    private String merchantOrderRef;
    private String sabbpePaymentTxnId;
    private String protectedData;

    public PaymentSession() {}

    public PaymentSession(String status, long createdAt) {
        this.status = status;
        this.createdAt = createdAt;
    }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getTransactionId() { return transactionId; }
    public void setTransactionId(String transactionId) { this.transactionId = transactionId; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    public String getSabbpeTransactionId() { return sabbpeTransactionId; }
    public void setSabbpeTransactionId(String sabbpeTransactionId) { this.sabbpeTransactionId = sabbpeTransactionId; }

    public String getSabbpeToken() { return sabbpeToken; }
    public void setSabbpeToken(String sabbpeToken) { this.sabbpeToken = sabbpeToken; }

    public String getMerchantOrderRef() { return merchantOrderRef; }
    public void setMerchantOrderRef(String merchantOrderRef) { this.merchantOrderRef = merchantOrderRef; }

    public String getSabbpePaymentTxnId() { return sabbpePaymentTxnId; }
    public void setSabbpePaymentTxnId(String sabbpePaymentTxnId) { this.sabbpePaymentTxnId = sabbpePaymentTxnId; }

    public String getProtectedData() { return protectedData; }
    public void setProtectedData(String protectedData) { this.protectedData = protectedData; }
}
