package org.TradeScope.backtester.chart;

import org.TradeScope.backtester.models.Candle;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Shape;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

final class CandlestickPainter {

    private static final Color BULLISH = new Color(22, 153, 98);
    private static final Color BEARISH = new Color(220, 68, 68);
    private static final Color GRID = new Color(226, 230, 235);
    private static final Color TEXT = new Color(55, 65, 81);
    private static final Color CURRENT_PRICE = new Color(59, 130, 246);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter CROSSHAIR_TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    private CandlestickPainter() { }

    static void paint(
        CandlestickChart chart,
        Graphics2D graphics,
        List<Candle> candles,
        int timeframeMinutes,
        int hoveredIndex,
        Point mouse,
        List<NamedPriceLine> namedPriceLines,
        List<RiskRewardDrawing> riskRewardDrawings,
        double highestPrice,
        double lowestPrice
    ) {
        drawHeader(chart, graphics, timeframeMinutes);
        drawAxesAndGrid(chart, graphics);
        if (candles.isEmpty()) {
            drawNoDataMessage(chart, graphics);
            return;
        }

        drawPriceScale(chart, graphics, highestPrice, lowestPrice);
        drawTimeScale(chart, graphics, candles);
        drawCandles(chart, graphics, candles, highestPrice, lowestPrice);
        drawRiskRewardTools(chart, graphics, riskRewardDrawings, highestPrice, lowestPrice);
        drawNamedPriceLines(chart, graphics, namedPriceLines, highestPrice, lowestPrice);
        drawCurrentPrice(chart, graphics, candles, highestPrice, lowestPrice);
        drawCrosshair(chart, graphics, hoveredIndex, mouse, highestPrice, lowestPrice);
        drawHoverCard(chart, graphics, candles, hoveredIndex, mouse);
    }

    private static void drawHeader(CandlestickChart chart, Graphics2D g, int timeframe) {
        g.setColor(TEXT);
        g.setFont(chart.getFont().deriveFont(java.awt.Font.BOLD, 13f));
        g.drawString(timeframe + " min", CandlestickChart.LEFT_PADDING, 25);
    }

    private static void drawAxesAndGrid(CandlestickChart chart, Graphics2D g) {
        int plotRight = chart.getWidth() - CandlestickChart.RIGHT_PADDING;
        int plotBottom = chart.getHeight() - CandlestickChart.BOTTOM_PADDING;
        g.setStroke(new BasicStroke(1f));
        for (int i = 0; i <= 4; i++) {
            int y = CandlestickChart.TOP_PADDING
                + (plotBottom - CandlestickChart.TOP_PADDING) * i / 4;
            g.setColor(GRID);
            g.drawLine(CandlestickChart.LEFT_PADDING, y, plotRight, y);
        }
        g.setColor(new Color(130, 138, 150));
        g.drawLine(CandlestickChart.LEFT_PADDING, CandlestickChart.TOP_PADDING,
            CandlestickChart.LEFT_PADDING, plotBottom);
        g.drawLine(CandlestickChart.LEFT_PADDING, plotBottom, plotRight, plotBottom);
    }

    private static void drawNoDataMessage(CandlestickChart chart, Graphics2D g) {
        String message = "No candle data";
        FontMetrics metrics = g.getFontMetrics();
        g.setColor(Color.GRAY);
        g.drawString(message,
            (chart.getWidth() - metrics.stringWidth(message)) / 2,
            chart.getHeight() / 2);
    }

    private static void drawPriceScale(
        CandlestickChart chart,
        Graphics2D g,
        double high,
        double low
    ) {
        g.setFont(chart.getFont().deriveFont(11f));
        g.setColor(Color.GRAY);
        for (int i = 0; i <= 4; i++) {
            double price = high - ((high - low) * i / 4.0);
            int y = CandlestickChart.TOP_PADDING + chart.chartHeight() * i / 4;
            g.drawString(formatPrice(price),
                chart.getWidth() - CandlestickChart.RIGHT_PADDING + 7, y + 4);
        }
    }

    private static void drawTimeScale(
        CandlestickChart chart,
        Graphics2D g,
        List<Candle> candles
    ) {
        int labelCount = Math.min(4, candles.size());
        g.setFont(chart.getFont().deriveFont(11f));
        g.setColor(Color.GRAY);
        for (int i = 0; i < labelCount; i++) {
            int index = labelCount == 1 ? 0 : i * (candles.size() - 1) / (labelCount - 1);
            String label = candles.get(index).getTime().format(TIME);
            int x = chart.candleCenterX(index);
            g.drawString(label, x - g.getFontMetrics().stringWidth(label) / 2,
                chart.getHeight() - 18);
        }
    }

