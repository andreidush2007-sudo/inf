package infection;

import infection.gui.InfectionPanel;
import infection.gui.TrendChartPanel;
import infection.model.*;
import infection.trend.TrendCollector;

import javax.swing.*;
import java.awt.*;
import java.util.EnumSet;
import java.util.Set;

public class Main {

    public static void main(String[] args) { SwingUtilities.invokeLater(Main::buildUI); }

    private static void buildUI() {
        InfectionParams params = new InfectionParams(0.3, 0.2, 0.1,990, 20, 50, 0, 200.0);
        double dt = 0.05;
        double simSpeed = 5.0;

        InfectionModel model = new InfectionModel(params, dt, simSpeed);
        TrendCollector collector = new TrendCollector(0.5);
        InfectionPanel indicator = new InfectionPanel(0.10, 0.25);
        TrendChartPanel chart = new TrendChartPanel(collector);

        JFrame frame = new JFrame("SEIR с логистическим насыщением");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLayout(new BorderLayout());

        JPanel top = new JPanel(new GridLayout(2, 4, 8, 6));
        top.setBorder(BorderFactory.createTitledBorder("Параметры модели"));

        JSlider betaSlider  = makeSlider(1, 100, 30);    // 0.01..1.00
        JSlider alphaSlider = makeSlider(1, 100, 20);    // 0.01..1.00
        JSlider gammaSlider = makeSlider(1, 100, 10);    // 0.01..1.00
        JSlider capSlider   = makeSlider(10, 1000, 200); // 10..1000

        JLabel betaLbl  = new JLabel("β = 0.30");
        JLabel alphaLbl = new JLabel("α = 0.20");
        JLabel gammaLbl = new JLabel("γ = 0.10");
        JLabel capLbl   = new JLabel("K = 200");

        betaSlider.addChangeListener(e -> {
            double v = betaSlider.getValue() / 100.0;
            betaLbl.setText(String.format("β = %.2f", v));
            model.setParams(model.getParams().withBeta(v));
        });
        alphaSlider.addChangeListener(e -> {
            double v = alphaSlider.getValue() / 100.0;
            alphaLbl.setText(String.format("α = %.2f", v));
            model.setParams(model.getParams().withAlpha(v));
        });
        gammaSlider.addChangeListener(e -> {
            double v = gammaSlider.getValue() / 100.0;
            gammaLbl.setText(String.format("γ = %.2f", v));
            model.setParams(model.getParams().withGamma(v));
        });
        capSlider.addChangeListener(e -> {
            int v = capSlider.getValue();
            capLbl.setText("K = " + v);
            model.setCapacity(v);
        });

        top.add(betaLbl);  top.add(betaSlider);
        top.add(alphaLbl); top.add(alphaSlider);
        top.add(gammaLbl); top.add(gammaSlider);
        top.add(capLbl);   top.add(capSlider);

        JPanel center = new JPanel(new BorderLayout());
        center.add(indicator, BorderLayout.NORTH);
        center.add(chart, BorderLayout.CENTER);

        JPanel south = new JPanel(new BorderLayout());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));

        JButton startBtn = new JButton("Старт");
        JButton stopBtn  = new JButton("Стоп");
        JButton resetBtn = new JButton("Сброс");
        JButton clearTrendBtn = new JButton("Очистить тренды");

        startBtn.addActionListener(e -> model.start());
        stopBtn.addActionListener(e -> model.stop());
        resetBtn.addActionListener(e -> {
            model.reset();
            collector.clear();
            indicator.reset();
            chart.repaint();
        });
        clearTrendBtn.addActionListener(e -> {
            collector.clear();
            chart.repaint();
        });
        String initialStatusText = String.format(
                "t=0.0  S=%.0f  E=%.0f  I=%.0f  R=%.0f   K=%.0f",
                params.s0(), params.e0(), params.i0(), params.r0(), params.capacity()
        );
        JLabel status = new JLabel(initialStatusText);
        status.setBorder(BorderFactory.createEmptyBorder(0, 15, 0, 0));

        buttons.add(startBtn);
        buttons.add(stopBtn);
        buttons.add(resetBtn);
        buttons.add(clearTrendBtn);
        buttons.add(status);

        JPanel trendSelect = new JPanel(new FlowLayout(FlowLayout.LEFT));
        trendSelect.setBorder(BorderFactory.createTitledBorder("Тренды на графике"));
        JCheckBox sBox = new JCheckBox("S", true);
        JCheckBox eBox = new JCheckBox("E", true);
        JCheckBox iBox = new JCheckBox("I", true);
        JCheckBox rBox = new JCheckBox("R", true);
        Runnable updateSelected = () -> {
            Set<TrendCollector.Param> sel = EnumSet.noneOf(TrendCollector.Param.class);
            if (sBox.isSelected()) sel.add(TrendCollector.Param.S);
            if (eBox.isSelected()) sel.add(TrendCollector.Param.E);
            if (iBox.isSelected()) sel.add(TrendCollector.Param.I);
            if (rBox.isSelected()) sel.add(TrendCollector.Param.R);
            collector.setSelected(sel);
            chart.repaint();
        };
        sBox.addActionListener(e -> updateSelected.run());
        eBox.addActionListener(e -> updateSelected.run());
        iBox.addActionListener(e -> updateSelected.run());
        rBox.addActionListener(e -> updateSelected.run());
        trendSelect.add(sBox);
        trendSelect.add(eBox);
        trendSelect.add(iBox);
        trendSelect.add(rBox);

        south.add(buttons, BorderLayout.NORTH);
        south.add(trendSelect, BorderLayout.SOUTH);

        frame.add(top, BorderLayout.NORTH);
        frame.add(center, BorderLayout.CENTER);
        frame.add(south, BorderLayout.SOUTH);

        model.addListener(collector);
        model.addListener(new ModelListener() {
            @Override
            public void onTick(InfectionState s) {
                SwingUtilities.invokeLater(() -> {
                    indicator.acceptValue(s.i(), s.n());
                    double t1 = Math.max(20, s.time());
                    double t0 = Math.max(0, t1 - 100);
                    chart.setPeriod(t0, t1);

                    double cap = model.getParams().capacity();
                    String capStr = Double.isFinite(cap) ? String.format("%.0f", cap) : "∞";
                    status.setText(String.format(
                            "t=%.1f  S=%.0f  E=%.0f  I=%.0f  R=%.0f   K=%s",
                            s.time(), s.s(), s.e(), s.i(), s.r(), capStr));
                });
            }

            @Override
            public void onEvent(String message) {
                SwingUtilities.invokeLater(() -> System.out.println(message));
            }
        });

        frame.setSize(1050, 800);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private static JSlider makeSlider(int min, int max, int value) {
        JSlider s = new JSlider(min, max, value);
        s.setPaintTicks(true);
        s.setPaintLabels(false);
        return s;
    }
}