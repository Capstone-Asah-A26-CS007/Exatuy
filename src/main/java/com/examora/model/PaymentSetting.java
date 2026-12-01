package com.examora.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * PaymentSetting Model - Stores Sumopod payment gateway configuration
 * and dummy quota pricing controlled by admin/teacher.
 */
public class PaymentSetting {
    private int id = 1;
    private String sumopodApiKeyEnc;
    private String sumopodWebhookToken;
    private boolean liveMode;
    private BigDecimal dummyPricePerPoint = new BigDecimal("10000.00");
    private int maxQuotaPerMonth = 12;
    private String bankAccountName;
    private String bankAccountNumber;
    private String bankAccountHolder;
    private LocalDateTime updatedAt;

    public PaymentSetting() {}

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getSumopodApiKeyEnc() {
        return sumopodApiKeyEnc;
    }

    public void setSumopodApiKeyEnc(String sumopodApiKeyEnc) {
        this.sumopodApiKeyEnc = sumopodApiKeyEnc;
    }

    public String getSumopodWebhookToken() {
        return sumopodWebhookToken;
    }

    public void setSumopodWebhookToken(String sumopodWebhookToken) {
        this.sumopodWebhookToken = sumopodWebhookToken;
    }

    public boolean isLiveMode() {
        return liveMode;
    }

    public void setLiveMode(boolean liveMode) {
        this.liveMode = liveMode;
    }

    public BigDecimal getDummyPricePerPoint() {
        return dummyPricePerPoint != null ? dummyPricePerPoint : new BigDecimal("10000.00");
    }

    public void setDummyPricePerPoint(BigDecimal dummyPricePerPoint) {
        this.dummyPricePerPoint = dummyPricePerPoint;
    }

    public int getMaxQuotaPerMonth() {
        return maxQuotaPerMonth > 0 ? maxQuotaPerMonth : 12;
    }

    public void setMaxQuotaPerMonth(int maxQuotaPerMonth) {
        this.maxQuotaPerMonth = maxQuotaPerMonth;
    }

    public String getBankAccountName() {
        return bankAccountName;
    }

    public void setBankAccountName(String bankAccountName) {
        this.bankAccountName = bankAccountName;
    }

    public String getBankAccountNumber() {
        return bankAccountNumber;
    }

    public void setBankAccountNumber(String bankAccountNumber) {
        this.bankAccountNumber = bankAccountNumber;
    }

    public String getBankAccountHolder() {
        return bankAccountHolder;
    }

    public void setBankAccountHolder(String bankAccountHolder) {
        this.bankAccountHolder = bankAccountHolder;
    }

    public boolean hasBankAccount() {
        return bankAccountName != null && !bankAccountName.trim().isEmpty()
                && bankAccountNumber != null && !bankAccountNumber.trim().isEmpty();
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public boolean isConfigured() {
        return sumopodApiKeyEnc != null && !sumopodApiKeyEnc.trim().isEmpty();
    }

    public BigDecimal calculatePackagePrice(int points) {
        BigDecimal unit = getDummyPricePerPoint();
        return unit.multiply(BigDecimal.valueOf(points));
    }
}