    private static void drawCandles(
        CandlestickChart chart,
        Graphics2D g,
        List<Candle> candles,
        double high,
        double low
    ) {
        Shape previousClip = g.getClip();
        g.clipRect(CandlestickChart.LEFT_PADDING, CandlestickChart.TOP_PADDING,
            chart.chartWidth(), chart.chartHeight());
        double spacing = chart.candleSpacing();
        int candleWidth = Math.max(3, (int) Math.min(16, spacing * 0.62));

        for (int i = 0; i < candles.size(); i++) {
            Candle candle = candles.get(i);
            int centerX = chart.candleCenterX(i);
            int highY = chart.priceToY(candle.getHigh(), high, low);
            int lowY = chart.priceToY(candle.getLow(), high, low);
            int openY = chart.priceToY(candle.getOpen(), high, low);
            int closeY = chart.priceToY(candle.getClose(), high, low);
            g.setColor(candle.getClose() >= candle.getOpen() ? BULLISH : BEARISH);
            g.drawLine(centerX, highY, centerX, lowY);

            int bodyTop = Math.min(openY, closeY);
            int bodyHeight = Math.max(2, Math.abs(closeY - openY));
            int bodyX = centerX - candleWidth / 2;
            g.fillRect(bodyX, bodyTop, candleWidth, bodyHeight);
        }
        g.setClip(previousClip);
    }

    private static void drawNamedPriceLines(
        CandlestickChart chart,
        Graphics2D g,
        List<NamedPriceLine> lines,
        double high,
        double low
    ) {
        int plotRight = chart.getWidth() - CandlestickChart.RIGHT_PADDING;
        g.setFont(chart.getFont().deriveFont(10f));
        for (NamedPriceLine line : lines) {
            int y = chart.priceToY(line.price(), high, low);
            if (y < CandlestickChart.TOP_PADDING
                || y > chart.getHeight() - CandlestickChart.BOTTOM_PADDING) {
                continue;
            }
            g.setColor(new Color(99, 102, 241));
            g.setStroke(dashedStroke(3f));
            g.drawLine(CandlestickChart.LEFT_PADDING, y, plotRight, y);
            g.setStroke(new BasicStroke(1f));
            g.drawString(line.name(), CandlestickChart.LEFT_PADDING + 5, y - 4);
            String price = formatPrice(line.price());
            g.drawString(price, plotRight - g.getFontMetrics().stringWidth(price), y - 4);
        }
    }

    private static void drawRiskRewardTools(
        CandlestickChart chart,
        Graphics2D g,
        List<RiskRewardDrawing> drawings,
        double high,
        double low
    ) {
        Shape previousClip = g.getClip();
        g.clipRect(CandlestickChart.LEFT_PADDING, CandlestickChart.TOP_PADDING,
            chart.chartWidth(), chart.chartHeight());

        for (RiskRewardDrawing drawing : drawings) {
            int startX = chart.xForTime(drawing.getStartTime());
            int endX = chart.xForTime(drawing.getEndTime());
            int left = Math.min(startX, endX);
            int right = Math.max(startX, endX);
            int width = Math.max(10, right - left);
            int entryY = chart.priceToY(drawing.getEntryPrice(), high, low);
            int stopY = chart.priceToY(drawing.getStopPrice(), high, low);
            int targetY = chart.priceToY(drawing.getTargetPrice(), high, low);

            g.setColor(new Color(22, 150, 95, 48));
            g.fillRect(left, Math.min(entryY, targetY), width, Math.abs(targetY - entryY));
            g.setColor(new Color(220, 68, 68, 55));
            g.fillRect(left, Math.min(entryY, stopY), width, Math.abs(stopY - entryY));

            drawToolBoundary(g, left, right, targetY, new Color(22, 150, 95));
            drawToolBoundary(g, left, right, stopY, new Color(210, 60, 60));
            drawToolBoundary(g, left, right, entryY, new Color(90, 100, 115));

            g.setFont(chart.getFont().deriveFont(java.awt.Font.BOLD, 10f));
            String rewardPercent = String.format(Locale.US, "+%.2f%%", drawing.getTargetPercent());
            String riskPercent = String.format(Locale.US, "-%.2f%%", drawing.getStopPercent());
            drawCenteredLabel(g, rewardPercent, left, right, (entryY + targetY) / 2,
                new Color(13, 115, 72));
            drawCenteredLabel(g, riskPercent, left, right, (entryY + stopY) / 2,
                new Color(175, 45, 45));
        }
        g.setClip(previousClip);
    }

    private static void drawToolBoundary(
        Graphics2D g,
        int left,
        int right,
        int y,
        Color color
    ) {
        g.setColor(color);
        g.setStroke(new BasicStroke(1f));
        g.drawLine(left, y, right, y);
        g.fillRect(right - 3, y - 3, 7, 7);
    }

    private static void drawCenteredLabel(
        Graphics2D g,
        String label,
        int left,
        int right,
        int y,
        Color color
    ) {
        g.setColor(color);
        int x = left + (right - left - g.getFontMetrics().stringWidth(label)) / 2;
        g.drawString(label, x, y + g.getFontMetrics().getAscent() / 2);
    }

