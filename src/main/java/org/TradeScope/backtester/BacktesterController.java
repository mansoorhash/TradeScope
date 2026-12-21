package org.TradeScope.backtester;

import markets.alpaca.client.openapi.data.model.StockBar;
import org.TradeScope.api.Stocks;
import org.TradeScope.backtester.models.BacktestSession;
import org.TradeScope.backtester.models.Candle;
import org.TradeScope.backtester.ui.ChartGridPanel;
import org.TradeScope.backtester.ui.ControlPanel;
import org.TradeScope.backtester.ui.PnLSummaryPanel;

import javax.swing.JOptionPane;
import javax.swing.Timer;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class BacktesterController {

    private static final int INITIAL_WINDOW_SIZE = 30;
    private static final int PLAYBACK_DELAY_MILLISECONDS = 500;

    private final ControlPanel controls;
    private final ChartGridPanel chartGrid;
    private final Stocks stocks = new Stocks();
    private final BacktestSession session = new BacktestSession(INITIAL_WINDOW_SIZE);
    private final TradingController trading;

    private Timer playbackTimer;

    public BacktesterController(
        ControlPanel controls,
        ChartGridPanel chartGrid,
        PnLSummaryPanel pnlSummary
    ) {
        this.controls = controls;
        this.chartGrid = chartGrid;
        this.trading = new TradingController(
            controls,
            pnlSummary,
            session,
            () -> playbackTimer
        );
        installListeners(pnlSummary);
    }

    private void installListeners(PnLSummaryPanel pnlSummary) {
        controls.addChartCountListener(event -> {
            int chartCount = controls.getChartCount();
            chartGrid.setChartCount(chartCount);
            controls.setTradeChartCount(chartCount);
            pnlSummary.setChartCount(chartCount);
            trading.resize(chartCount);
            restoreChartData();
            updateFillButton();
        });
        controls.addFillMissingListener(event -> fillMissingData());
        controls.addGenerateDataListener(event -> generateData());
        controls.addRunListener(event -> runBacktest());
        controls.addStopListener(event -> stopBacktest());
    }

    private void generateData() {
        int chartCount = controls.getChartCount();
        Map<LocalDate, List<StockBar>> randomDays = stocks.getRandomDays(
            controls.getSelectedStock(),
            chartCount
        );

        session.clear();
        for (List<StockBar> bars : randomDays.values()) {
            session.addChart(convertBarsToCandles(bars));
            showCurrentWindow(session.getChartCount() - 1);
        }

        updateFillButton();
        trading.updateSummary();
    }

    private void fillMissingData() {
        int missingCount = controls.getChartCount() - session.getChartCount();
        if (missingCount <= 0) {
            return;
        }

        Map<LocalDate, List<StockBar>> newDays = stocks.getRandomDays(
            controls.getSelectedStock(),
            missingCount
        );
        for (List<StockBar> bars : newDays.values()) {
            session.addChart(convertBarsToCandles(bars));
        }

        restoreChartData();
        updateFillButton();
    }

    private void runBacktest() {
        if (session.getChartCount() == 0) {
            JOptionPane.showMessageDialog(
                controls,
                "Please generate data before running the backtest.",
                "Data Not Generated",
                JOptionPane.ERROR_MESSAGE
            );
            return;
        }
        if (playbackTimer != null && playbackTimer.isRunning()) {
            return;
        }

        playbackTimer = new Timer(
            PLAYBACK_DELAY_MILLISECONDS,
            event -> advanceBacktest()
        );
        controls.setRunButtonEnabled(false);
        controls.setStopButtonEnabled(true);
        controls.setChartSettingsEnabled(false);
        playbackTimer.start();
    }

    private void advanceBacktest() {
        boolean anyChartAdvanced = false;
        for (int chartIndex = 0; chartIndex < session.getChartCount(); chartIndex++) {
            if (session.advance(chartIndex)) {
                showCurrentWindow(chartIndex);
                anyChartAdvanced = true;
            }
        }

        trading.processRiskTriggers();
        trading.updateSummary();
        if (!anyChartAdvanced) {
            finishPlayback();
        }
    }

    private void stopBacktest() {
        if (playbackTimer != null) {
            playbackTimer.stop();
        }
        finishPlayback();
    }

    private void finishPlayback() {
        if (playbackTimer != null) {
            playbackTimer.stop();
        }
        controls.setStopButtonEnabled(false);
        controls.setRunButtonEnabled(true);
        controls.setChartSettingsEnabled(true);
        updateFillButton();
    }

    private void restoreChartData() {
        int chartsToRestore = Math.min(
            controls.getChartCount(),
            session.getChartCount()
        );
        for (int chartIndex = 0; chartIndex < chartsToRestore; chartIndex++) {
            showCurrentWindow(chartIndex);
        }
    }

    private void showCurrentWindow(int chartIndex) {
        chartGrid.setChartData(
            chartIndex,
            session.getRevealedCandles(chartIndex),
            Stocks.BAR_TIMEFRAME_MINUTES
        );
        controls.setTradeMarketPrice(chartIndex, session.getCurrentPrice(chartIndex));
    }

    private void updateFillButton() {
        boolean missingCharts = session.getChartCount() > 0
            && controls.getChartCount() > session.getChartCount();
        controls.setFillMissingEnabled(missingCharts);
    }

    private List<Candle> convertBarsToCandles(List<StockBar> bars) {
        List<Candle> candles = new ArrayList<>(bars.size());
        for (StockBar bar : bars) {
            candles.add(new Candle(
                bar.getT().toLocalDateTime(),
                bar.getO().doubleValue(),
                bar.getH().doubleValue(),
                bar.getL().doubleValue(),
                bar.getC().doubleValue(),
                bar.getV().longValue()
            ));
        }
        return candles;
    }
}
