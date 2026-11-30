package nutritrack.model;

import java.time.LocalDate;

/** A user's dated body-weight record. */
public class WeightHistory {
    private final int weightId;
    private final int userId;
    private final double weightKg;
    private final LocalDate recordedDate;

    public WeightHistory(int weightId, int userId, double weightKg, LocalDate recordedDate) {
        if (userId <= 0) throw new IllegalArgumentException("User ID must be positive.");
        if (!Double.isFinite(weightKg) || weightKg <= 0 || weightKg > 500) throw new IllegalArgumentException("Weight must be between 0 and 500 kg.");
        if (recordedDate == null) throw new IllegalArgumentException("Recorded date is required.");
        this.weightId = weightId; this.userId = userId; this.weightKg = weightKg; this.recordedDate = recordedDate;
    }
    public int getWeightId() { return weightId; }
    public int getUserId() { return userId; }
    public double getWeightKg() { return weightKg; }
    public LocalDate getRecordedDate() { return recordedDate; }
}
