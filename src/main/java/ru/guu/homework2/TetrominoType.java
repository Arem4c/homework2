package ru.guu.homework2;

/**
 * Семь тетромино. Каждая фигура задана четырьмя клетками в квадрате 4×4.
 * Поворот на 90 градусов по часовой стрелке: (x, y) -> (3 - y, x).
 */
public enum TetrominoType {
    I(new int[][]{{0, 1}, {1, 1}, {2, 1}, {3, 1}}),
    O(new int[][]{{1, 1}, {2, 1}, {1, 2}, {2, 2}}),
    T(new int[][]{{1, 1}, {0, 2}, {1, 2}, {2, 2}}),
    S(new int[][]{{1, 1}, {2, 1}, {0, 2}, {1, 2}}),
    Z(new int[][]{{0, 1}, {1, 1}, {1, 2}, {2, 2}}),
    J(new int[][]{{0, 1}, {0, 2}, {1, 2}, {2, 2}}),
    L(new int[][]{{2, 1}, {0, 2}, {1, 2}, {2, 2}});

    private final int[][] baseCells;

    TetrominoType(int[][] baseCells) {
        this.baseCells = baseCells;
    }

    /** Координаты четырёх клеток фигуры для поворота 0..3. */
    public int[][] getCells(int rotation) {
        int normalized = Math.floorMod(rotation, 4);
        int[][] cells = copy(baseCells);
        for (int step = 0; step < normalized; step++) {
            int[][] rotated = new int[cells.length][2];
            for (int i = 0; i < cells.length; i++) {
                rotated[i][0] = 3 - cells[i][1];
                rotated[i][1] = cells[i][0];
            }
            cells = rotated;
        }
        return cells;
    }

    private static int[][] copy(int[][] source) {
        int[][] result = new int[source.length][2];
        for (int i = 0; i < source.length; i++) {
            result[i][0] = source[i][0];
            result[i][1] = source[i][1];
        }
        return result;
    }
}
