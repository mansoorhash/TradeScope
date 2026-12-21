package org.TradeScope.backtester;

import org.TradeScope.backtester.models.BacktestPortfolio;
import org.TradeScope.backtester.models.BacktestSession;
import org.TradeScope.backtester.models.Candle;
import org.TradeScope.backtester.models.Position;
import org.TradeScope.backtester.models.TradeType;
import org.TradeScope.backtester.ui.ControlPanel;
import org.TradeScope.backtester.ui.PnLSummaryPanel;
import org.TradeScope.backtester.ui.PositionView;

import javax.swing.JOptionPane;
import javax.swing.Timer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

final class TradingController {

    private static final double STARTING_ACCOUNT_VALUE = 100_000.0;

    private final ControlPanel controls;
    private final PnLSummaryPanel pnlSummary;
    private final BacktestSession session;
    private final BacktestPortfolio portfolio;
    private final Supplier<Timer> timerSupplier;

    TradingController(
        ControlPanel controls,
        PnLSummaryPanel pnlSummary,
        BacktestSession session,
        Supplier<Timer> timerSupplier
    ) {
        this.controls = controls;
        this.pnlSummary = pnlSummary;
        this.session = session;
        this.timerSupplier = timerSupplier;
        this.portfolio = new BacktestPortfolio(controls.getChartCount());
        installListeners();
        reset(controls.getChartCount());
    }

    void reset(int chartCount) {
        portfolio.reset(chartCount);
        controls.clearTradeMarketPrices();
        updateSummary();
    }

    void resize(int chartCount) {
        portfolio.resize(chartCount);
        updateSummary();
    }

    void updateSummary() {
        double totalPnl = 0;
        for (int chartIndex = 0; chartIndex < portfolio.getChartCount(); chartIndex++) {
            double chartPnl = getChartPnl(chartIndex);
            pnlSummary.setChartPnL(chartIndex, chartPnl);
            totalPnl += chartPnl;
        }
        pnlSummary.updateTotal(totalPnl);
        controls.setAvailableBuyingPower(getAvailableBuyingPower());
        controls.setPositions(createPositionViews());
    }

    void processRiskTriggers() {
        List<String> triggeredExits = new ArrayList<>();
        for (int chartIndex = 0; chartIndex < portfolio.getChartCount(); chartIndex++) {
            if (!session.hasData(chartIndex)) {
                continue;
            }

            Candle candle = session.getCurrentCandle(chartIndex);
            for (BacktestPortfolio.TriggeredExit exit : portfolio.processRiskTriggers(chartIndex, candle)) {
                String reason = switch (exit.reason()) {
                    case LIQUIDATION -> "liquidated";
                    case STOP_LOSS -> "closed by stop loss";
                    case TAKE_PROFIT -> "closed by take profit";
                };
                triggeredExits.add(
                    "Chart " + (chartIndex + 1) + " position " + reason + " at "
                        + formatMoney(exit.price())
                );
            }
        }

        if (!triggeredExits.isEmpty()) {
            showMessageWhilePlaybackPaused(String.join("\n", triggeredExits));
        }
    }

    private void installListeners() {
        controls.addBuyListener(event -> openPosition(
            Integer.parseInt(event.getActionCommand())
        ));
        controls.addPositionSellListener(event -> closePosition(
            Integer.parseInt(event.getActionCommand())
        ));
        controls.addPositionFlipListener(event -> flipPosition(
            Integer.parseInt(event.getActionCommand())
        ));
    }

    private void openPosition(int chartIndex) {
        if (!session.hasData(chartIndex)) {
            showTradeError("Generate data for Chart " + (chartIndex + 1) + " before placing a trade.");
            return;
        }

        TradeType type = controls.getTradeType(chartIndex);
        int quantity = controls.getTradeQuantity(chartIndex);
        int leverage = controls.getTradeLeverage(chartIndex);
        double stopLossPercent = controls.getStopLossPercent(chartIndex);
        double takeProfitPercent = controls.getTakeProfitPercent(chartIndex);
        double price = session.getCurrentPrice(chartIndex);

        if (type == null) {
            return;
        }
        if (quantity <= 0) {
            showTradeError("Enter a valid number of shares before placing the trade.");
            return;
        }

        double requiredMargin = price * quantity / leverage;
        double availableBuyingPower = getAvailableBuyingPower();
        if (requiredMargin > availableBuyingPower + 0.000001) {
            showTradeError(String.format(
                "This trade requires $%,.2f, but only $%,.2f of buying power is available.",
                requiredMargin,
                Math.max(0, availableBuyingPower)
            ));
            return;
        }

        portfolio.open(
            chartIndex,
            type,
            quantity,
            leverage,
            price,
            session.getCurrentCandle(chartIndex).getTime(),
            stopLossPercent,
            takeProfitPercent
        );
        updateSummary();
    }

    private void closePosition(int positionId) {
        portfolio.findPosition(positionId).ifPresent(position -> {
            portfolio.close(positionId, session.getCurrentPrice(position.getChartIndex()));
            updateSummary();
        });
    }

