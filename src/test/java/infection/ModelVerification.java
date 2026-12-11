package infection;

import infection.gui.TrendChartPanel;
import infection.model.InfectionParams;
import infection.model.InfectionState;
import infection.model.RK4;
import infection.trend.TrendCollector;
import infection.trend.TrendSample;

import javax.swing.*;
import java.awt.*;
import java.util.List;
import java.util.Locale;

public class ModelVerification {

    private static final double DT = 0.01;           // мелкий шаг: результат не зависит от шага
    private static final double TOTAL_TIME = 150.0;

    private record Run(double peak, double peakTime, InfectionState last, TrendCollector collector) {}

    public static void main(String[] args) {

        InfectionParams params = new InfectionParams(0.0004, 0.2, 0.1, 990, 0, 10, 0, 1000.0);
        double quarantineTime = 20.0;
        double newCapacity = 50.0;

        System.out.println(String.format(Locale.US,
                "Моделирование начато. Параметры: beta=%s, alpha=%s, gamma=%s, K=%s, шаг dt=%s",
                params.beta(), params.alpha(), params.gamma(), params.capacity(), DT));

        Run baseline   = simulate(params, Double.POSITIVE_INFINITY, params.capacity());
        Run quarantine = simulate(params, quarantineTime, newCapacity);

        System.out.println(String.format(Locale.US,
                "\nБез карантина:  пик I = %.1f при t = %.1f, к концу S = %.1f",
                baseline.peak(), baseline.peakTime(), baseline.last().s()));
        System.out.println(String.format(Locale.US,
                "С карантином:   пик I = %.1f при t = %.1f, к концу S = %.1f  (K: %.0f -> %.0f при t = %.0f)",
                quarantine.peak(), quarantine.peakTime(), quarantine.last().s(),
                params.capacity(), newCapacity, quarantineTime));

        List<TrendSample> samples = quarantine.collector().getSamples();
        System.out.println("Собрано точек тренда: " + samples.size());
        quarantine.collector().saveToCSV("test_results.csv");

        System.out.println("\nВывод:\n");
        checkAdequacy(params, baseline, quarantine, newCapacity);
        showChartWindow(quarantine.collector());
    }

    private static Run simulate(InfectionParams start, double quarantineTime, double newCapacity) {
        InfectionParams params = start;
        InfectionState state = new InfectionState(0, params.s0(), params.e0(), params.i0(), params.r0());
        TrendCollector collector = new TrendCollector(0.5);

        double maxInfected = state.i();
        double peakTime = 0;
        boolean quarantineApplied = false;

        int steps = (int) Math.round(TOTAL_TIME / DT);   // целочисленный цикл: без накопления ошибки double
        for (int k = 0; k < steps; k++) {
            double t = k * DT;
            if (!quarantineApplied && t >= quarantineTime - 1e-9) {
                params = params.withCapacity(newCapacity);
                quarantineApplied = true;
            }

            state = RK4.step(state, params, DT);
            collector.onTick(state);
            if (state.i() > maxInfected) {
                maxInfected = state.i();
                peakTime = state.time();
            }
        }
        return new Run(maxInfected, peakTime, state, collector);
    }

    private static void checkAdequacy(InfectionParams params, Run baseline, Run quarantine, double newCapacity) {
        // проверка 1: карантин снижает пик инфекции
        if (quarantine.peak() < baseline.peak()) {
            System.out.println("Карантин снизил пик инфекции: модель реагирует на управляющее событие");
        } else {
            System.out.println("Карантин не снизил пик — модель не реагирует на смену K!");
        }

        // проверка 2: карантин сохраняет здоровых
        if (quarantine.last().s() > baseline.last().s()) {
            System.out.println("С карантином к концу осталось больше здоровых, чем без него");
        } else {
            System.out.println("Карантин не увеличил число сохранившихся здоровых!");
        }

        // проверка 3: к концу число больных ниже новой ёмкости
        if (quarantine.last().i() < newCapacity) {
            System.out.println("К концу симуляции I ниже новой ёмкости K = " + newCapacity);
        } else {
            System.out.println("К концу симуляции I=" + String.format(Locale.US, "%.1f", quarantine.last().i())
                    + ", добавьте больше времени моделирования");
        }

        // проверка 4: сохранение популяции
        double expectedN = params.n();
        double totalPop = quarantine.last().n();
        if (Math.abs(totalPop - expectedN) < 1e-3) {
            System.out.println("N = " + expectedN + ", закон сохранения популяции выполнен");
        } else {
            System.out.println("Нарушен закон сохранения популяции, N=" + totalPop);
        }
    }

    private static void showChartWindow(TrendCollector collector) {
        if (GraphicsEnvironment.isHeadless()) {
            System.out.println("\nГрафическая среда недоступна — окно с графиком не показано.");
            return;
        }
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Верификация модели: реакция на управляющее событие");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

            TrendChartPanel chart = new TrendChartPanel(collector);
            chart.setPeriod(0, TOTAL_TIME);   // показываем весь период

            frame.add(chart, BorderLayout.CENTER);
            frame.setSize(900, 500);
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}