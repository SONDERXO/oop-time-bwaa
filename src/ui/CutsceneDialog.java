package ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import javax.swing.*;

import core.GameManager;
import pet.Hamster;

public class CutsceneDialog extends JDialog {
    private int scene = 0;
    private final JLabel imageLabel = new JLabel();
    private final JTextArea text = new JTextArea();
    private final JButton next = PixelAssets.primaryButton("NEXT", 160, 44);
    private final JTextField nameField = new JTextField("Bwaa");

    private static final String[] TITLES = {
        "Scene 1: The Invention",
        "Scene 2: The Problem",
        "Scene 3: Meet Your Pet",
        "Scene 4: The Catch"
    };
    private static final String[] LINES = {
        "A brilliant scientist builds a strange happiness-powered machine.",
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
        setLayout(new BorderLayout());
        getContentPane().setBackground(PixelAssets.DEEP);
        setSize(860, 620);
        setLocationRelativeTo(owner);
        setResizable(false);

        imageLabel.setHorizontalAlignment(SwingConstants.CENTER);
        imageLabel.setBorder(BorderFactory.createEmptyBorder(16,16,8,16));
        add(imageLabel, BorderLayout.NORTH);

        JPanel bottom = new JPanel(null);
        bottom.setPreferredSize(new Dimension(860, 170));
        bottom.setBackground(PixelAssets.NAVY);
        bottom.setBorder(BorderFactory.createMatteBorder(4,0,0,0, PixelAssets.OUTLINE));
        add(bottom, BorderLayout.CENTER);

        text.setFont(PixelAssets.loadFont(11f));
        text.setForeground(PixelAssets.CLOUD);
        text.setOpaque(false);
        text.setEditable(false);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        text.setBounds(24, 18, 620, 90);
        bottom.add(text);

        JLabel nameLbl = new JLabel("PET NAME:");
        nameLbl.setFont(PixelAssets.loadFont(10f));
        nameLbl.setForeground(PixelAssets.YELLOW);
        nameLbl.setBounds(24, 118, 120, 24);
        nameLbl.setVisible(false);
        bottom.add(nameLbl);

        nameField.setBounds(140, 112, 180, 34);
        nameField.setFont(PixelAssets.loadFont(10f));
        nameField.setBackground(PixelAssets.SLATE);
        nameField.setForeground(PixelAssets.CLOUD);
        nameField.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(PixelAssets.OUTLINE,3), BorderFactory.createEmptyBorder(4,8,4,8)));
        nameField.setVisible(false);
        bottom.add(nameField);

        next.setBounds(660, 102, 160, 44);
        bottom.add(next);

        this.nameLabelRef = nameLbl;
        next.addActionListener(e -> {
            if (scene < 3) {
                scene++;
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
    }

    private JLabel nameLabelRef;
    private void renderScene() {
        BufferedImage img = PixelAssets.image(IMAGES[scene]);
        if (img != null) {
            imageLabel.setIcon(new ImageIcon(PixelAssets.scaleNearest(img, 768, 432)));
        } else {
            imageLabel.setIcon(null);
            imageLabel.setText(TITLES[scene]);
        }
        text.setText(TITLES[scene] + "\n\n" + LINES[scene]);
        boolean last = scene == 3;
        next.setText(last ? "START GAME" : "NEXT");
        nameField.setVisible(last);
        if (nameLabelRef != null) nameLabelRef.setVisible(last);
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
