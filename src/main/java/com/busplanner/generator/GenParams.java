package com.busplanner.generator;
import com.busplanner.model.Time;

public class GenParams {
    public long seed = 42;
    public int targetStops = 60;
    public int minLines = 5, maxLines = 0;
    public int minStopSpacing = 3;
    public int walkRadiusMeters = 400;
    public double walkSpeedMps = 1.4;
    public int serviceStart = Time.parse("06:30");
    public int serviceEnd = Time.parse("09:30");
    public int peakStart = Time.parse("07:00");
    public int peakEnd = Time.parse("08:30");
    public int headwayPeakSec = 6 * 60;
    public int headwayOffPeakSec = 12 * 60;
    public double speedPeakKmh = 15;
    public double speedOffPeakKmh = 22;
    public int dwellSec = 30;
    public int capacity = 40;
    public int minTransferSec = 120;

    public int maxLinesEffective() {
        return maxLines > 0 ? maxLines : Math.max(14, targetStops / 4);
    }

    public int gridSize() {
        return Math.max(8, (int) Math.ceil(Math.sqrt(targetStops)));
    }
}
