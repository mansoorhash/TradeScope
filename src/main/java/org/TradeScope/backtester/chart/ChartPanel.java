package org.TradeScope.backtester.chart;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import java.awt.BorderLayout;

public final class ChartPanel extends JPanel {

    private final CandlestickChart candlestickChart = new CandlestickChart();

    public ChartPanel(int count) {
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createTitledBorder("Chart " + count));
        add(candlestickChart, BorderLayout.CENTER);
    }

    public CandlestickChart getCandlestickChart() {
        return candlestickChart;
    }
}