    private void flipPosition(int positionId) {
        Position position = portfolio.findPosition(positionId).orElse(null);
        if (position == null) {
            return;
        }

        double currentPrice = session.getCurrentPrice(position.getChartIndex());
        double pnlToRealize = position.getUnrealizedPnl(currentPrice);
        TradeType flippedType = position.isShortPosition()
            ? TradeType.LEVERAGED_LONG
            : TradeType.LEVERAGED_SHORT;
        int flippedLeverage = Math.max(2, position.getLeverage());
        double requiredMargin = currentPrice * position.getQuantity() / flippedLeverage;
        double availableAfterClose = STARTING_ACCOUNT_VALUE
            + getTotalRealizedPnl()
            + pnlToRealize
            - (portfolio.getUsedMargin() - position.getRequiredMargin());

        if (requiredMargin > availableAfterClose + 0.000001) {
            showTradeError(String.format(
                "The flipped position requires $%,.2f, but only $%,.2f would be available.",
                requiredMargin,
                Math.max(0, availableAfterClose)
            ));
            return;
        }

        String realizedText = pnlToRealize < 0
            ? "Loss on the previous position to realize: " + formatMoney(pnlToRealize)
            : "P&L on the previous position to realize: " + formatMoney(pnlToRealize);
        String newSide = position.isShortPosition() ? "LONG" : "SHORT";
        int choice = confirmWhilePlaybackPaused(
            realizedText + "\n\nFlip to " + newSide + " " + flippedLeverage
                + "x at " + formatMoney(currentPrice) + "?"
        );
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }

        portfolio.close(positionId, currentPrice);
        portfolio.open(
            position.getChartIndex(),
            flippedType,
            position.getQuantity(),
            flippedLeverage,
            currentPrice,
            session.getCurrentCandle(position.getChartIndex()).getTime(),
            position.getStopLossPercent(),
            position.getTakeProfitPercent()
        );
        updateSummary();
    }

    private double getChartPnl(int chartIndex) {
        return session.hasData(chartIndex)
            ? portfolio.getChartPnl(chartIndex, session.getCurrentPrice(chartIndex))
            : portfolio.getRealizedPnl(chartIndex);
    }

    private double getTotalPnl() {
        double total = 0;
        for (int chartIndex = 0; chartIndex < portfolio.getChartCount(); chartIndex++) {
            total += getChartPnl(chartIndex);
        }
        return total;
    }

    private double getTotalRealizedPnl() {
        double total = 0;
        for (int chartIndex = 0; chartIndex < portfolio.getChartCount(); chartIndex++) {
            total += portfolio.getRealizedPnl(chartIndex);
        }
        return total;
    }

    private double getAvailableBuyingPower() {
        return STARTING_ACCOUNT_VALUE + getTotalRealizedPnl() - portfolio.getUsedMargin();
    }

    private List<PositionView> createPositionViews() {
        List<PositionView> views = new ArrayList<>();
        for (Position position : portfolio.getOpenPositions()) {
            double currentPrice = session.hasData(position.getChartIndex())
                ? session.getCurrentPrice(position.getChartIndex())
                : position.getEntryPrice();
            String side = position.isShortPosition() ? "SHORT" : "LONG";
            String description = String.format(
                "<html>C%d %s %,d | %dx @ $%,.2f<br>SL %.1f%% $%,.2f | TP %.1f%% $%,.2f<br>Liq: %s</html>",
                position.getChartIndex() + 1,
                side,
                position.getQuantity(),
                position.getLeverage(),
                position.getEntryPrice(),
                position.getStopLossPercent(),
                position.getStopLossPrice(),
                position.getTakeProfitPercent(),
                position.getTakeProfitPrice(),
                position.getLeverage() > 1
                    ? formatMoney(position.getLiquidationPrice())
                    : "N/A"
            );
            views.add(new PositionView(
                position.getId(),
                description,
                position.getUnrealizedPnl(currentPrice)
            ));
        }
        return views;
    }

    private int confirmWhilePlaybackPaused(String message) {
        Timer timer = pausePlayback();
        try {
            return JOptionPane.showConfirmDialog(
                controls,
                message,
                "Confirm Position Flip",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
            );
        } finally {
            resumePlayback(timer);
        }
    }

    private void showMessageWhilePlaybackPaused(String message) {
        Timer timer = pausePlayback();
        try {
            JOptionPane.showMessageDialog(
                controls,
                message,
                "Position Closed",
                JOptionPane.WARNING_MESSAGE
            );
        } finally {
            resumePlayback(timer);
        }
    }

    private Timer pausePlayback() {
        Timer timer = timerSupplier.get();
        if (timer != null && timer.isRunning()) {
            timer.stop();
            return timer;
        }
        return null;
    }

    private void resumePlayback(Timer timer) {
        if (timer != null) {
            timer.start();
        }
    }

    private void showTradeError(String message) {
        JOptionPane.showMessageDialog(
            controls,
            message,
            "Trade Not Placed",
            JOptionPane.WARNING_MESSAGE
        );
    }

    private String formatMoney(double amount) {
        String sign = amount < 0 ? "-$" : "$";
        return sign + String.format(Locale.US, "%,.2f", Math.abs(amount));
    }
}
