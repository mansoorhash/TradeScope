package org.TradeScope.backtester.models;

import java.util.ArrayList;
import java.util.List;

public final class BacktestSession {

    private final int initialWindowSize;
    private final List<List<Candle>> chartData = new ArrayList<>();
    private final List<Integer> playbackPositions = new ArrayList<>();

    public BacktestSession(int initialWindowSize) {
        this.initialWindowSize = initialWindowSize;
    }

    public void clear() {
        chartData.clear();
        playbackPositions.clear();
    }

    public void addChart(List<Candle> candles) {
        chartData.add(List.copyOf(candles));
        playbackPositions.add(Math.min(initialWindowSize, candles.size()));
    }

    public int getChartCount() {
        return chartData.size();
    }

    public boolean hasData(int chartIndex) {
        return chartIndex >= 0
            && chartIndex < chartData.size()
            && playbackPositions.get(chartIndex) > 0
            && !chartData.get(chartIndex).isEmpty();
    }

    public boolean advance(int chartIndex) {
        int position = playbackPositions.get(chartIndex);
        if (position >= chartData.get(chartIndex).size()) {
            return false;
        }
        playbackPositions.set(chartIndex, position + 1);
        return true;
    }

    public double getCurrentPrice(int chartIndex) {
        return getCurrentCandle(chartIndex).getClose();
    }

    public Candle getCurrentCandle(int chartIndex) {
        int position = playbackPositions.get(chartIndex);
        return chartData.get(chartIndex).get(position - 1);
    }

    public List<Candle> getRevealedCandles(int chartIndex) {
        int position = playbackPositions.get(chartIndex);
        return List.copyOf(chartData.get(chartIndex).subList(0, position));
    }
}
