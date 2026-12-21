package org.TradeScope.backtester.models;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.time.LocalDateTime;

public final class BacktestPortfolio {

    private final List<ChartAccount> chartAccounts = new ArrayList<>();
    private int nextPositionId = 1;

    public BacktestPortfolio(int chartCount) {
        reset(chartCount);
    }

    public void reset(int chartCount) {
        chartAccounts.clear();
        nextPositionId = 1;
        resize(chartCount);
    }

    public void resize(int chartCount) {
        while (chartAccounts.size() > chartCount) {
            chartAccounts.removeLast();
        }
        while (chartAccounts.size() < chartCount) {
            chartAccounts.add(new ChartAccount());
        }
    }

    public int getChartCount() {
        return chartAccounts.size();
    }

    public void open(
        int chartIndex,
        TradeType type,
        int quantity,
        int leverage,
        double entryPrice,
        LocalDateTime entryTime,
        double stopLossPercent,
        double takeProfitPercent
    ) {
        Position position = new Position(
            nextPositionId++,
            chartIndex,
            type.isShortPosition(),
            quantity,
            leverage,
            entryPrice,
            entryTime,
            stopLossPercent,
            takeProfitPercent
        );
        chartAccounts.get(chartIndex).positions.add(position);
    }

    public Optional<Position> findPosition(int positionId) {
        return getOpenPositions().stream()
            .filter(position -> position.getId() == positionId)
            .findFirst();
    }

    public void close(int positionId, double exitPrice) {
        for (ChartAccount account : chartAccounts) {
            for (int i = 0; i < account.positions.size(); i++) {
                Position position = account.positions.get(i);
                if (position.getId() != positionId) {
                    continue;
                }

                double realizedPnl = position.getUnrealizedPnl(exitPrice);
                account.realizedPnl += realizedPnl;
                account.positions.remove(i);
                return;
            }
        }
    }

    public List<TriggeredExit> processRiskTriggers(int chartIndex, Candle candle) {
        ChartAccount account = chartAccounts.get(chartIndex);
        List<TriggeredExit> exits = new ArrayList<>();
        Iterator<Position> iterator = account.positions.iterator();

        while (iterator.hasNext()) {
            Position position = iterator.next();
            ExitReason reason;
            double exitPrice;
            if (position.isLiquidatedBy(candle)) {
                reason = ExitReason.LIQUIDATION;
                exitPrice = position.getLiquidationPrice();
            } else if (position.isStopLossTriggeredBy(candle)) {
                reason = ExitReason.STOP_LOSS;
                exitPrice = position.getStopLossPrice();
            } else if (position.isTakeProfitTriggeredBy(candle)) {
                reason = ExitReason.TAKE_PROFIT;
                exitPrice = position.getTakeProfitPrice();
            } else {
                continue;
            }

            double realizedPnl = position.getUnrealizedPnl(exitPrice);
            account.realizedPnl += realizedPnl;
            iterator.remove();
            exits.add(new TriggeredExit(position, exitPrice, realizedPnl, reason));
        }
        return exits;
    }

    public List<Position> getOpenPositions() {
        List<Position> positions = new ArrayList<>();
        for (ChartAccount account : chartAccounts) {
            positions.addAll(account.positions);
        }
        return List.copyOf(positions);
    }

    public double getChartPnl(int chartIndex, double currentPrice) {
        ChartAccount account = chartAccounts.get(chartIndex);
        double pnl = account.realizedPnl;
        for (Position position : account.positions) {
            pnl += position.getUnrealizedPnl(currentPrice);
        }
        return pnl;
    }

    public double getRealizedPnl(int chartIndex) {
        return chartAccounts.get(chartIndex).realizedPnl;
    }

    public double getUsedMargin() {
        return getOpenPositions().stream()
            .mapToDouble(Position::getRequiredMargin)
            .sum();
    }

    private static final class ChartAccount {
        private final List<Position> positions = new ArrayList<>();
        private double realizedPnl;
    }

    public enum ExitReason { LIQUIDATION, STOP_LOSS, TAKE_PROFIT }
    public record TriggeredExit(
        Position position,
        double price,
        double realizedPnl,
        ExitReason reason
    ) { }
}
