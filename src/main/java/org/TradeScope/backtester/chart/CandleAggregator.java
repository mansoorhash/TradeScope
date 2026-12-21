package org.TradeScope.backtester.chart;

import org.TradeScope.backtester.models.Candle;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

final class CandleAggregator {

    private static final int MAX_TIMEFRAME_MINUTES = 30;
    private static final int[] PREFERRED_TIMEFRAMES = {1, 2, 5, 10, 15, 30};

    private CandleAggregator() { }

    static List<Candle> aggregate(
        List<Candle> candles,
        int timeframeMinutes,
        int sourceTimeframeMinutes
    ) {
        if (candles.isEmpty() || timeframeMinutes <= sourceTimeframeMinutes) {
            return new ArrayList<>(candles);
        }

        List<Candle> result = new ArrayList<>();
        LocalDateTime activeBucket = null;
        double open = 0;
        double high = 0;
        double low = 0;
        double close = 0;
        long volume = 0;

        for (Candle candle : candles) {
            LocalDateTime candleBucket = bucketStart(candle.getTime(), timeframeMinutes);
            if (activeBucket == null || !activeBucket.equals(candleBucket)) {
                if (activeBucket != null) {
                    result.add(new Candle(activeBucket, open, high, low, close, volume));
                }
                activeBucket = candleBucket;
                open = candle.getOpen();
                high = candle.getHigh();
                low = candle.getLow();
                close = candle.getClose();
                volume = candle.getVolume();
            } else {
                high = Math.max(high, candle.getHigh());
                low = Math.min(low, candle.getLow());
                close = candle.getClose();
                volume += candle.getVolume();
            }
        }

        if (activeBucket != null) {
            result.add(new Candle(activeBucket, open, high, low, close, volume));
        }
        return result;
    }

    static List<Integer> createZoomLevels(int sourceTimeframeMinutes) {
        List<Integer> levels = new ArrayList<>();
        levels.add(sourceTimeframeMinutes);
        for (int preferred : PREFERRED_TIMEFRAMES) {
            if (preferred > sourceTimeframeMinutes
                && preferred < MAX_TIMEFRAME_MINUTES
                && preferred % sourceTimeframeMinutes == 0) {
                levels.add(preferred);
            }
        }
        if (sourceTimeframeMinutes < MAX_TIMEFRAME_MINUTES) {
            levels.add(MAX_TIMEFRAME_MINUTES);
        }
        return levels;
    }

    private static LocalDateTime bucketStart(LocalDateTime time, int minutes) {
        int minute = (time.getMinute() / minutes) * minutes;
        return time.withMinute(minute).withSecond(0).withNano(0);
    }
}
