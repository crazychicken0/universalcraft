package dev.universalcraft.installer;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.WindowConstants;
import java.awt.BorderLayout;
import java.awt.GraphicsEnvironment;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Double click: a small window. {@code java -jar UniversalCraft-installer.jar --dir <launcher folder>} installs without
 * one. Exit code 0 when installed, 1 when not, 2 for a command line it does not understand.
 */
public final class InstallerMain {
    static final String USAGE = "java -jar UniversalCraft-installer.jar [--dir <Minecraft folder>] [--game-dir <folder for mods and worlds>] [--files-only]\n"
            + "--files-only writes the version file and the loader jar and leaves the launcher's profiles alone.\n"
            + "java -jar UniversalCraft-installer.jar --server <folder>    sets up or updates a dedicated server there.";

    private InstallerMain() { }

    public static void main(String[] args) {
        Path dir = null, game = null, server = null;
        boolean filesOnly = false;
        for (int i = 0; i < args.length; i++) {
            if (args[i].equals("--dir") && i + 1 < args.length) dir = Paths.get(args[++i]);
            else if (args[i].equals("--game-dir") && i + 1 < args.length) game = Paths.get(args[++i]);
            else if (args[i].equals("--files-only")) filesOnly = true;
            else if (args[i].equals("--server") && i + 1 < args.length) server = Paths.get(args[++i]);
            else {
                System.out.println(USAGE);
                System.exit(args[i].equals("--help") ? 0 : 2);
            }
        }
        if (args.length == 0 && !GraphicsEnvironment.isHeadless()) {
            SwingUtilities.invokeLater(InstallerMain::window);
            return;
        }
        if (server != null && (dir != null || game != null || filesOnly)) {
            System.out.println(USAGE);
            System.exit(2);
        }
        try {
            if (server != null) {
                System.out.println(ServerInstaller.install(server, Installer.Info.bundled(), loader(), ServerInstaller.WEB, System.out::println));
                return;
            }
            if (filesOnly) {
                if (dir == null) {
                    System.out.println(USAGE);
                    System.exit(2);
                }
                Installer.Info info = Installer.Info.bundled();
                Installer.writeFiles(dir, info, loader());
                System.out.println("Wrote " + info.versionId() + " into " + dir);
                return;
            }
            System.out.println("Close the Minecraft launcher first: it rewrites its profile file when it closes.");
            System.out.println(run(dir != null ? dir : defaultFolder(), game));
        } catch (IOException e) {
            System.out.println("NOT installed: " + e.getMessage());
            System.exit(1);
        }
    }

    private static byte[] loader() throws IOException {
        try (InputStream in = Installer.resource("loader.jar")) {
            return in.readAllBytes();
        }
    }

    static String run(Path mcDir, Path gameDir) throws IOException {
        Installer.Info info = Installer.Info.bundled();
        Installer.Result r = Installer.install(mcDir, gameDir, info, loader());
        StringBuilder out = new StringBuilder("Installed " + r.versionId() + ".\n");
        if (r.profilesChanged().isEmpty()) out.append("The launcher's profile was already there.\n");
        r.backups().forEach(b -> out.append("Backup of the profile file as it was: ").append(b).append('\n'));
        out.append("Put mods in: ").append(r.gameDir().resolve("mods")).append('\n');
        out.append("Start the Minecraft launcher and choose \"UniversalCraft ").append(info.minecraft()).append("\".");
        return out.toString();
    }

    static Path defaultFolder() {
        String os = System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT);
        String home = System.getProperty("user.home");
        if (os.startsWith("windows")) {
            String appData = System.getenv("APPDATA");
            return appData != null ? Paths.get(appData, ".minecraft") : Paths.get(home, "AppData", "Roaming", ".minecraft");
        }
        if (os.startsWith("mac")) return Paths.get(home, "Library", "Application Support", "minecraft");
        return Paths.get(home, ".minecraft");
    }

    private static void window() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            // the default look works too
        }
        JFrame frame = new JFrame("UniversalCraft installer");
        JTextField dir = new JTextField(defaultFolder().toString(), 36);
        JTextField game = new JTextField(36);
        game.setToolTipText("Left empty: a folder of its own, " + Installer.DEFAULT_GAME_FOLDER + ", inside the Minecraft folder");
        JTextArea status = new JTextArea("Close the Minecraft launcher first.\n"
                + "Game folder left empty: mods and worlds go to \"" + Installer.DEFAULT_GAME_FOLDER + "\" inside the Minecraft folder, apart from your other ones.", 7, 46);
        status.setEditable(false);
        status.setLineWrap(true);
        status.setWrapStyleWord(true);
        JButton install = new JButton("Install");

        JPanel fields = new JPanel(new GridBagLayout());
        row(fields, 0, "Minecraft folder", dir);
        row(fields, 1, "Game folder (optional)", game);

        JPanel out = new JPanel(new BorderLayout(0, 10));
        out.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        out.add(fields, BorderLayout.NORTH);
        out.add(new JScrollPane(status), BorderLayout.CENTER);
        out.add(install, BorderLayout.SOUTH);
        install.addActionListener(e -> {
            install.setEnabled(false);
            try {
                status.setText(run(Paths.get(dir.getText().trim()), game.getText().isBlank() ? null : Paths.get(game.getText().trim())));
            } catch (IOException | RuntimeException x) {
                status.setText("NOT installed: " + x.getMessage());
            }
            install.setEnabled(true);
        });
        frame.setContentPane(out);
        frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private static void row(JPanel panel, int y, String label, JTextField field) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = y;
        c.insets = new Insets(2, 2, 2, 6);
        c.anchor = GridBagConstraints.WEST;
        panel.add(new JLabel(label), c);
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        panel.add(field, c);
        c.weightx = 0;
        JButton browse = new JButton("Browse...");
        browse.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser(field.getText().isBlank() ? defaultFolder().toFile() : new java.io.File(field.getText()));
            chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
            chooser.setFileHidingEnabled(false);
            if (chooser.showOpenDialog(panel) == JFileChooser.APPROVE_OPTION) field.setText(chooser.getSelectedFile().getPath());
        });
        panel.add(browse, c);
    }
}