    private static void drawCurrentPrice(
        CandlestickChart chart,
        Graphics2D g,
        List<Candle> candles,
        double high,
        double low
    ) {
        Candle latest = candles.getLast();
        int y = chart.priceToY(latest.getClose(), high, low);
        int plotRight = chart.getWidth() - CandlestickChart.RIGHT_PADDING;
        if (y < CandlestickChart.TOP_PADDING
            || y > chart.getHeight() - CandlestickChart.BOTTOM_PADDING) {
            return;
        }

        g.setColor(CURRENT_PRICE);
        g.setStroke(dashedStroke(4f));
        g.drawLine(CandlestickChart.LEFT_PADDING, y, plotRight, y);
        String label = formatPrice(latest.getClose());
        FontMetrics metrics = g.getFontMetrics();
        int boxWidth = metrics.stringWidth(label) + 10;
        int boxHeight = metrics.getHeight() + 2;
        g.fillRoundRect(plotRight + 3, y - boxHeight / 2, boxWidth, boxHeight, 5, 5);
        g.setColor(Color.WHITE);
        g.drawString(label, plotRight + 8, y + metrics.getAscent() / 2 - 1);
        g.setStroke(new BasicStroke(1f));
    }

    private static void drawCrosshair(
        CandlestickChart chart,
        Graphics2D g,
        int hoveredIndex,
        Point mouse,
        double high,
        double low
    ) {
        if (mouse == null || hoveredIndex >= 0) {
            return;
        }

        int plotRight = chart.getWidth() - CandlestickChart.RIGHT_PADDING;
        int plotBottom = chart.getHeight() - CandlestickChart.BOTTOM_PADDING;
        g.setColor(new Color(75, 85, 99, 180));
        g.setStroke(dashedStroke(3f));
        g.drawLine(mouse.x, CandlestickChart.TOP_PADDING, mouse.x, plotBottom);
        g.drawLine(CandlestickChart.LEFT_PADDING, mouse.y, plotRight, mouse.y);
        g.setStroke(new BasicStroke(1f));

        g.setFont(chart.getFont().deriveFont(11f));
        FontMetrics metrics = g.getFontMetrics();
        String priceLabel = formatPrice(chart.yToPrice(mouse.y, high, low));
        int labelHeight = metrics.getHeight() + 4;
        g.setColor(TEXT);
        g.fillRoundRect(plotRight + 3, mouse.y - labelHeight / 2,
            metrics.stringWidth(priceLabel) + 10, labelHeight, 5, 5);
        g.setColor(Color.WHITE);
        g.drawString(priceLabel, plotRight + 8, mouse.y + metrics.getAscent() / 2 - 1);

        String timeLabel = chart.timeAtX(mouse.x).format(CROSSHAIR_TIME);
        int timeWidth = metrics.stringWidth(timeLabel) + 12;
        int timeX = Math.max(CandlestickChart.LEFT_PADDING,
            Math.min(mouse.x - timeWidth / 2, plotRight - timeWidth));
        int timeY = plotBottom + 4;
        g.setColor(TEXT);
        g.fillRoundRect(timeX, timeY, timeWidth, labelHeight, 5, 5);
        g.setColor(Color.WHITE);
        g.drawString(timeLabel, timeX + 6, timeY + metrics.getAscent() + 2);
    }

    private static void drawHoverCard(
        CandlestickChart chart,
        Graphics2D g,
        List<Candle> candles,
        int hoveredIndex,
        Point mouse
    ) {
        if (hoveredIndex < 0 || hoveredIndex >= candles.size() || mouse == null) {
            return;
        }

        Candle candle = candles.get(hoveredIndex);
        String[] lines = {
            candle.getTime().format(TIME),
            "O " + formatPrice(candle.getOpen()),
            "H " + formatPrice(candle.getHigh()),
            "L " + formatPrice(candle.getLow()),
            "C " + formatPrice(candle.getClose())
        };
        g.setFont(chart.getFont().deriveFont(12f));
        FontMetrics metrics = g.getFontMetrics();
        int cardWidth = 0;
        for (String line : lines) {
            cardWidth = Math.max(cardWidth, metrics.stringWidth(line));
        }
        cardWidth += 20;
        int cardHeight = lines.length * 19 + 12;
        int x = Math.min(mouse.x + 14, chart.getWidth() - cardWidth - 8);
        int y = Math.max(8,
            Math.min(mouse.y - cardHeight - 10, chart.getHeight() - cardHeight - 8));

        g.setColor(new Color(31, 41, 55, 235));
        g.fillRoundRect(x, y, cardWidth, cardHeight, 9, 9);
        g.setColor(Color.WHITE);
        for (int i = 0; i < lines.length; i++) {
            g.drawString(lines[i], x + 10, y + 18 + i * 19);
        }
    }

    private static BasicStroke dashedStroke(float dashLength) {
        return new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
            10f, new float[]{dashLength, dashLength}, 0f);
    }

    private static String formatPrice(double price) {
        return Math.abs(price) < 1.0
            ? String.format(Locale.US, "%.4f", price)
            : String.format(Locale.US, "%.2f", price);
    }

}
