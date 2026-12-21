package org.TradeScope.backtester.ui;

import org.TradeScope.backtester.chart.ChartPanel;
import org.TradeScope.backtester.models.Candle;

import javax.swing.JPanel;

import java.awt.GridLayout;

import java.util.ArrayList;
import java.util.List;

public class ChartGridPanel extends JPanel {

    private final List<ChartPanel> charts;

    public ChartGridPanel() {

        charts = new ArrayList<>();

        setLayout(
            new GridLayout(
                1,
                1,
                5,
                5
            )
        );

        setChartCount(1);
    }

    public void setChartCount(int count) {

        removeAll();
        charts.clear();

        if (count <= 1) {

            setLayout(
                new GridLayout(
                    1,
                    1,
                    5,
                    5
                )
            );

        } else if (count <= 2) {

            setLayout(
                new GridLayout(
                    1,
                    2,
                    5,
                    5
                )
            );

        } else if (count <= 4) {

            setLayout(
                new GridLayout(
                    2,
                    2,
                    5,
                    5
                )
            );

        } else {

            setLayout(
                new GridLayout(
                    2,
                    3,
                    5,
                    5
                )
            );
        }

        for (int i = 0; i < count; i++) {

            ChartPanel chartPanel =
                    new ChartPanel(i + 1);

            charts.add(chartPanel);

            add(chartPanel);
        }

        revalidate();
        repaint();
    }

    public void setChartData(
            int chartIndex,
            List<Candle> candles,
            int recordedTimeframeMinutes
    ) {

        if (
            chartIndex < 0 ||
                chartIndex >= charts.size()
        ) {
            return;
        }

        charts
            .get(chartIndex)
            .getCandlestickChart()
            .setCandles(candles, recordedTimeframeMinutes);
    }

    public ChartPanel getChart(int index) {

        if (index < 0 || index >= charts.size()) {
            return null;
        }

        return charts.get(index);
    }

    public void beginPriceLineDrawing() {
        for (ChartPanel chart : charts) {
            chart.getCandlestickChart().setLineDrawingMode(
                true,
                this::cancelPriceLineDrawing
            );
        }
    }

    public void beginRiskRewardDrawing(boolean shortPosition) {
        for (ChartPanel chart : charts) {
            chart.getCandlestickChart().setRiskRewardDrawingMode(
                true,
                shortPosition,
                this::cancelPriceLineDrawing
            );
        }
    }

    public void cancelPriceLineDrawing() {
        for (ChartPanel chart : charts) {
            chart.getCandlestickChart().setLineDrawingMode(false, null);
        }
    }

    public void clearDrawings() {
        for (ChartPanel chart : charts) {
            chart.getCandlestickChart().clearDrawings();
        }
    }

}
