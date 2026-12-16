package nutritrack.service;

/** BMI calculations and screening text; not a diagnostic tool. */
public class BMIService {
    public double calculate(double weightKg, double heightCm) {
        if (!Double.isFinite(weightKg) || weightKg <= 0 || weightKg > 500)
            throw new IllegalArgumentException("Enter a valid weight in kilograms.");
        if (!Double.isFinite(heightCm) || heightCm < 1 || heightCm > 300)
            throw new IllegalArgumentException("Enter a valid height in centimetres.");
        double metres = heightCm / 100.0;
        return weightKg / (metres * metres);
    }

    public String explanation(double bmi, int age) {
        validateAge(age);
        if (!Double.isFinite(bmi) || bmi <= 0) throw new IllegalArgumentException("BMI must be a positive valid number.");
        if (age < 20) return "BMI for people under 20 needs an age- and sex-specific BMI-for-age assessment. This result is not classified.";
        if (bmi < 18.5) return "Adult screening category: Underweight (BMI below 18.5).";
        if (bmi < 25) return "Adult screening category: Normal weight (BMI 18.5–24.9).";
        if (bmi < 30) return "Adult screening category: Overweight (BMI 25.0–29.9).";
        return "Adult screening category: Obesity (BMI 30 or above).";
    }

    /** Returns {lower, upper} approximate reference weights in kilograms. */
    public double[] adultReferenceRange(double heightCm, int age) {
        validateAge(age);
        if (age < 20) return null;
        calculate(1, heightCm); // validates height
        double heightM = heightCm / 100.0;
        return new double[] {18.5 * heightM * heightM, 24.9 * heightM * heightM};
    }

    private void validateAge(int age) {
        if (age < 1 || age > 120) throw new IllegalArgumentException("Enter an age from 1 to 120.");
    }
}
