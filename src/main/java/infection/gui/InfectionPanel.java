package infection.gui;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class InfectionPanel
        extends JPanel {
    private double currentFraction = 0;
    private double maxFraction = 0;
    private final List<Double> history = new ArrayList<>();

    private final double warnThreshold;
    private final double alarmThreshold;

    public InfectionPanel(double warnThreshold, double alarmThreshold) {
        this.warnThreshold = warnThreshold;
        this.alarmThreshold = alarmThreshold;
        setPreferredSize(new Dimension(950, 130));
        setBackground(Color.WHITE);
    }

    public void acceptValue(double infected, double total) {
        if (total <= 0) return;
        currentFraction = infected / total;
        maxFraction = Math.max(maxFraction, currentFraction);
        history.add(currentFraction);
        if (history.size() > 5000) history.remove(0);
        repaint();
    }

    public double getCurrentFraction() { return currentFraction; }
    public double getMaxFraction()     { return maxFraction; }
    public List<Double> getHistory()   { return new ArrayList<>(history); }

    public void reset() {
        currentFraction = 0;
        maxFraction = 0;
        history.clear();
        repaint();
    }

    private Color zoneColor(double v) {
        if (v >= alarmThreshold) return new Color(220, 50, 50);
        if (v >= warnThreshold)  return new Color(230, 190, 0);
        return new Color(60, 170, 60);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int pad = 20;
        int barW = getWidth() - 2 * pad;
        int barH = 40;
        int y = 50;

        g2.setColor(new Color(230, 230, 230));
        g2.fillRoundRect(pad, y, barW, barH, 10, 10);

        int fillW = (int)(barW * Math.min(1.0, currentFraction));
        g2.setColor(zoneColor(currentFraction));
        g2.fillRoundRect(pad, y, fillW, barH, 10, 10);

        int maxX = pad + (int)(barW * Math.min(1.0, maxFraction));
        g2.setColor(Color.RED);
        g2.setStroke(new BasicStroke(2));
        g2.drawLine(maxX, y - 6, maxX, y + barH + 6);

        g2.setColor(Color.BLACK);
        g2.setFont(new Font("SansSerif", Font.PLAIN, 12));
        g2.drawString(String.format("Доля инфицированных: %.2f%%", currentFraction * 100),
                pad, y - 12);
        g2.drawString(String.format("максимум: %.2f%%", maxFraction * 100),
                pad + barW - 180, y - 12);

        g2.setColor(new Color(60, 170, 60));
        g2.drawString("Безопасно", pad + Math.max(5, (int)(barW * warnThreshold) / 2 - 50), y + barH + 18);
        g2.setColor(new Color(200, 160, 0));
        g2.drawString("Предупреждение!", pad + (int)(barW * warnThreshold), y + barH + 18);
        g2.setColor(new Color(220, 50, 50));
        g2.drawString("Опасность!", pad + (int)(barW * alarmThreshold), y + barH + 18);
    }
}