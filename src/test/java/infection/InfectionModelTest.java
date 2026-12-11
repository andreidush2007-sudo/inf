package infection;

import org.junit.jupiter.api.Test;
import infection.model.InfectionParams;
import infection.model.InfectionState;
import infection.model.RK4;

import static org.junit.jupiter.api.Assertions.*;

class InfectionModelTest {

    private static double[] peakAndTime(InfectionParams p, double dt, double T) {
        InfectionState y = new InfectionState(0, p.s0(), p.e0(), p.i0(), p.r0());
        double maxI = y.i(), tPeak = 0;
        for (double t = 0; t < T; t += dt) {
            y = RK4.step(y, p, dt);
            if (y.i() > maxI) { maxI = y.i(); tPeak = y.time(); }
        }
        return new double[]{maxI, tPeak};
    }

    /** Замкнутость популяции: S+E+I+R сохраняется */
    @Test
    void populationIsConserved() {
        InfectionParams p = new InfectionParams(0.3, 0.2, 0.1, 990, 0, 10, 0, 200);
        InfectionState y = new InfectionState(0, p.s0(), p.e0(), p.i0(), p.r0());
        for (int k = 0; k < 2000; k++) y = RK4.step(y, p, 0.05);
        assertEquals(1000, y.n(), 1e-3);
    }

    /** Меньшая ёмкость K - меньше пик инфекции */
    @Test
    void smallerCapacityFlattensCurve() {
        InfectionParams tight = new InfectionParams(0.3, 0.2, 0.1, 990, 0, 10, 0, 50);
        InfectionParams loose = new InfectionParams(0.3, 0.2, 0.1, 990, 0, 10, 0, 5000);
        double peakTight = peakAndTime(tight, 0.01, 400)[0];
        double peakLoose = peakAndTime(loose, 0.01, 400)[0];
        assertTrue(peakTight < peakLoose,
                "K=50 должен давать меньший пик, чем K=5000");
    }

    /** При максимально большой К совпадает с базовой SEIR */
    @Test
    void infiniteCapacityRecoversBaseSEIR() {
        InfectionParams inf = new InfectionParams(0.3, 0.2, 0.1, 990, 0, 10, 0,
                Double.POSITIVE_INFINITY);
        InfectionParams big = new InfectionParams(0.3, 0.2, 0.1, 990, 0, 10, 0, 1e12);
        double peakInf = peakAndTime(inf, 0.05, 200)[0];
        double peakBig = peakAndTime(big, 0.05, 200)[0];
        assertEquals(peakInf, peakBig, 1e-6,
                "При огромном K модель должна совпадать с неограниченной");
    }

    /** При I = K новые заражения из S прекращаются. */
    @Test
    void saturationStopsNewInfections() {
        // S=990, I=K=100, E=0 → βSI(1-I/K)=0, S не должно меняться
        InfectionParams p = new InfectionParams(0.5, 0, 0, 990, 0, 100, 0, 100);
        InfectionState y = new InfectionState(0, p.s0(), p.e0(), p.i0(), p.r0());
        for (int k = 0; k < 100; k++) y = RK4.step(y, p, 0.05);
        assertEquals(990, y.s(), 1e-3,
                "При I=K поток S→E должен быть нулевым");
    }

    /** Численная устойчивость при малом K и крупном dt. */
    @Test
    void numericallyStableWithTinyCapacity() {
        InfectionParams p = new InfectionParams(0.5, 0.2, 0.1, 990, 0, 10, 0, 30);
        InfectionState y = new InfectionState(0, p.s0(), p.e0(), p.i0(), p.r0());
        for (int k = 0; k < 2000; k++) {
            y = RK4.step(y, p, 0.05);
            assertTrue(Double.isFinite(y.s()) && Double.isFinite(y.e())
                            && Double.isFinite(y.i()) && Double.isFinite(y.r()),
                    "NaN/Infinity на шаге " + k);
            assertTrue(y.s() >= -1e-9 && y.e() >= -1e-9
                            && y.i() >= -1e-9 && y.r() >= -1e-9,
                    "Отрицательное значение на шаге " + k);
        }
        assertEquals(1000, y.n(), 1.0);
    }

    /** Результат не зависит от размера шага */
    @Test
    void resultDoesNotDependOnStepSize() {
        InfectionParams p = new InfectionParams(0.6, 0.2, 0.1, 990, 20, 50, 0, 1000);
        double coarse = peakAndTime(p, 0.05, 60)[0];
        double fine   = peakAndTime(p, 0.0005, 60)[0];
        assertEquals(fine, coarse, fine * 0.01,
                "Пик при dt=0.05 должен совпадать с эталоном (мелкий шаг) с точностью 1%");
    }

    /** Один вызов step продвигает время ровно на dt. */
    @Test
    void stepAdvancesTimeByExactlyDt() {
        InfectionParams p = new InfectionParams(0.3, 0.2, 0.1, 990, 20, 50, 0, 200);
        InfectionState y = new InfectionState(1.5, p.s0(), p.e0(), p.i0(), p.r0());
        InfectionState next = RK4.step(y, p, 0.05);
        assertEquals(1.55, next.time(), 1e-12);
    }
}