package encoredrop.model;

/**
 * Safe neighborhood drop-off hub with landmark and auto-stand information.
 */
public class DropHub {
    private final String id;
    private final String name;
    private final String zone;
    private final String landmark;
    private final int distanceKm;
    private final int baseFare;
    private final int baseCabFare;
    private final String autoStand;
    private final int estMins;

    public DropHub(String id, String name, String zone, String landmark,
                   int distanceKm, int baseFare, int baseCabFare,
                   String autoStand, int estMins) {
        this.id = id;
        this.name = name;
        this.zone = zone;
        this.landmark = landmark;
        this.distanceKm = distanceKm;
        this.baseFare = baseFare;
        this.baseCabFare = baseCabFare;
        this.autoStand = autoStand;
        this.estMins = estMins;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getZone() { return zone; }
    public String getLandmark() { return landmark; }
    public int getDistanceKm() { return distanceKm; }
    public int getBaseFare() { return baseFare; }
    public int getBaseCabFare() { return baseCabFare; }
    public String getAutoStand() { return autoStand; }
    public int getEstMins() { return estMins; }
}
