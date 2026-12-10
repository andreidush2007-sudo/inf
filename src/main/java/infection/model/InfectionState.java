package infection.model;

public record InfectionState(double time, double s, double e, double i, double r) {
    public double n() { return s + e + i + r; }
}