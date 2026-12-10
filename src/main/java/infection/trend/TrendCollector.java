package infection.trend;

import infection.model.InfectionState;
import infection.model.ModelListener;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

public class TrendCollector implements ModelListener {
    public enum Param { S, E, I, R }

    private final Set<Param> selected = EnumSet.allOf(Param.class);
    private final List<TrendSample> samples = new CopyOnWriteArrayList<>();
    private double lastSampleTime = -Double.MAX_VALUE;
    private final double interval;

    public TrendCollector(double interval) { this.interval = interval; }

    public void setSelected(Set<Param> params) {
        selected.clear();
        if (params != null) selected.addAll(params);
    }

    public Set<Param> getSelected() { return EnumSet.copyOf(selected); }

    @Override
    public void onTick(InfectionState st) {
        if (st.time() - lastSampleTime < interval) return;
        lastSampleTime = st.time();
        samples.add(new TrendSample(st.time(), st.s(), st.e(), st.i(), st.r()));
    }

    @Override
    public void onEvent(String message) { /* можно логировать */ }

    public List<TrendSample> getSamples() { return new ArrayList<>(samples); }

    public List<TrendSample> getSamplesForPeriod(double t0, double t1) {
        List<TrendSample> result = new ArrayList<>();
        for (TrendSample s : samples) {
            if (s.time() >= t0 && s.time() <= t1) result.add(s);
        }
        return result;
    }

    public void clear() {
        samples.clear();
        lastSampleTime = -Double.MAX_VALUE;
    }
    public void saveToCSV(String filename) {
        try (java.io.PrintWriter writer = new java.io.PrintWriter(filename, java.nio.charset.StandardCharsets.UTF_8)) {
            writer.println("Time,S,E,I,R"); // Заголовок
            for (TrendSample s : samples) {
                writer.printf(java.util.Locale.US, "%.2f,%.2f,%.2f,%.2f,%.2f%n",
                        s.time(), s.s(), s.e(), s.i(), s.r());
            }
            System.out.println("Данные успешно сохранены в файл: " + filename);
        } catch (Exception e) {
            System.err.println("Ошибка сохранения CSV: " + e.getMessage());
        }
    }
}