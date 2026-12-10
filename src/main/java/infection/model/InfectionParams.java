package infection.model;

public record InfectionParams(
        double beta,
        double alpha,
        double gamma,
        double s0, double e0, double i0, double r0,
        double capacity
) {
    public InfectionParams {
        if (capacity <= 0) capacity = Double.POSITIVE_INFINITY;
    }

    public double sigma()   { return gamma / beta; }
    public double n()       { return s0 + e0 + i0 + r0; }

    public InfectionParams withBeta(double v)     { return new InfectionParams(v, alpha, gamma, s0, e0, i0, r0, capacity); }
    public InfectionParams withAlpha(double v)    { return new InfectionParams(beta, v, gamma, s0, e0, i0, r0, capacity); }
    public InfectionParams withGamma(double v)    { return new InfectionParams(beta, alpha, v, s0, e0, i0, r0, capacity); }
    public InfectionParams withCapacity(double v) { return new InfectionParams(beta, alpha, gamma, s0, e0, i0, r0, v); }
}