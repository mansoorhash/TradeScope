package org.TradeScope.backtester.chart;

import org.TradeScope.backtester.models.Candle;

import javax.swing.JPanel;
import javax.swing.JOptionPane;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class CandlestickChart extends JPanel {

    static final int LEFT_PADDING = 20;
    static final int RIGHT_PADDING = 76;
    static final int TOP_PADDING = 48;
    static final int BOTTOM_PADDING = 48;
    private static final int MAX_VISIBLE_CANDLES = 30;
    private static final int FUTURE_CANDLE_SLOTS = 5;
    private static final double MIN_VISIBLE_PRICE_RATIO = 0.15;

    private List<Candle> sourceCandles = new ArrayList<>();
    private List<Candle> aggregatedCandles = new ArrayList<>();
    private List<Candle> displayedCandles = new ArrayList<>();
    private List<Integer> zoomLevels = List.of(1, 2, 5, 10, 15, 30);
    private final List<NamedPriceLine> namedPriceLines = new ArrayList<>();
    private final RiskRewardManager riskRewards = new RiskRewardManager(this);
    private int sourceTimeframeMinutes = 1;
    private int timeframeMinutes = 1;
    private int hoveredCandleIndex = -1;
    private Point mousePoint;
    private Point dragStart;
    private int dragStartCandleOffset;
    private int candleOffsetFromLatest;
    private double dragStartPricePan;
    private double dragStartPriceRange = 1.0;
    private double pricePan;
    private double priceZoom = 1.0;
    private boolean dragging;
    private boolean lineDrawingMode;
    private boolean lineInteraction;
    private Runnable lineCreatedCallback;

    public CandlestickChart() {
        setBackground(Color.WHITE);
        installMouseControls();
    }

    public void setCandles(List<Candle> candles, int recordedTimeframeMinutes) {
        LocalDateTime previousStart = sourceCandles.isEmpty() ? null : sourceCandles.getFirst().getTime();
        int previousSize = sourceCandles.size();
        sourceCandles = candles == null ? new ArrayList<>() : new ArrayList<>(candles);
        LocalDateTime newStart = sourceCandles.isEmpty() ? null : sourceCandles.getFirst().getTime();
        boolean newSession = sourceCandles.size() < previousSize
            || (previousStart != null && newStart != null && !previousStart.equals(newStart));
        if (newSession) {
            candleOffsetFromLatest = 0;
            pricePan = 0;
            priceZoom = 1.0;
        }
        int safeTimeframe = Math.clamp(recordedTimeframeMinutes, 1, 30);

        if (safeTimeframe != sourceTimeframeMinutes) {
            sourceTimeframeMinutes = safeTimeframe;
            zoomLevels = CandleAggregator.createZoomLevels(sourceTimeframeMinutes);
            timeframeMinutes = sourceTimeframeMinutes;
        }

        rebuildDisplayedCandles();
        hoveredCandleIndex = -1;
        mousePoint = null;
        repaint();
    }

    public void addNamedPriceLine(String name, double price) {
        namedPriceLines.add(new NamedPriceLine(name, price));
        repaint();
    }

    public void clearDrawings() {
        namedPriceLines.clear();
        riskRewards.clear();
        repaint();
    }

    public void setLineDrawingMode(boolean enabled, Runnable callback) {
        lineDrawingMode = enabled;
        riskRewards.cancelDrawingMode();
        lineCreatedCallback = callback;
        setCursor(Cursor.getPredefinedCursor(
            enabled ? Cursor.CROSSHAIR_CURSOR : Cursor.DEFAULT_CURSOR
        ));
    }

    public void setRiskRewardDrawingMode(
        boolean enabled,
        boolean shortPosition,
        Runnable callback
    ) {
        lineDrawingMode = false;
        riskRewards.setDrawingMode(enabled, shortPosition, callback);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            double highestPrice = 0;
            double lowestPrice = 0;
            if (!displayedCandles.isEmpty()) {
                double[] bounds = displayedPriceBounds();
                highestPrice = bounds[0];
                lowestPrice = bounds[1];
            }
            CandlestickPainter.paint(
                this,
                g2,
                displayedCandles,
                timeframeMinutes,
                hoveredCandleIndex,
                mousePoint,
                namedPriceLines,
                riskRewards.getDrawings(),
                highestPrice,
                lowestPrice
            );
        } finally {
            g2.dispose();
        }
    }

    private void installMouseControls() {
        MouseAdapter mouseAdapter = new MouseAdapter() {
            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                if (e.isControlDown()) {
                    zoomPrice(e.getWheelRotation());
                } else {
                    zoom(e.getWheelRotation());
                }
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                if (dragging) {
                    return;
                }
                if (isInsidePlot(e.getX(), e.getY())) {
                    mousePoint = e.getPoint();
                    hoveredCandleIndex = candleIndexAt(e.getX(), e.getY());
                } else {
                    mousePoint = null;
                    hoveredCandleIndex = -1;
                }
                repaint();
            }

            @Override
            public void mousePressed(MouseEvent e) {
                if (!isInsidePlot(e.getX(), e.getY()) || displayedCandles.isEmpty()) {
                    return;
                }

                if (e.isControlDown() && renameLineAt(e.getY())) {
                    lineInteraction = true;
                    return;
                }
                if (lineDrawingMode) {
                    double[] bounds = displayedPriceBounds();
                    double price = yToPrice(e.getY(), bounds[0], bounds[1]);
                    addNamedPriceLine("Line " + (namedPriceLines.size() + 1), price);
                    lineInteraction = true;
                    if (lineCreatedCallback != null) {
                        lineCreatedCallback.run();
                    }
                    return;
                }
                if (riskRewards.mousePressed(e)) {
                    return;
                }

                dragging = true;
                dragStart = e.getPoint();
                dragStartCandleOffset = candleOffsetFromLatest;
                dragStartPricePan = pricePan;
                double[] bounds = displayedPriceBounds();
                dragStartPriceRange = Math.max(0.000001, bounds[0] - bounds[1]);
                hoveredCandleIndex = -1;
                mousePoint = null;
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (riskRewards.mouseDragged(e)) {
                    return;
                }
                if (lineInteraction || !dragging || dragStart == null) {
                    return;
                }

                int horizontalPixels = e.getX() - dragStart.x;
                int candleDelta = (int) Math.round(horizontalPixels / Math.max(1.0, candleSpacing()));
                int maxOffset = Math.max(0, aggregatedCandles.size() - MAX_VISIBLE_CANDLES);
                candleOffsetFromLatest = Math.clamp(
                    dragStartCandleOffset + candleDelta, 0, maxOffset
                );

                int verticalPixels = e.getY() - dragStart.y;
                pricePan = dragStartPricePan
                    + ((double) verticalPixels / Math.max(1, chartHeight())) * dragStartPriceRange;
                rebuildDisplayedCandles();
                repaint();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (riskRewards.mouseReleased(e)) {
                    return;
                }
                if (lineInteraction) {
                    lineInteraction = false;
                    repaint();
                    return;
                }
                dragging = false;
                dragStart = null;
                if (isInsidePlot(e.getX(), e.getY())) {
                    mousePoint = e.getPoint();
                    hoveredCandleIndex = candleIndexAt(e.getX(), e.getY());
                }
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hoveredCandleIndex = -1;
                mousePoint = null;
                repaint();
            }
        };

        addMouseWheelListener(mouseAdapter);
        addMouseMotionListener(mouseAdapter);
        addMouseListener(mouseAdapter);
    }

    private void zoom(int wheelRotation) {
        if (wheelRotation == 0 || zoomLevels.size() <= 1) {
            return;
        }

        int currentIndex = Math.max(0, zoomLevels.indexOf(timeframeMinutes));
        int nextIndex = wheelRotation < 0
            ? Math.max(0, currentIndex - 1)
            : Math.min(zoomLevels.size() - 1, currentIndex + 1);

        if (nextIndex == currentIndex) {
            return;
        }

        timeframeMinutes = zoomLevels.get(nextIndex);
        hoveredCandleIndex = -1;
        mousePoint = null;
        candleOffsetFromLatest = 0;
        pricePan = 0;
        priceZoom = 1.0;
        rebuildDisplayedCandles();
        repaint();
    }

    private void zoomPrice(int wheelRotation) {
        if (wheelRotation == 0 || displayedCandles.isEmpty()) {
            return;
        }
        double factor = wheelRotation < 0 ? 0.85 : 1.15;
        priceZoom = Math.clamp(priceZoom * factor, 0.25, 4.0);
        clampPricePan();
        repaint();
    }

    private void rebuildDisplayedCandles() {
        aggregatedCandles = CandleAggregator.aggregate(
            sourceCandles,
            timeframeMinutes,
            sourceTimeframeMinutes
        );
        int maxOffset = Math.max(0, aggregatedCandles.size() - MAX_VISIBLE_CANDLES);
        candleOffsetFromLatest = Math.clamp(candleOffsetFromLatest, 0, maxOffset);
        int toIndex = aggregatedCandles.size() - candleOffsetFromLatest;
        int fromIndex = Math.max(0, toIndex - MAX_VISIBLE_CANDLES);
        displayedCandles = new ArrayList<>(aggregatedCandles.subList(fromIndex, toIndex));
        clampPricePan();
    }

    private void clampPricePan() {
        if (displayedCandles.isEmpty()) {
            pricePan = 0;
            return;
        }

        double candleRange = findHighestPrice(displayedCandles) - findLowestPrice(displayedCandles);
        double[] baseBounds = unpannedPriceBounds();
        double displayedHalfRange = (baseBounds[0] - baseBounds[1]) * priceZoom / 2.0;
        double maximumPan = Math.max(
            0.01,
            candleRange / 2.0 + displayedHalfRange - candleRange * MIN_VISIBLE_PRICE_RATIO
        );
        pricePan = Math.clamp(pricePan, -maximumPan, maximumPan);
    }

    private int candleIndexAt(int x, int y) {
        if (displayedCandles.isEmpty() || !isInsidePlot(x, y)) {
            return -1;
        }

        int index = (int) ((x - LEFT_PADDING) / candleSpacing());
        if (index < 0 || index >= displayedCandles.size()) {
            return -1;
        }

        double[] bounds = displayedPriceBounds();
        double highestPrice = bounds[0];
        double lowestPrice = bounds[1];

        Candle candle = displayedCandles.get(index);
        int centerX = candleCenterX(index);
        int candleWidth = Math.max(3, (int) Math.min(16, candleSpacing() * 0.62));
        int bodyLeft = centerX - candleWidth / 2;
        int bodyRight = bodyLeft + candleWidth;
        int highY = priceToY(candle.getHigh(), highestPrice, lowestPrice);
        int lowY = priceToY(candle.getLow(), highestPrice, lowestPrice);
        int openY = priceToY(candle.getOpen(), highestPrice, lowestPrice);
        int closeY = priceToY(candle.getClose(), highestPrice, lowestPrice);
        int bodyTop = Math.min(openY, closeY);
        int bodyBottom = bodyTop + Math.max(2, Math.abs(closeY - openY));

        boolean overBody = x >= bodyLeft - 1 && x <= bodyRight + 1
            && y >= bodyTop - 1 && y <= bodyBottom + 1;
        boolean overWick = Math.abs(x - centerX) <= 3
            && y >= highY - 2 && y <= lowY + 2;

        return overBody || overWick ? index : -1;
    }

    private double[] unpannedPriceBounds() {
        if (displayedCandles.isEmpty()) {
            return new double[]{1.0, 0.0};
        }
        double highestPrice = findHighestPrice(displayedCandles);
        double lowestPrice = findLowestPrice(displayedCandles);
        for (NamedPriceLine line : namedPriceLines) {
            highestPrice = Math.max(highestPrice, line.price());
            lowestPrice = Math.min(lowestPrice, line.price());
        }
        for (RiskRewardDrawing drawing : riskRewards.getDrawings()) {
            highestPrice = Math.max(highestPrice,
                Math.max(drawing.getStopPrice(), drawing.getTargetPrice()));
            lowestPrice = Math.min(lowestPrice,
                Math.min(drawing.getStopPrice(), drawing.getTargetPrice()));
        }
        double margin = Math.max((highestPrice - lowestPrice) * 0.06, 0.01);
        return new double[]{highestPrice + margin, lowestPrice - margin};
    }

    double[] displayedPriceBounds() {
        double[] bounds = unpannedPriceBounds();
        double midpoint = (bounds[0] + bounds[1]) / 2.0;
        double halfRange = (bounds[0] - bounds[1]) * priceZoom / 2.0;
        return new double[]{midpoint + halfRange + pricePan, midpoint - halfRange + pricePan};
    }

    private boolean isInsidePlot(int x, int y) {
        return x >= LEFT_PADDING && x <= getWidth() - RIGHT_PADDING
            && y >= TOP_PADDING && y <= getHeight() - BOTTOM_PADDING;
    }

    private boolean renameLineAt(int mouseY) {
        if (namedPriceLines.isEmpty()) {
            return false;
        }
        double[] bounds = displayedPriceBounds();
        for (int i = namedPriceLines.size() - 1; i >= 0; i--) {
            NamedPriceLine line = namedPriceLines.get(i);
            int lineY = priceToY(line.price(), bounds[0], bounds[1]);
            if (Math.abs(mouseY - lineY) > 5) {
                continue;
            }

            String name = JOptionPane.showInputDialog(
                this,
                "Line name:",
                line.name()
            );
            if (name != null && !name.isBlank()) {
                namedPriceLines.set(i, new NamedPriceLine(name.trim(), line.price()));
                repaint();
            }
            return true;
        }
        return false;
    }

    LocalDateTime timeAtX(int x) {
        if (displayedCandles.size() == 1) {
            return displayedCandles.getFirst().getTime();
        }

        double candlePosition = (x - LEFT_PADDING) / candleSpacing() - 0.5;
        if (candlePosition <= 0) {
            long seconds = Math.round(candlePosition * timeframeMinutes * 60.0);
            return displayedCandles.getFirst().getTime().plusSeconds(seconds);
        }

        int lastIndex = displayedCandles.size() - 1;
        if (candlePosition >= lastIndex) {
            long seconds = Math.round((candlePosition - lastIndex) * timeframeMinutes * 60.0);
            return displayedCandles.getLast().getTime().plusSeconds(seconds);
        }

        int leftIndex = (int) Math.floor(candlePosition);
        double fraction = candlePosition - leftIndex;
        LocalDateTime leftTime = displayedCandles.get(leftIndex).getTime();
        LocalDateTime rightTime = displayedCandles.get(leftIndex + 1).getTime();
        long intervalSeconds = Duration.between(leftTime, rightTime).toSeconds();
        return leftTime.plusSeconds(Math.round(intervalSeconds * fraction));
    }

    int xForTime(LocalDateTime time) {
        if (displayedCandles.isEmpty() || time.isBefore(displayedCandles.getFirst().getTime())) {
            return LEFT_PADDING;
        }
        for (int i = 0; i < displayedCandles.size() - 1; i++) {
            LocalDateTime left = displayedCandles.get(i).getTime();
            LocalDateTime right = displayedCandles.get(i + 1).getTime();
            if (!time.isAfter(right)) {
                long totalSeconds = Math.max(1, Duration.between(left, right).toSeconds());
                double fraction = (double) Duration.between(left, time).toSeconds() / totalSeconds;
                return candleCenterX(i) + (int) Math.round(fraction * candleSpacing());
            }
        }
        int lastIndex = displayedCandles.size() - 1;
        long secondsAfterLast = Duration.between(
            displayedCandles.getLast().getTime(),
            time
        ).toSeconds();
        double intervals = (double) secondsAfterLast / (timeframeMinutes * 60.0);
        return Math.min(
            getWidth() - RIGHT_PADDING,
            candleCenterX(lastIndex) + (int) Math.round(intervals * candleSpacing())
        );
    }

    int candleCenterX(int index) {
        return LEFT_PADDING + (int) ((index + 0.5) * candleSpacing());
    }

    double candleSpacing() {
        return (double) chartWidth()
            / Math.max(1, displayedCandles.size() + FUTURE_CANDLE_SLOTS);
    }

    int chartWidth() {
        return Math.max(1, getWidth() - LEFT_PADDING - RIGHT_PADDING);
    }

    int chartHeight() {
        return Math.max(1, getHeight() - TOP_PADDING - BOTTOM_PADDING);
    }

    int priceToY(double price, double highestPrice, double lowestPrice) {
        double priceRange = highestPrice - lowestPrice;
        if (priceRange == 0) {
            return TOP_PADDING + chartHeight() / 2;
        }
        double percentage = (price - lowestPrice) / priceRange;
        return TOP_PADDING + chartHeight() - (int) (percentage * chartHeight());
    }

    double yToPrice(int y, double highestPrice, double lowestPrice) {
        double percentageFromTop = (double) (y - TOP_PADDING) / chartHeight();
        return highestPrice - percentageFromTop * (highestPrice - lowestPrice);
    }

    private double findHighestPrice(List<Candle> candles) {
        double highest = -Double.MAX_VALUE;
        for (Candle candle : candles) {
            highest = Math.max(highest, candle.getHigh());
        }
        return highest;
    }

    private double findLowestPrice(List<Candle> candles) {
        double lowest = Double.MAX_VALUE;
        for (Candle candle : candles) {
            lowest = Math.min(lowest, candle.getLow());
        }
        return lowest;
    }

}
