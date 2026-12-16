package nutritrack.model;

import java.time.LocalDate;

/** A user's dated body-weight record. */
public class WeightHistory {
    private final int weightId;
    private final int userId;
    private final double weightKg;
    private final Double heightCm;
    private final Double bmi;
    private final LocalDate recordedDate;

    public WeightHistory(int weightId, int userId, double weightKg, LocalDate recordedDate) {
        this(weightId, userId, weightKg, null, null, recordedDate);
    }
    public WeightHistory(int weightId, int userId, double weightKg, Double heightCm, Double bmi, LocalDate recordedDate) {
        if (userId <= 0) throw new IllegalArgumentException("User ID must be positive.");
        if (!Double.isFinite(weightKg) || weightKg <= 0 || weightKg > 500) throw new IllegalArgumentException("Weight must be between 0 and 500 kg.");
        if (heightCm != null && (!Double.isFinite(heightCm) || heightCm < 80 || heightCm > 250)) throw new IllegalArgumentException("Height must be between 80 and 250 cm.");
        if (bmi != null && (!Double.isFinite(bmi) || bmi <= 0)) throw new IllegalArgumentException("BMI must be positive.");
        if (recordedDate == null) throw new IllegalArgumentException("Recorded date is required.");
        this.weightId = weightId; this.userId = userId; this.weightKg = weightKg; this.heightCm = heightCm; this.bmi = bmi; this.recordedDate = recordedDate;
    }
    public int getWeightId() { return weightId; }
    public int getUserId() { return userId; }
    public double getWeightKg() { return weightKg; }
    public Double getHeightCm() { return heightCm; }
    public Double getBmi() { return bmi; }
    public LocalDate getRecordedDate() { return recordedDate; }
}
