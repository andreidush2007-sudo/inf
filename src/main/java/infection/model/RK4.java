package infection.model;

public final class RK4 {

    private static final double MAX_STEP_RATE = 0.5;
    private static final int MAX_SUBSTEPS = 10_000;

    private RK4() {}

    public static InfectionState step(InfectionState y, InfectionParams p, double dt) {
        int n = substeps(y, p, dt);
        double h = dt / n;
        InfectionState cur = y;
        for (int k = 0; k < n; k++) {
            cur = singleStep(cur, p, h);
        }
        // время задаём явно, чтобы не копить ошибку округления от сложения n раз
        return new InfectionState(y.time() + dt, cur.s(), cur.e(), cur.i(), cur.r());
    }

    /** Сколько подшагов нужно, чтобы шаг был устойчивым. */
    static int substeps(InfectionState y, InfectionParams p, double dt) {
        // оценка наибольшей скорости изменения: β·N (заражение) + α + γ (переходы)
        double rate = p.beta() * y.n() + p.alpha() + p.gamma();
        double need = Math.ceil(dt * rate / MAX_STEP_RATE);
        if (!(need >= 1)) return 1;                 // защита от NaN и нуля
        return (int) Math.min(MAX_SUBSTEPS, need);
    }

    private static InfectionState singleStep(InfectionState y, InfectionParams p, double dt) {
        double[] yv = {y.s(), y.e(), y.i(), y.r()};
        double[] k1 = deriv(yv, p);
        double[] k2 = deriv(add(yv, k1, dt/2), p);
        double[] k3 = deriv(add(yv, k2, dt/2), p);
        double[] k4 = deriv(add(yv, k3, dt),   p);

        double[] out = new double[4];
        for (int j = 0; j < 4; j++) {
            out[j] = yv[j] + dt / 6 * (k1[j] + 2*k2[j] + 2*k3[j] + k4[j]);
            if (out[j] < 0) out[j] = 0;   // защита от числ. погрешностей
        }

        double initialN = y.s() + y.e() + y.i() + y.r();
        double currentN = out[0] + out[1] + out[2] + out[3];
        if (currentN > 0) {
            double scale = initialN / currentN;
            out[0] *= scale;
            out[1] *= scale;
            out[2] *= scale;
            out[3] *= scale;
        }

        return new InfectionState(y.time() + dt, out[0], out[1], out[2], out[3]);
    }

    private static double[] deriv(double[] yv, InfectionParams p) {
        double s = yv[0], e = yv[1], i = yv[2];

        double saturation = 1.0 - i / p.capacity();
        if (saturation < 0) saturation = 0;

        double newInf = p.beta() * s * i * saturation;
        double toI    = p.alpha() * e;
        double toR    = p.gamma() * i;

        return new double[]{
                -newInf,
                newInf - toI,
                toI - toR,
                toR
        };
    }

    private static double[] add(double[] yv, double[] k, double dt) {
        return new double[]{
                yv[0] + k[0]*dt,
                yv[1] + k[1]*dt,
                yv[2] + k[2]*dt,
                yv[3] + k[3]*dt
        };
    }
}