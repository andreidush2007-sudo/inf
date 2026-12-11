package infection.model;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class InfectionModel {
    private volatile InfectionParams params;
    private final double dt;
    private final double simSpeed;
    private volatile InfectionState current;
    private volatile boolean running;
    private ScheduledExecutorService executor;

    private final List<ModelListener> listeners = new CopyOnWriteArrayList<>();
    private volatile boolean peakFired, endFired;

    public InfectionModel(InfectionParams params, double dt, double simSpeed) {
        this.params = params;
        this.dt = dt;
        this.simSpeed = simSpeed;
        this.current = new InfectionState(0, params.s0(), params.e0(), params.i0(), params.r0());
    }

    public synchronized void start() {
        if (running) return;
        running = true;
        executor = Executors.newSingleThreadScheduledExecutor();
        long periodMs = Math.max(1, (long)(dt / simSpeed * 1000));
        executor.scheduleAtFixedRate(this::tick, 0, periodMs, TimeUnit.MILLISECONDS);
    }

    public synchronized void stop() {
        running = false;
        if (executor != null) { executor.shutdownNow(); executor = null; }
    }

    public synchronized void reset() {
        stop();
        peakFired = false;
        endFired = false;
        InfectionParams p = params;
        this.current = new InfectionState(0, p.s0(), p.e0(), p.i0(), p.r0());
        fireTick(current);
    }

    private void tick() {
        if (!running) return;
        InfectionParams p = params;
        InfectionState prev = current;
        InfectionState next = RK4.step(prev, p, dt);
        current = next;

        if (!peakFired && prev.i() > 1e-3 && next.i() < prev.i()) {
            peakFired = true;
            fireEvent(String.format(Locale.US, "Пик инфекции: I=%.1f при t=%.1f", prev.i(), prev.time()));
        }
        if (!endFired && next.i() < 1e-3 && next.e() < 1e-3) {
            endFired = true;
            fireEvent(String.format(Locale.US, "Эпидемия завершена: S∞=%.1f, R∞=%.1f", next.s(), next.r()));
        }
        fireTick(next);
    }

    public void setParams(InfectionParams p) { this.params = p; }
    public void setCapacity(double k)       { this.params = this.params.withCapacity(k); }

    public void addListener(ModelListener l)    { listeners.add(l); }
    public void removeListener(ModelListener l) { listeners.remove(l); }

    public InfectionState getCurrent()  { return current; }
    public InfectionParams getParams()  { return params; }

    private void fireTick(InfectionState s) {
        for (ModelListener l : listeners) l.onTick(s);
    }
    private void fireEvent(String msg) {
        for (ModelListener l : listeners) l.onEvent(msg);
    }
}