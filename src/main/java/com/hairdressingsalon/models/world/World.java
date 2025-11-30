package com.hairdressingsalon.models;

import com.hairdressingsalon.models.herbivores.Rabbit;
import com.hairdressingsalon.models.plants.Grass;
import com.hairdressingsalon.models.predators.Wolf;

import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class World {

    private final int width;
    private final int height;
    private final Random random = new Random();

    private Organism[][] grid;

    private static final double GRASS_GROW_PROB = 0.02;

    private static final double RABBIT_REPRODUCE_PROB = 0.7;

    private static final double WOLF_REPRODUCE_PROB = 0.2;

    public World(int width, int height) {
        this.width = width;
        this.height = height;
        this.grid = new Organism[height][width];
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public Organism getOrganism(int x, int y) {
        return grid[y][x];
    }

    /**
     * Заполняем мир случайно: каждая клетка с вероятностью density
     * становится либо травой, либо зайцем, либо волком (равновероятно).
     */
    public void randomFill(double density) {
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (random.nextDouble() < density) {
                    int r = random.nextInt(3);
                    switch (r) {
                        case 0 -> grid[y][x] = new Grass();
                        case 1 -> grid[y][x] = new Rabbit();
                        case 2 -> grid[y][x] = new Wolf();
                    }
                } else {
                    grid[y][x] = null;
                }
            }
        }
    }

    /**
     * Один шаг симуляции.
     */
    public void step() {
        Organism[][] next = new Organism[height][width];
        boolean[][] processed = new boolean[height][width];

        // --- 1) обрабатываем животных (зайцы и волки) ---
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (processed[y][x]) continue;
                Organism o = grid[y][x];
                if (o == null) continue;

                if (o instanceof Rabbit rabbit) {
                    processRabbit(x, y, rabbit, next, processed);
                } else if (o instanceof Wolf wolf) {
                    processWolf(x, y, wolf, next, processed);
                }
            }
        }

        // --- 2) обрабатываем траву (которая не была съедена/перезаписана) ---
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                Organism o = grid[y][x];
                if (o instanceof Grass) {
                    // Копируем траву только если туда никто не встал
                    if (next[y][x] == null) {
                        next[y][x] = o;
                    }
                }
            }
        }

        // --- 3) рост новой травы на пустых клетках ---
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (next[y][x] == null && random.nextDouble() < GRASS_GROW_PROB) {
                    next[y][x] = new Grass();
                }
            }
        }

        // заменяем старую сетку новой
        grid = next;
    }

    // ================== ЛОГИКА ЗАЙЦА ==================

    private void processRabbit(int x, int y, Rabbit rabbit,
                               Organism[][] next, boolean[][] processed) {

        // 4-соседство: вверх, вниз, влево, вправо
        List<Point> grassNeighbors = new ArrayList<>();
        List<Point> emptyNeighbors = new ArrayList<>();

        for (Point p : getNeighbors(x, y)) {
            int nx = p.x;
            int ny = p.y;

            if (next[ny][nx] != null) {
                // туда уже кто-то встал в этом шаге
                continue;
            }

            Organism target = grid[ny][nx];
            if (target instanceof Grass) {
                grassNeighbors.add(p);
            } else if (target == null) {
                emptyNeighbors.add(p);
            }
        }

        // --- Если рядом есть трава: идём туда, едим, возможно размножаемся ---
        if (!grassNeighbors.isEmpty()) {
            Point target = grassNeighbors.get(random.nextInt(grassNeighbors.size()));
            int nx = target.x;
            int ny = target.y;

            // Заяц переходит на клетку с травой — трава съедена
            next[ny][nx] = new Rabbit();

            // Размножение: с вероятностью RABBIT_REPRODUCE_PROB
            // оставляем зайца в старой клетке, если там ещё пусто
            if (random.nextDouble() < RABBIT_REPRODUCE_PROB && next[y][x] == null) {
                next[y][x] = new Rabbit();
            }

            processed[y][x] = true;
            return;
        }

        // --- Травы рядом нет: просто пытаемся сдвинуться на пустую клетку ---
        if (!emptyNeighbors.isEmpty()) {
            Point target = emptyNeighbors.get(random.nextInt(emptyNeighbors.size()));
            int nx = target.x;
            int ny = target.y;

            next[ny][nx] = rabbit; // можно перенести сам объект, он "бессостояниен"
            processed[y][x] = true;
        } else {
            // никуда не можем пойти — остаёмся на месте
            if (next[y][x] == null) {
                next[y][x] = rabbit;
            }
            processed[y][x] = true;
        }
    }

    // ================== ЛОГИКА ВОЛКА ==================

    private void processWolf(int x, int y, Wolf wolf,
                             Organism[][] next, boolean[][] processed) {

        List<Point> rabbitNeighbors = new ArrayList<>();
        List<Point> moveNeighbors = new ArrayList<>();

        for (Point p : getNeighbors(x, y)) {
            int nx = p.x;
            int ny = p.y;

            if (next[ny][nx] != null) {
                // клетка уже занята кем-то в новом мире
                continue;
            }

            Organism target = grid[ny][nx];

            if (target instanceof Rabbit) {
                rabbitNeighbors.add(p);
            } else if (target == null || target instanceof Grass) {
                // сюда можно просто перейти (пусто или трава)
                moveNeighbors.add(p);
            }
        }

        // --- Если рядом есть заяц: идём, едим, возможно размножаемся ---
        if (!rabbitNeighbors.isEmpty()) {
            Point target = rabbitNeighbors.get(random.nextInt(rabbitNeighbors.size()));
            int nx = target.x;
            int ny = target.y;

            // Волк становится на место зайца (заяц съеден)
            next[ny][nx] = new Wolf(); // ВАЖНО: мы пишем сюда волка → он точно не станет пустым!

            // Размножение волка в старой клетке
            if (random.nextDouble() < WOLF_REPRODUCE_PROB && next[y][x] == null) {
                next[y][x] = new Wolf();
            }

            processed[y][x] = true;
            return;
        }

        // --- Зайцев нет, просто двигаемся (по траве/пустоте) ---
        if (!moveNeighbors.isEmpty()) {
            Point target = moveNeighbors.get(random.nextInt(moveNeighbors.size()));
            int nx = target.x;
            int ny = target.y;

            // ВАЖНО: даже если там была трава, мы всё равно ставим волка.
            next[ny][nx] = new Wolf();

            processed[y][x] = true;
        } else {
            // никуда не можем пойти — остаёмся на месте
            if (next[y][x] == null) {
                next[y][x] = wolf;
            }
            processed[y][x] = true;
        }
    }

    // ================== ВСПОМОГАТЕЛЬНОЕ ==================

    /**
     * 4-соседство (без диагоналей).
     */
    private List<Point> getNeighbors(int x, int y) {
        List<Point> res = new ArrayList<>(4);

        if (x > 0) res.add(new Point(x - 1, y));
        if (x < width - 1) res.add(new Point(x + 1, y));
        if (y > 0) res.add(new Point(x, y - 1));
        if (y < height - 1) res.add(new Point(x, y + 1));

        return res;
    }

    // Не обязательно, но пригодится для дебага/статистики
    public int countGrass() {
        int c = 0;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (grid[y][x] instanceof Grass) c++;
            }
        }
        return c;
    }

    public int countRabbits() {
        int c = 0;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (grid[y][x] instanceof Rabbit) c++;
            }
        }
        return c;
    }

    public int countWolves() {
        int c = 0;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (grid[y][x] instanceof Wolf) c++;
            }
        }
        return c;
    }
}
