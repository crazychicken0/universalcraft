package dev.universalcraft.loader;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

/**
 * The start-up window, run in a JVM of its own ({@code PopupWindow <model file>}) so that the game's JVM never starts
 * the window toolkit. The answer is the exit code (see {@link Popup#choice}); 3 means no window could be shown.
 * {@code PopupWindow <model file> <png>} draws the panel to a picture without opening anything.
 */
public final class PopupWindow {
    static final int WIDTH = 660, HEIGHT = 520;

    public static void main(String[] args) throws Exception {
        Popup.Model model = Popup.Model.of(Files.readAllLines(Paths.get(args[0]), StandardCharsets.UTF_8));
        if (args.length > 1) {
            System.setProperty("java.awt.headless", "true");
            look();
            JPanel panel = panel(model, new JCheckBox(), c -> { });
            panel.setSize(WIDTH, HEIGHT);
            layout(panel);
            BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = image.createGraphics();
            panel.printAll(g);
            g.dispose();
            ImageIO.write(image, "png", new File(args[1]));
            System.exit(0);
        }
        if (GraphicsEnvironment.isHeadless()) System.exit(3);
        try {
            SwingUtilities.invokeAndWait(() -> show(model));
        } catch (Throwable e) {
            e.printStackTrace();
            System.exit(3);
        }
    }

    private static void show(Popup.Model model) {
        look();
        JFrame frame = new JFrame("UniversalCraft");
        JCheckBox remember = new JCheckBox();
        frame.setContentPane(panel(model, remember, c -> System.exit(c == Popup.Choice.QUIT ? 12
                : (c == Popup.Choice.LOAD_ANYWAY ? 10 : 11) + (remember.isSelected() ? 10 : 0))));
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                System.exit(12);
            }
        });
        frame.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        frame.setSize(WIDTH + 16, HEIGHT + 40);
        frame.setMinimumSize(new Dimension(520, 360));
        frame.setLocationRelativeTo(null);
        frame.setAlwaysOnTop(true);
        frame.setVisible(true);
        frame.toFront();
    }

    private static void look() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            // the default look works too
        }
    }

    private static void layout(Container c) {
        c.doLayout();
        for (Component child : c.getComponents()) if (child instanceof Container inner) layout(inner);
    }

    private static JTextArea text(String value, Font font) {
        JTextArea area = new JTextArea(value);
        area.setEditable(false);
        area.setFocusable(false);
        area.setOpaque(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(font);
        area.setAlignmentX(Component.LEFT_ALIGNMENT);
        area.setSize(WIDTH - 70, Short.MAX_VALUE);
        Dimension size = area.getPreferredSize();
        area.setPreferredSize(new Dimension(WIDTH - 70, size.height));
        area.setMaximumSize(new Dimension(WIDTH - 70, size.height));
        return area;
    }

    static JPanel panel(Popup.Model model, JCheckBox remember, java.util.function.Consumer<Popup.Choice> answer) {
        Font base = UIManager.getFont("Label.font");
        if (base == null) base = new Font(Font.SANS_SERIF, Font.PLAIN, 12);
        Font plain = base.deriveFont(13f), bold = base.deriveFont(Font.BOLD, 14f);

        JPanel list = new JPanel();
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
        list.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        list.setBackground(Color.WHITE);
        for (Popup.Section s : model.sections()) {
            list.add(text(s.title(), bold));
            for (String line : s.lines()) list.add(text(line, plain));
            list.add(Box.createVerticalStrut(12));
        }
        JScrollPane scroll = new JScrollPane(list, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED, ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.getViewport().setBackground(Color.WHITE);

        JButton anyway = new JButton("Load Anyway"), without = new JButton("Start Without These Mods"), quit = new JButton("Quit");
        JButton report = new JButton("Open Full Report");
        anyway.setEnabled(model.canLoadAnyway());
        anyway.addActionListener(e -> answer.accept(Popup.Choice.LOAD_ANYWAY));
        without.addActionListener(e -> answer.accept(Popup.Choice.WITHOUT));
        quit.addActionListener(e -> answer.accept(Popup.Choice.QUIT));
        report.setEnabled(!model.report().isEmpty() && new File(model.report()).isFile());
        report.addActionListener(e -> {
            try {
                Desktop.getDesktop().open(new File(model.report()));
            } catch (Exception x) {
                JOptionPane.showMessageDialog(report, "The report is at " + model.report());
            }
        });
        remember.setText("Don't ask again for these mods");

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        buttons.add(anyway);
        buttons.add(without);
        buttons.add(quit);
        JPanel reportRow = new JPanel(new BorderLayout());
        reportRow.add(remember, BorderLayout.WEST);
        reportRow.add(report, BorderLayout.EAST);
        JPanel south = new JPanel(new BorderLayout(0, 8));
        south.add(reportRow, BorderLayout.NORTH);
        south.add(buttons, BorderLayout.SOUTH);

        JPanel out = new JPanel(new BorderLayout(0, 10));
        out.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        out.add(text("Some mods have problems. Load them anyway, or start the game without them? "
                + "A mod that needs a mod left out is left out too.", plain), BorderLayout.NORTH);
        out.add(scroll, BorderLayout.CENTER);
        out.add(south, BorderLayout.SOUTH);
        return out;
    }
}
