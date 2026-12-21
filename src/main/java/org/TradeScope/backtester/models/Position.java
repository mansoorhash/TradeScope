package org.TradeScope.backtester.models;

import java.time.LocalDateTime;

public final class Position {

    private final int id;
    private final int chartIndex;
    private final boolean shortPosition;
    private final int quantity;
    private final int leverage;
    private final double entryPrice;
    private final LocalDateTime entryTime;
    private final double stopLossPercent;
    private final double takeProfitPercent;

    public Position(
        int id,
        int chartIndex,
        boolean shortPosition,
        int quantity,
        int leverage,
        double entryPrice,
        LocalDateTime entryTime,
        double stopLossPercent,
        double takeProfitPercent
    ) {
        this.id = id;
        this.chartIndex = chartIndex;
        this.shortPosition = shortPosition;
        this.quantity = quantity;
        this.leverage = leverage;
        this.entryPrice = entryPrice;
        this.entryTime = entryTime;
        this.stopLossPercent = stopLossPercent;
        this.takeProfitPercent = takeProfitPercent;
    }

    public int getId() { return id; }
    public int getChartIndex() { return chartIndex; }
    public boolean isShortPosition() { return shortPosition; }
    public int getQuantity() { return quantity; }
    public int getLeverage() { return leverage; }
    public double getEntryPrice() { return entryPrice; }
    public LocalDateTime getEntryTime() { return entryTime; }
    public double getStopLossPercent() { return stopLossPercent; }
    public double getTakeProfitPercent() { return takeProfitPercent; }

    public double getRequiredMargin() {
        return entryPrice * quantity / leverage;
    }

    public double getUnrealizedPnl(double currentPrice) {
        double priceChange = shortPosition
            ? entryPrice - currentPrice
            : currentPrice - entryPrice;
        return priceChange * quantity;
    }

    public double getLiquidationPrice() {
        return shortPosition
            ? entryPrice * (1.0 + 1.0 / leverage)
            : entryPrice * (1.0 - 1.0 / leverage);
    }

    public double getStopLossPrice() {
        double adjustment = stopLossPercent / 100.0;
        return shortPosition
            ? entryPrice * (1.0 + adjustment)
            : entryPrice * (1.0 - adjustment);
    }

    public double getTakeProfitPrice() {
        double adjustment = takeProfitPercent / 100.0;
        return shortPosition
            ? entryPrice * (1.0 - adjustment)
            : entryPrice * (1.0 + adjustment);
    }

    public boolean isLiquidatedBy(Candle candle) {
        if (leverage <= 1) {
            return false;
        }
        return shortPosition
            ? candle.getHigh() >= getLiquidationPrice()
            : candle.getLow() <= getLiquidationPrice();
    }

    public boolean isStopLossTriggeredBy(Candle candle) {
        return shortPosition
            ? candle.getHigh() >= getStopLossPrice()
            : candle.getLow() <= getStopLossPrice();
    }

    public boolean isTakeProfitTriggeredBy(Candle candle) {
        return shortPosition
            ? candle.getLow() <= getTakeProfitPrice()
            : candle.getHigh() >= getTakeProfitPrice();
    }
}
