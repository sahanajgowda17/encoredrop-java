package encoredrop.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * One-way post-concert departure wave from a venue gate to a drop-off hub.
 */
public class ShuttleRoute {
    private final String id;
    private final String hubId;
    private final String waveTime;
    private final String waveLabel;
    private final List<Integer> bookedSeats;
    private final int overflowBooked;

    public ShuttleRoute(String id, String hubId, String waveTime, String waveLabel,
                        List<Integer> initialSeats, int overflowBooked) {
        this.id = id;
        this.hubId = hubId;
        this.waveTime = waveTime;
        this.waveLabel = waveLabel;
        this.bookedSeats = new ArrayList<>(initialSeats);
        Collections.sort(this.bookedSeats);
        this.overflowBooked = overflowBooked;
    }

    public String getId() { return id; }
    public String getHubId() { return hubId; }
    public String getWaveTime() { return waveTime; }
    public String getWaveLabel() { return waveLabel; }
    public List<Integer> getBookedSeats() { return bookedSeats; }
    public int getOverflowBooked() { return overflowBooked; }

    public int getTotalBookedCount() {
        return bookedSeats.size() + overflowBooked;
    }

    public void bookSeats(List<Integer> seats) {
        for (Integer seat : seats) {
            if (!bookedSeats.contains(seat)) {
                bookedSeats.add(seat);
            }
        }
        Collections.sort(bookedSeats);
    }

    public void releaseSeats(List<Integer> seats) {
        bookedSeats.removeAll(seats);
    }
}
