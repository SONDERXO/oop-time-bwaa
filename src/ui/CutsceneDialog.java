package ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import javax.swing.*;

import core.GameManager;
import pet.Hamster;

public class CutsceneDialog extends JDialog {
    private static final int W = 1280;
    private static final int H = 720;

    private int scene = 0;
    private final JLabel imageLabel = new JLabel();
    private final JTextArea titleText = new JTextArea();
    private final JTextArea bodyText = new JTextArea();
    private final JButton next = PixelAssets.primaryButton("NEXT  >", 180, 48);
    private final JTextField nameField = new JTextField("Bwaa");
    private final JLabel nameLabel = new JLabel("PET NAME");
    private final JLabel hintLabel = new JLabel("Press NEXT to continue");

    private static final String[] TITLES = {
        "SCENE 1: THE INVENTION",
        "SCENE 2: THE PROBLEM",
        "SCENE 3: MEET YOUR PET",
        "SCENE 4: THE CATCH"
    };
    private static final String[] LINES = {
        "A brilliant scientist builds a strange happiness-powered machine in the lab.",
        "But there is a problem... the machine only runs when a pet is happy!",
        "Meet your hamster. Keep it cheerful and the lab stays powered.",
        "Complete tasks to earn rewards. Miss them, and trouble hits the hamster. Name your pet to begin!"
    };
    private static final String[] IMAGES = {
        "assets/cutscenes/scene1_invention.png",
        "assets/cutscenes/scene2_problem.png",
        "assets/cutscenes/scene3_meet_pet.png",
        "assets/cutscenes/scene4_catch.png"
    };

    public CutsceneDialog(Window owner, final GameManager gm) {
        super(owner, "Opening Cutscene", ModalityType.APPLICATION_MODAL);
        JPanel root = new JPanel(null);
        root.setBackground(PixelAssets.DEEP);
        root.setPreferredSize(new Dimension(W, H));
        setContentPane(root);
        setResizable(false);

        imageLabel.setBounds(0, 0, W, 552);
        imageLabel.setHorizontalAlignment(SwingConstants.CENTER);
        imageLabel.setVerticalAlignment(SwingConstants.TOP);
        imageLabel.setOpaque(true);
        imageLabel.setBackground(PixelAssets.SLATE);
        root.add(imageLabel);

        // Dialogue box area (matches app width)
        JPanel bottom = PixelAssets.panel(PixelAssets.NAVY, 4, 0);
        bottom.setLayout(null);
        bottom.setBounds(24, 568, 1232, 132);
        bottom.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(PixelAssets.OUTLINE, 4),
                BorderFactory.createEmptyBorder(0,0,0,0)));
        root.add(bottom);

        titleText.setFont(PixelAssets.loadFont(12f));
        titleText.setForeground(PixelAssets.YELLOW);
        titleText.setOpaque(false);
        titleText.setEditable(false);
        titleText.setFocusable(false);
        titleText.setBorder(BorderFactory.createEmptyBorder());
        titleText.setBounds(24, 16, 860, 24);
        bottom.add(titleText);

        bodyText.setFont(PixelAssets.loadFont(10f));
        bodyText.setForeground(PixelAssets.CLOUD);
        bodyText.setOpaque(false);
        bodyText.setEditable(false);
        bodyText.setFocusable(false);
        bodyText.setLineWrap(true);
        bodyText.setWrapStyleWord(true);
        bodyText.setBorder(BorderFactory.createEmptyBorder());
        bodyText.setBounds(24, 48, 860, 58);
        bottom.add(bodyText);

        nameLabel.setFont(PixelAssets.loadFont(9f));
        nameLabel.setForeground(PixelAssets.LIME);
        nameLabel.setBounds(920, 18, 120, 16);
        bottom.add(nameLabel);

        nameField.setBounds(920, 40, 280, 38);
        nameField.setFont(PixelAssets.loadFont(11f));
        nameField.setBackground(PixelAssets.SLATE);
        nameField.setForeground(PixelAssets.CLOUD);
        nameField.setCaretColor(PixelAssets.CLOUD);
        nameField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(PixelAssets.OUTLINE, 3),
                BorderFactory.createEmptyBorder(4, 10, 4, 10)));
        bottom.add(nameField);

        hintLabel.setFont(PixelAssets.loadFont(8f));
        hintLabel.setForeground(PixelAssets.MIST);
        hintLabel.setBounds(24, 106, 300, 14);
        bottom.add(hintLabel);

        next.setBounds(1020, 86, 180, 38);
        bottom.add(next);

        next.addActionListener(e -> {
            if (scene < 3) {
                scene++;
                AudioManager.playClick();
                renderScene();
            } else {
                String name = nameField.getText() == null ? "Bwaa" : nameField.getText().trim();
                if (name.isEmpty()) name = "Bwaa";
                if (gm != null && gm.getPet() instanceof Hamster) {
                    try { ((Hamster) gm.getPet()).setName(name); } catch (Exception ignored) {}
                }
                AudioManager.playClick();
                dispose();
            }
        });

        renderScene();
        pack();
        setLocationRelativeTo(owner);
    }

    private void renderScene() {
        BufferedImage img = PixelAssets.image(IMAGES[scene]);
        if (img != null) {
            imageLabel.setIcon(new ImageIcon(PixelAssets.scaleNearest(img, W, 552)));
            imageLabel.setText(null);
        } else {
            imageLabel.setIcon(null);
            imageLabel.setText(TITLES[scene]);
        }
        titleText.setText(TITLES[scene]);
        bodyText.setText(LINES[scene]);
        boolean last = scene == 3;
        next.setText(last ? "START GAME" : "NEXT  >");
        nameField.setVisible(last);
        nameLabel.setVisible(last);
        hintLabel.setText(last ? "Choose a name, then start." : "Scene " + (scene + 1) + " / 4");
        if (last) {
            nameField.requestFocusInWindow();
            nameField.selectAll();
        }
    }

    public static void showOnOpen(Window owner, GameManager gm, java.io.File saveFile) {
        CutsceneDialog d = new CutsceneDialog(owner, gm);
        // Pre-fill existing pet name when save exists
        if (saveFile != null && saveFile.exists() && gm != null && gm.getPet() instanceof Hamster) {
            try {
                String n = ((Hamster) gm.getPet()).getName();
                if (n != null && !n.trim().isEmpty()) d.nameField.setText(n.trim());
            } catch (Exception ignored) {}
        }
        d.setVisible(true);
    }
}
