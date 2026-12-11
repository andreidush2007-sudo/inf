package infection.gui;

import infection.trend.TrendCollector;
import infection.trend.TrendSample;

import javax.swing.*;
import java.awt.*;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class TrendChartPanel extends JPanel {
    private static final int Y_TICKS = 4;   // число интервалов по вертикали
    private static final int X_TICKS = 5;   // число интервалов по горизонтали

    private final TrendCollector collector;
    private double t0 = 0, t1 = 20;

    public TrendChartPanel(TrendCollector collector) {
        this.collector = collector;
        setPreferredSize(new Dimension(950, 420));
        setBackground(Color.WHITE);
    }

    public void setPeriod(double t0, double t1) {
        this.t0 = t0;
        this.t1 = t1;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int pad = 60;
        int w = getWidth() - 2 * pad;
        int h = getHeight() - 2 * pad;
        if (w <= 0 || h <= 0 || t1 <= t0) return;

        List<TrendSample> data = collector.getSamplesForPeriod(t0, t1);

        double maxY = 0;
        for (TrendSample s : data) {
            maxY = Math.max(maxY, Math.max(Math.max(s.s(), s.e()), Math.max(s.i(), s.r())));
        }
        if (maxY <= 0) maxY = 1;
        maxY = niceMax(maxY);   // «круглый» верх оси: подписи 0, 250, 500… вместо 0, 228, 455…

        drawAxes(g2, pad, w, h, maxY);

        if (data.isEmpty()) {
            g2.setColor(Color.DARK_GRAY);
            g2.drawString("Нет данных за выбранный период", pad + 10, pad + 20);
            return;
        }

        Set<TrendCollector.Param> sel = collector.getSelected();
        if (sel.contains(TrendCollector.Param.S)) drawSeries(g2, data, pad, w, h, maxY, 0);
        if (sel.contains(TrendCollector.Param.E)) drawSeries(g2, data, pad, w, h, maxY, 1);
        if (sel.contains(TrendCollector.Param.I)) drawSeries(g2, data, pad, w, h, maxY, 2);
        if (sel.contains(TrendCollector.Param.R)) drawSeries(g2, data, pad, w, h, maxY, 3);

        // Легенда
        g2.setFont(new Font("SansSerif", Font.BOLD, 13));
        int lx = pad + 8, ly = pad + 18;
        if (sel.contains(TrendCollector.Param.S)) { g2.setColor(Color.BLUE);              g2.drawString("S", lx, ly); lx += 30; }
        if (sel.contains(TrendCollector.Param.E)) { g2.setColor(Color.ORANGE);            g2.drawString("E", lx, ly); lx += 30; }
        if (sel.contains(TrendCollector.Param.I)) { g2.setColor(Color.RED);               g2.drawString("I", lx, ly); lx += 30; }
        if (sel.contains(TrendCollector.Param.R)) { g2.setColor(new Color(0, 150, 0));    g2.drawString("R", lx, ly); }
    }

    /** Оси, сетка и числовые подписи по обеим осям. */
    private void drawAxes(Graphics2D g2, int pad, int w, int h, double maxY) {
        g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
        FontMetrics fm = g2.getFontMetrics();

        // горизонтальная сетка и подписи по оси Y (число людей)
        double yStep = maxY / Y_TICKS;
        String yFmt = yStep == Math.rint(yStep) ? "%.0f"
                    : yStep * 10 == Math.rint(yStep * 10) ? "%.1f" : "%.2f";
        for (int k = 0; k <= Y_TICKS; k++) {
            int y = pad + h - h * k / Y_TICKS;
            g2.setColor(new Color(230, 230, 230));
            g2.setStroke(new BasicStroke(1f));
            g2.drawLine(pad, y, pad + w, y);

            String label = String.format(Locale.US, yFmt, maxY * k / Y_TICKS);
            g2.setColor(Color.DARK_GRAY);
            g2.drawLine(pad - 4, y, pad, y);
            g2.drawString(label, pad - 8 - fm.stringWidth(label), y + fm.getAscent() / 2 - 1);
        }

        // вертикальные засечки и подписи по оси X (время)
        double range = t1 - t0;
        String xFmt = range >= 10 ? "%.0f" : "%.1f";
        for (int k = 0; k <= X_TICKS; k++) {
            int x = pad + w * k / X_TICKS;
            g2.setColor(Color.GRAY);
            g2.drawLine(x, pad + h, x, pad + h + 4);

            String label = String.format(Locale.US, xFmt, t0 + range * k / X_TICKS);
            g2.setColor(Color.DARK_GRAY);
            g2.drawString(label, x - fm.stringWidth(label) / 2, pad + h + 18);
        }

        // сами оси
        g2.setColor(Color.GRAY);
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawLine(pad, pad, pad, pad + h);
        g2.drawLine(pad, pad + h, pad + w, pad + h);

        // названия осей
        g2.setColor(Color.DARK_GRAY);
        g2.drawString("Численность, чел.", pad, pad - 12);
        String xTitle = "Время t";
        g2.drawString(xTitle, pad + w / 2 - fm.stringWidth(xTitle) / 2, pad + h + 38);
    }

    /** Округляет верх оси вверх так, чтобы шаг сетки был «круглым» (1, 2, 2.5, 5 · 10^k). */
    private static double niceMax(double max) {
        double raw = max / Y_TICKS;
        double mag = Math.pow(10, Math.floor(Math.log10(raw)));
        double norm = raw / mag;
        double nice = norm <= 1 ? 1 : norm <= 2 ? 2 : norm <= 2.5 ? 2.5 : norm <= 5 ? 5 : 10;
        return nice * mag * Y_TICKS;
    }

    private void drawSeries(Graphics2D g2, List<TrendSample> data,
                            int pad, int w, int h, double maxY, int idx) {
        Color[] colors = {Color.BLUE, Color.ORANGE, Color.RED, new Color(0, 150, 0)};
        g2.setColor(colors[idx]);
        g2.setStroke(new BasicStroke(2f));
        int prevX = -1, prevY = -1;
        for (TrendSample s : data) {
            double v = switch (idx) {
                case 0 -> s.s();
                case 1 -> s.e();
                case 2 -> s.i();
                default -> s.r();
            };
            int x = pad + (int)(w * (s.time() - t0) / (t1 - t0));
            int y = pad + h - (int)(h * v / maxY);
            if (prevX >= 0) g2.drawLine(prevX, prevY, x, y);
            prevX = x;
            prevY = y;
        }
    }
}