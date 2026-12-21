package org.TradeScope.backtester.chart;

import java.time.LocalDateTime;

final class RiskRewardDrawing {

    private final boolean shortPosition;
    private final int quantity;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private double entryPrice;
    private double stopPrice;
    private double targetPrice;

    RiskRewardDrawing(
        boolean shortPosition,
        int quantity,
        LocalDateTime startTime,
        LocalDateTime endTime,
        double entryPrice,
        double stopPrice,
        double targetPrice
    ) {
        this.shortPosition = shortPosition;
        this.quantity = quantity;
        this.startTime = startTime;
        this.endTime = endTime;
        this.entryPrice = entryPrice;
        this.stopPrice = stopPrice;
        this.targetPrice = targetPrice;
    }

    boolean isShortPosition() { return shortPosition; }
    int getQuantity() { return quantity; }
    LocalDateTime getStartTime() { return startTime; }
    LocalDateTime getEndTime() { return endTime; }
    double getEntryPrice() { return entryPrice; }
    double getStopPrice() { return stopPrice; }
    double getTargetPrice() { return targetPrice; }

    void setEndTime(LocalDateTime endTime) { this.endTime = endTime; }
    void setStopPrice(double stopPrice) { this.stopPrice = stopPrice; }
    void setTargetPrice(double targetPrice) { this.targetPrice = targetPrice; }

    void moveEntryTo(double newEntryPrice) {
        double difference = newEntryPrice - entryPrice;
        entryPrice = newEntryPrice;
        stopPrice += difference;
        targetPrice += difference;
    }

    double getStopPercent() {
        return Math.abs(stopPrice - entryPrice) / entryPrice * 100.0;
    }

    double getTargetPercent() {
        return Math.abs(targetPrice - entryPrice) / entryPrice * 100.0;
    }

    double getStopValue() {
        return Math.abs(stopPrice - entryPrice) * quantity;
    }

    double getTargetValue() {
        return Math.abs(targetPrice - entryPrice) * quantity;
    }
}
