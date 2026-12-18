package ru.guu.homework2;

import java.util.ArrayList;
import java.util.List;

/**
 * Неизменяемое положение фигуры на поле: тип, координаты левого верхнего угла
 * квадрата 4×4 и номер поворота. Абсолютные клетки вычисляются по типу.
 */
public final class Tetromino {
    private final TetrominoType type;
    private final int x;
    private final int y;
    private final int rotation;

    public Tetromino(TetrominoType type, int x, int y, int rotation) {
        if (type == null) {
            throw new IllegalArgumentException("Тип фигуры не может быть null");
        }
        this.type = type;
        this.x = x;
        this.y = y;
        this.rotation = Math.floorMod(rotation, 4);
    }

    public TetrominoType getType() {
        return type;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public int getRotation() {
        return rotation;
    }

    /** Абсолютные клетки фигуры на поле. */
    public List<Cell> getCells() {
        int[][] relative = type.getCells(rotation);
        List<Cell> cells = new ArrayList<>(4);
        for (int[] cell : relative) {
            cells.add(new Cell(x + cell[0], y + cell[1]));
        }
        return List.copyOf(cells);
    }

    public Tetromino moved(int dx, int dy) {
        return new Tetromino(type, x + dx, y + dy, rotation);
    }

    /** Поворот на 90 градусов по часовой стрелке без сдвигов (wall kick не используется). */
    public Tetromino rotatedClockwise() {
        return new Tetromino(type, x, y, rotation + 1);
    }

    @Override
    public String toString() {
        return type + "(" + x + "," + y + "), rotation=" + rotation;
    }

    /** Координаты одной клетки поля. */
    public record Cell(int x, int y) {
    }
}
