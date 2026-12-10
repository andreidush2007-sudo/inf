package infection.gui;

import infection.trend.TrendCollector;
import infection.trend.TrendSample;

import javax.swing.*;
import java.awt.*;
import java.util.List;
import java.util.Set;

public class TrendChartPanel extends JPanel {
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
        if (w <= 0 || h <= 0) return;

        // Оси
        g2.setColor(Color.GRAY);
        g2.drawLine(pad, pad, pad, pad + h);
        g2.drawLine(pad, pad + h, pad + w, pad + h);

        List<TrendSample> data = collector.getSamplesForPeriod(t0, t1);
        if (data.isEmpty()) {
            g2.setColor(Color.DARK_GRAY);
            g2.drawString("Нет данных за выбранный период", pad + 10, pad + 20);
            return;
        }

        double maxY = 0;
        for (TrendSample s : data) {
            maxY = Math.max(maxY, Math.max(Math.max(s.s(), s.e()), Math.max(s.i(), s.r())));
        }
        if (maxY <= 0) maxY = 1;

        Set<TrendCollector.Param> sel = collector.getSelected();
        if (sel.contains(TrendCollector.Param.S)) drawSeries(g2, data, pad, w, h, maxY, 0);
        if (sel.contains(TrendCollector.Param.E)) drawSeries(g2, data, pad, w, h, maxY, 1);
        if (sel.contains(TrendCollector.Param.I)) drawSeries(g2, data, pad, w, h, maxY, 2);
        if (sel.contains(TrendCollector.Param.R)) drawSeries(g2, data, pad, w, h, maxY, 3);

        // Легенда
        g2.setFont(new Font("SansSerif", Font.BOLD, 13));
        int lx = pad + 8, ly = pad + 8;
        if (sel.contains(TrendCollector.Param.S)) { g2.setColor(Color.BLUE);              g2.drawString("S", lx, ly); lx += 30; }
        if (sel.contains(TrendCollector.Param.E)) { g2.setColor(Color.ORANGE);            g2.drawString("E", lx, ly); lx += 30; }
        if (sel.contains(TrendCollector.Param.I)) { g2.setColor(Color.RED);               g2.drawString("I", lx, ly); lx += 30; }
        if (sel.contains(TrendCollector.Param.R)) { g2.setColor(new Color(0, 150, 0));    g2.drawString("R", lx, ly); }

        // Ось X подпись
        g2.setColor(Color.GRAY);
        g2.drawString(String.format("t = %.1f", t0), pad, pad + h + 25);
        g2.drawString(String.format("t = %.1f", t1), pad + w - 40, pad + h + 25);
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