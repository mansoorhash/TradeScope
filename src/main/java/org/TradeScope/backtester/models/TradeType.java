package org.TradeScope.backtester.models;

public enum TradeType {
    STOCK("Stock (1x)", false, false),
    LEVERAGED_LONG("Long", true, false),
    LEVERAGED_SHORT("Short", true, true);

    private final String displayName;
    private final boolean leveraged;
    private final boolean shortPosition;

    TradeType(String displayName, boolean leveraged, boolean shortPosition) {
        this.displayName = displayName;
        this.leveraged = leveraged;
        this.shortPosition = shortPosition;
    }

    public boolean isLeveraged() {
        return leveraged;
    }

    public boolean isShortPosition() {
        return shortPosition;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
