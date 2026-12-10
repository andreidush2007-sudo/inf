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

public class ModelVerification {

    public static void main(String[] args) {

        InfectionParams params = new InfectionParams(0.4, 0.2, 0.1, 990, 0, 10, 0,1000.0);
        double dt = 0.1;
        double totalTime = 60.0;
        double quarantineTime = 20.0;
        double newCapacity = 150.0;

        InfectionState state = new InfectionState(0, params.s0(), params.e0(), params.i0(), params.r0());
        TrendCollector collector = new TrendCollector(0.5);

        double maxInfected = 0;
        boolean quarantineApplied = false;

        System.out.println("Моделирование начато. Параметры: beta=" + params.beta() + ", K=" + params.capacity());

        for (double t = 0; t <= totalTime; t += dt) {
            if (t >= quarantineTime && !quarantineApplied) {
                System.out.println("\n Введён карантин! Емкость K снижена с " + params.capacity() + " до " + newCapacity);
                params = params.withCapacity(newCapacity);
                quarantineApplied = true;
            }

            state = RK4.step(state, params, dt);
            collector.onTick(state);
            if (state.i() > maxInfected) {
                maxInfected = state.i();
            }
        }

        List<TrendSample> samples = collector.getSamples();
        System.out.println("\nМоделирование завершено. Собрано точек тренда: " + samples.size());
        System.out.println("Максимальное число одновременно больных: " + String.format("%.1f", maxInfected));

        collector.saveToCSV("test_results.csv");
        System.out.println("\nВывод:\n");
        checkAdequacy(maxInfected, quarantineTime, state);
        showChartWindow(collector);
    }

    private static void checkAdequacy(double maxInfected, double quarantineTime, InfectionState finalState) {
        // проверка 1: пик не должен превышать изначальную большую ёмкость
        if (maxInfected <= 1000.0) {
            System.out.println("Пик инфекции не превысил начальную ёмкость K=1000.");
        } else {
            System.out.println("Пик инфекции превысил ёмкость!");
        }

        // проверка 2: проверка логики, что количество больных меньше, как и должно быть
        if (finalState.i() < 50) {
            System.out.println("Модель адекватно реагирует на управляющее событие");
        } else {
            System.out.println("К концу симуляции I=" + finalState.i() + ", добавьте больше времени моделирования");
        }

        // проверка 3: сохранение популяции
        double totalPop = finalState.s() + finalState.e() + finalState.i() + finalState.r();
        if (Math.abs(totalPop - 1000.0) < 1e-3) {
            System.out.println("N = 1000, все верно");
        } else {
            System.out.println("Нарушен закон сохранения популяции, N=" + totalPop);
        }
    }

    private static void showChartWindow(TrendCollector collector) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Верификация модели: Реакция на управляющее событие");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

            TrendChartPanel chart = new TrendChartPanel(collector);
            chart.setPeriod(0, 60); // Показываем весь период

            frame.add(chart, BorderLayout.CENTER);
            frame.setSize(900, 500);
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}

