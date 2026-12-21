package org.TradeScope.backtester.chart;

import java.awt.Cursor;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

final class RiskRewardManager {

    private enum EditMode { NONE, STOP, TARGET, ENTRY, WIDTH }

    private final CandlestickChart chart;
    private final List<RiskRewardDrawing> drawings = new ArrayList<>();
    private boolean drawingMode;
    private boolean shortPosition;
    private boolean placing;
    private int quantity = 100;
    private RiskRewardDrawing active;
    private EditMode editMode = EditMode.NONE;
    private Runnable completionCallback;

    RiskRewardManager(CandlestickChart chart) {
        this.chart = chart;
    }

    List<RiskRewardDrawing> getDrawings() {
        return List.copyOf(drawings);
    }

    void setDrawingMode(
        boolean enabled,
        boolean shortPosition,
        Runnable callback
    ) {
        drawingMode = enabled;
        this.shortPosition = shortPosition;
        completionCallback = callback;
        chart.setCursor(Cursor.getPredefinedCursor(
            enabled ? Cursor.CROSSHAIR_CURSOR : Cursor.DEFAULT_CURSOR
        ));
    }

    void cancelDrawingMode() {
        drawingMode = false;
        chart.setCursor(Cursor.getDefaultCursor());
    }

    void clear() {
        drawings.clear();
        chart.repaint();
    }

    boolean mousePressed(MouseEvent event) {
        if (drawingMode) {
            beginPlacement(event);
            return true;
        }
        return beginEdit(event);
    }

    boolean mouseDragged(MouseEvent event) {
        if (placing) {
            updatePlacement(event);
            return true;
        }
        if (editMode != EditMode.NONE) {
            updateEdit(event);
            return true;
        }
        return false;
    }

    boolean mouseReleased(MouseEvent event) {
        if (placing) {
            updatePlacement(event);
            placing = false;
            active = null;
            if (completionCallback != null) {
                completionCallback.run();
            }
            return true;
        }
        if (editMode != EditMode.NONE) {
            editMode = EditMode.NONE;
            active = null;
            chart.repaint();
            return true;
        }
        return false;
    }

    private void beginPlacement(MouseEvent event) {
        double[] bounds = chart.displayedPriceBounds();
        double entryPrice = chart.yToPrice(event.getY(), bounds[0], bounds[1]);
        double distance = Math.max(0.01, Math.abs(entryPrice) * 0.01);
        int endX = Math.min(
            chart.getWidth() - CandlestickChart.RIGHT_PADDING,
            event.getX() + (int) Math.round(chart.candleSpacing() * 5)
        );

        active = new RiskRewardDrawing(
            shortPosition,
            quantity,
            chart.timeAtX(event.getX()),
            chart.timeAtX(endX),
            entryPrice,
            shortPosition ? entryPrice + distance : entryPrice - distance,
            shortPosition ? entryPrice - distance : entryPrice + distance
        );
        drawings.add(active);
        placing = true;
        chart.repaint();
    }

    private void updatePlacement(MouseEvent event) {
        if (active == null) {
            return;
        }
        double pointerPrice = priceAt(event.getY());
        double entryPrice = active.getEntryPrice();
        double distance = Math.max(
            Math.abs(entryPrice) * 0.001,
            Math.abs(pointerPrice - entryPrice)
        );
        active.setTargetPrice(active.isShortPosition()
            ? entryPrice - distance
            : entryPrice + distance);
        active.setStopPrice(active.isShortPosition()
            ? entryPrice + distance
            : entryPrice - distance);
        updateWidth(event.getX());
        chart.repaint();
    }

    private boolean beginEdit(MouseEvent event) {
        double[] bounds = chart.displayedPriceBounds();
        for (int i = drawings.size() - 1; i >= 0; i--) {
            RiskRewardDrawing drawing = drawings.get(i);
            int startX = chart.xForTime(drawing.getStartTime());
            int endX = chart.xForTime(drawing.getEndTime());
            int left = Math.min(startX, endX);
            int right = Math.max(startX, endX);
            int entryY = chart.priceToY(drawing.getEntryPrice(), bounds[0], bounds[1]);
            int stopY = chart.priceToY(drawing.getStopPrice(), bounds[0], bounds[1]);
            int targetY = chart.priceToY(drawing.getTargetPrice(), bounds[0], bounds[1]);

            if (Math.abs(event.getX() - right) <= 6
                && event.getY() >= Math.min(stopY, targetY) - 5
                && event.getY() <= Math.max(stopY, targetY) + 5) {
                editMode = EditMode.WIDTH;
            } else if (insideLine(event, left, right, targetY)) {
                editMode = EditMode.TARGET;
            } else if (insideLine(event, left, right, stopY)) {
                editMode = EditMode.STOP;
            } else if (insideLine(event, left, right, entryY)) {
                editMode = EditMode.ENTRY;
            } else {
                continue;
            }

            active = drawing;
            return true;
        }
        return false;
    }

    private boolean insideLine(MouseEvent event, int left, int right, int lineY) {
        return event.getX() >= left - 5
            && event.getX() <= right + 5
            && Math.abs(event.getY() - lineY) <= 5;
    }

    private void updateEdit(MouseEvent event) {
        if (active == null) {
            return;
        }
        if (editMode == EditMode.WIDTH) {
            updateWidth(event.getX());
            chart.repaint();
            return;
        }

        double price = priceAt(event.getY());
        double entry = active.getEntryPrice();
        double minimumDistance = Math.max(0.0001, Math.abs(entry) * 0.0001);
        switch (editMode) {
            case TARGET -> active.setTargetPrice(active.isShortPosition()
                ? Math.min(entry - minimumDistance, price)
                : Math.max(entry + minimumDistance, price));
            case STOP -> active.setStopPrice(active.isShortPosition()
                ? Math.max(entry + minimumDistance, price)
                : Math.min(entry - minimumDistance, price));
            case ENTRY -> active.moveEntryTo(price);
            default -> { }
        }
        chart.repaint();
    }

    private double priceAt(int y) {
        double[] bounds = chart.displayedPriceBounds();
        return chart.yToPrice(
            Math.clamp(y, CandlestickChart.TOP_PADDING,
                chart.getHeight() - CandlestickChart.BOTTOM_PADDING),
            bounds[0],
            bounds[1]
        );
    }

    private void updateWidth(int pointerX) {
        if (active == null) {
            return;
        }
        int startX = chart.xForTime(active.getStartTime());
        int minimumX = Math.min(
            chart.getWidth() - CandlestickChart.RIGHT_PADDING,
            startX + 10
        );
        int endX = Math.clamp(
            pointerX,
            minimumX,
            chart.getWidth() - CandlestickChart.RIGHT_PADDING
        );
        active.setEndTime(chart.timeAtX(endX));
    }
}
