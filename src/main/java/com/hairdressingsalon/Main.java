package com.hairdressingsalon;

import com.hairdressingsalon.models.World;
import com.hairdressingsalon.models.Organism;
import com.hairdressingsalon.models.plants.Grass;
import com.hairdressingsalon.models.herbivores.Rabbit;
import com.hairdressingsalon.models.predators.Wolf;

import javax.swing.*;
import java.awt.*;

public class Main {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            int w = 40;
            int h = 30;

            World world = new World(w, h);
            world.randomFill(0.30); // 30% клеток заняты кем-то

            JFrame frame = new JFrame("Play in Life");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

            WorldPanel panel = new WorldPanel(world);
            frame.add(panel, BorderLayout.CENTER);

            // Небольшая панелька со статистикой
            InfoPanel infoPanel = new InfoPanel(world);
            frame.add(infoPanel, BorderLayout.SOUTH);

            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);

            Timer timer = new Timer(300, e -> {
                world.step();
                infoPanel.updateLabels();
                panel.repaint();
            });
            timer.start();
        });
    }

    // Панель, которая рисует клеточный мир
    private static class WorldPanel extends JPanel {
        private final World world;
        private final int cellSize = 20; // размер клетки в пикселях

        public WorldPanel(World world) {
            this.world = world;
            setBackground(Color.BLACK);
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(
                    world.getWidth() * cellSize,
                    world.getHeight() * cellSize
            );
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);

            for (int y = 0; y < world.getHeight(); y++) {
                for (int x = 0; x < world.getWidth(); x++) {
                    Organism o = world.getOrganism(x, y);

                    if (o == null) {
                        g.setColor(Color.DARK_GRAY);          // пустая клетка
                    } else if (o instanceof Grass) {
                        g.setColor(new Color(0, 180, 0));     // трава
                    } else if (o instanceof Rabbit) {
                        g.setColor(Color.WHITE);              // заяц
                    } else if (o instanceof Wolf) {
                        g.setColor(Color.RED);                // волк
                    } else {
                        g.setColor(Color.LIGHT_GRAY);
                    }

                    int px = x * cellSize;
                    int py = y * cellSize;

                    g.fillRect(px, py, cellSize, cellSize);

                    // Сетка
                    g.setColor(Color.BLACK);
                    g.drawRect(px, py, cellSize, cellSize);
                }
            }
        }
    }

    // Нижняя панелька со счетчиками
    private static class InfoPanel extends JPanel {
        private final World world;
        private final JLabel grassLabel = new JLabel();
        private final JLabel rabbitLabel = new JLabel();
        private final JLabel wolfLabel = new JLabel();

        public InfoPanel(World world) {
            this.world = world;
            setLayout(new FlowLayout(FlowLayout.LEFT));

            add(grassLabel);
            add(new JLabel(" | "));
            add(rabbitLabel);
            add(new JLabel(" | "));
            add(wolfLabel);

            updateLabels();
        }

        public void updateLabels() {
            grassLabel.setText("Grass: " + world.countGrass());
            rabbitLabel.setText("Rabbits: " + world.countRabbits());
            wolfLabel.setText("Wolves: " + world.countWolves());
        }
    }
}
