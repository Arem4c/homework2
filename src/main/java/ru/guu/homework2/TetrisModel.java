package ru.guu.homework2;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * Модель игры «Тетрис»: поле 10×20, правила падения, поворота, закрепления,
 * удаления заполненных линий, подсчёта очков и состояний партии.
 * Не зависит от JavaFX и не выполняет ввод-вывод.
 */
public class TetrisModel {
    public static final int COLUMNS = 10;
    public static final int ROWS = 20;
    public static final int SCORE_PER_LINE = 100;
    public static final String GAME_OVER_REASON =
            "Новая фигура не помещается в стартовую позицию";

    private final int[][] board;
    private final Random random;
    private GameState state;
    private Tetromino currentPiece;
    private int score;
    private int linesCleared;

    public TetrisModel() {
        this(new Random());
    }

    public TetrisModel(long seed) {
        this(new Random(seed));
    }

    public TetrisModel(Random random) {
        this.random = Objects.requireNonNull(random, "Генератор случайных чисел не может быть null");
        this.board = new int[ROWS][COLUMNS];
        this.state = GameState.WAITING;
    }

    /** Начинает новую партию: очищает поле, счёт, линии и создаёт первую фигуру. */
    public void startNewGame() {
        for (int row = 0; row < ROWS; row++) {
            Arrays.fill(board[row], 0);
        }
        score = 0;
        linesCleared = 0;
        currentPiece = null;
        state = GameState.PLAYING;
        spawnNextPiece();
    }

    public GameState getState() {
        return state;
    }

    public boolean isGameOver() {
        return state == GameState.GAME_OVER;
    }

    public int getScore() {
        return score;
    }

    public int getLinesCleared() {
        return linesCleared;
    }

    public Tetromino getCurrentPiece() {
        return currentPiece;
    }

    /** Копия поля: 0 — пустая клетка, 1..7 — номер типа фигуры + 1. */
    public int[][] getBoardCopy() {
        int[][] copy = new int[ROWS][COLUMNS];
        for (int row = 0; row < ROWS; row++) {
            copy[row] = board[row].clone();
        }
        return copy;
    }

    public int getCell(int row, int column) {
        if (row < 0 || row >= ROWS || column < 0 || column >= COLUMNS) {
            throw new IndexOutOfBoundsException("Клетка вне поля: (" + row + ", " + column + ")");
        }
        return board[row][column];
    }

    public boolean moveLeft() {
        return tryMoveCurrent(-1, 0);
    }

    public boolean moveRight() {
        return tryMoveCurrent(1, 0);
    }

    /**
     * Ускоренное падение на одну строку. Если сдвиг вниз невозможен,
     * фигура закрепляется, удаляются линии и создаётся следующая фигура.
     *
     * @return true, если фигура опустилась на строку; false, если произошло закрепление
     *         (или команда не выполнена из-за состояния/паузы)
     */
    public boolean softDrop() {
        if (state != GameState.PLAYING || currentPiece == null) {
            return false;
        }
        Tetromino candidate = currentPiece.moved(0, 1);
        if (canPlace(candidate)) {
            currentPiece = candidate;
            return true;
        }
        lockCurrentPieceAndSpawnNext();
        return false;
    }

    /** Поворот на 90 градусов; если поворот невозможен, фигура не меняется. */
    public boolean rotateClockwise() {
        if (state != GameState.PLAYING || currentPiece == null) {
            return false;
        }
        Tetromino candidate = currentPiece.rotatedClockwise();
        if (!canPlace(candidate)) {
            return false;
        }
        currentPiece = candidate;
        return true;
    }

    /** Один шаг гравитации: сдвиг вниз или закрепление с созданием следующей фигуры. */
    public void tick() {
        if (state != GameState.PLAYING) {
            return;
        }
        if (currentPiece == null) {
            spawnNextPiece();
            return;
        }
        Tetromino candidate = currentPiece.moved(0, 1);
        if (canPlace(candidate)) {
            currentPiece = candidate;
        } else {
            lockCurrentPieceAndSpawnNext();
        }
    }

    public boolean pause() {
        if (state != GameState.PLAYING) {
            return false;
        }
        state = GameState.PAUSED;
        return true;
    }

    public boolean resume() {
        if (state != GameState.PAUSED) {
            return false;
        }
        state = GameState.PLAYING;
        return true;
    }

    public boolean togglePause() {
        if (state == GameState.PLAYING) {
            return pause();
        }
        if (state == GameState.PAUSED) {
            return resume();
        }
        return false;
    }

    private boolean tryMoveCurrent(int dx, int dy) {
        if (state != GameState.PLAYING || currentPiece == null) {
            return false;
        }
        Tetromino candidate = currentPiece.moved(dx, dy);
        if (!canPlace(candidate)) {
            return false;
        }
        currentPiece = candidate;
        return true;
    }

    /** Проверяет, что все клетки фигуры находятся в поле и не заняты. */
    public boolean canPlace(Tetromino piece) {
        if (piece == null) {
            return false;
        }
        for (Tetromino.Cell cell : piece.getCells()) {
            if (cell.x() < 0 || cell.x() >= COLUMNS || cell.y() < 0 || cell.y() >= ROWS) {
                return false;
            }
            if (board[cell.y()][cell.x()] != 0) {
                return false;
            }
        }
        return true;
    }

    private void spawnNextPiece() {
        TetrominoType[] types = TetrominoType.values();
        TetrominoType type = types[random.nextInt(types.length)];
        int startX = (COLUMNS - 4) / 2;
        Tetromino candidate = new Tetromino(type, startX, 0, 0);
        if (!canPlace(candidate)) {
            currentPiece = null;
            state = GameState.GAME_OVER;
            return;
        }
        currentPiece = candidate;
    }

    private void lockCurrentPieceAndSpawnNext() {
        if (currentPiece == null) {
            return;
        }
        int value = currentPiece.getType().ordinal() + 1;
        for (Tetromino.Cell cell : currentPiece.getCells()) {
            if (cell.y() < 0 || cell.y() >= ROWS || cell.x() < 0 || cell.x() >= COLUMNS) {
                throw new IllegalStateException("Фигура оказалась вне поля перед закреплением");
            }
            board[cell.y()][cell.x()] = value;
        }
        currentPiece = null;

        int cleared = clearFullLines();
        if (cleared > 0) {
            linesCleared += cleared;
            score += cleared * SCORE_PER_LINE;
        }
        spawnNextPiece();
    }

    /**
     * Удаляет все заполненные строки, сдвигая расположенные выше строки вниз
     * с сохранением их порядка. Возвращает число удалённых строк.
     */
    private int clearFullLines() {
        int cleared = 0;
        int writeRow = ROWS - 1;
        for (int readRow = ROWS - 1; readRow >= 0; readRow--) {
            if (isRowFull(readRow)) {
                cleared++;
                continue;
            }
            if (writeRow != readRow) {
                System.arraycopy(board[readRow], 0, board[writeRow], 0, COLUMNS);
            }
            writeRow--;
        }
        for (int row = writeRow; row >= 0; row--) {
            Arrays.fill(board[row], 0);
        }
        return cleared;
    }

    private boolean isRowFull(int row) {
        for (int column = 0; column < COLUMNS; column++) {
            if (board[row][column] == 0) {
                return false;
            }
        }
        return true;
    }
}
