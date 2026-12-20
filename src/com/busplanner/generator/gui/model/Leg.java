package src.com.busplanner.generator.gui.model;

public class Leg {
    private int tripId;
    private int boardIndex;
    private int alightIndex;
    private int BoardMin;
    private int AlightMin;

    public Leg(int tripId, int boardIndex, int alightIndex, int BoardMin, int AlightMin) {
        this.tripId = tripId;
        this.boardIndex = boardIndex;
        this.alightIndex = alightIndex;
        this.BoardMin = BoardMin;
        this.AlightMin = AlightMin;
    }

    public int getTripId() {
        return tripId;
    }

    public int getBoardIndex() {
        return boardIndex;
    }

    public int getAlightIndex() {
        return alightIndex;
    }

    public int getBoardMin() {
        return BoardMin;
    }

    public int getAlightMin() {
        return AlightMin;
    }
}
