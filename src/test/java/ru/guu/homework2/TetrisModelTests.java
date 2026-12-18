package ru.guu.homework2;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TetrisModelTests {

    /** Генератор, выдающий заданную последовательность типов; после конца повторяет последний. */
    private static final class FixedRandom extends Random {
        private final int[] values;
        private int index;

        FixedRandom(int... values) {
            if (values.length == 0) {
                throw new IllegalArgumentException("Нужен хотя бы один элемент");
            }
            this.values = values.clone();
        }

        @Override
        public int nextInt(int bound) {
            int value = index < values.length ? values[index++] : values[values.length - 1];
            return Math.floorMod(value, bound);
        }
    }

    private static TetrisModel model(TetrominoType... types) {
        int[] ordinals = new int[types.length];
        for (int i = 0; i < types.length; i++) {
            ordinals[i] = types[i].ordinal();
        }
        return new TetrisModel(new FixedRandom(ordinals));
    }

    private static void moveToX(TetrisModel model, int targetX) {
        while (model.getCurrentPiece().getX() > targetX) {
            assertTrue(model.moveLeft(), "Ожидался сдвиг влево к x=" + targetX);
        }
        while (model.getCurrentPiece().getX() < targetX) {
            assertTrue(model.moveRight(), "Ожидался сдвиг вправо к x=" + targetX);
        }
        assertEquals(targetX, model.getCurrentPiece().getX());
    }

    /** Прокручивает падение, пока текущая фигура не закрепится и не появится следующая. */
    private static void dropCurrent(TetrisModel model) {
        assertNotNull(model.getCurrentPiece());
        int guard = 0;
        while (model.getState() == GameState.PLAYING && model.softDrop()) {
            if (++guard > TetrisModel.ROWS + 2) {
                throw new AssertionError("Фигура не закрепилась за разумное число шагов");
            }
        }
    }

    private static void placeO(TetrisModel model, int targetX) {
        assertEquals(TetrominoType.O, model.getCurrentPiece().getType());
        moveToX(model, targetX);
        dropCurrent(model);
    }

    private static void placeVerticalI(TetrisModel model, int column) {
        assertEquals(TetrominoType.I, model.getCurrentPiece().getType());
        assertTrue(model.rotateClockwise());
        assertEquals(1, model.getCurrentPiece().getRotation());
        moveToX(model, column - 2);
        dropCurrent(model);
    }

    private static void assertBoardEmpty(TetrisModel model) {
        int[][] board = model.getBoardCopy();
        for (int row = 0; row < TetrisModel.ROWS; row++) {
            for (int col = 0; col < TetrisModel.COLUMNS; col++) {
                assertEquals(0, board[row][col], "Клетка должна быть пустой: row=" + row + " col=" + col);
            }
        }
    }

    @Test
    void allSevenTetrominoesHaveFourCellsAndFullRotationCycle() {
        assertEquals(7, TetrominoType.values().length);
        for (TetrominoType type : TetrominoType.values()) {
            Set<String> base = null;
            for (int rotation = 0; rotation < 4; rotation++) {
                int[][] cells = type.getCells(rotation);
                assertEquals(4, cells.length, "У фигуры " + type + " должно быть 4 клетки");
                Set<String> unique = new HashSet<>();
                for (int[] cell : cells) {
                    assertTrue(cell[0] >= 0 && cell[0] <= 3, "x вне 4×4: " + type);
                    assertTrue(cell[1] >= 0 && cell[1] <= 3, "y вне 4×4: " + type);
                    unique.add(cell[0] + ":" + cell[1]);
                }
                assertEquals(4, unique.size(), "Клетки не должны совпадать: " + type);
                if (rotation == 0) {
                    base = unique;
                }
            }
            Set<String> rotatedBack = new HashSet<>();
            for (int[] cell : type.getCells(4)) {
                rotatedBack.add(cell[0] + ":" + cell[1]);
            }
            assertEquals(base, rotatedBack, "После 4 поворотов фигура должна вернуться к исходной: " + type);
        }
        // O не меняет форму при повороте, I после четырёх поворотов возвращается к исходной.
        for (int rotation = 1; rotation < 4; rotation++) {
            Set<String> oCells = new HashSet<>();
            for (int[] cell : TetrominoType.O.getCells(rotation)) {
                oCells.add(cell[0] + ":" + cell[1]);
            }
            Set<String> oBase = new HashSet<>();
            for (int[] cell : TetrominoType.O.getCells(0)) {
                oBase.add(cell[0] + ":" + cell[1]);
            }
            assertEquals(oBase, oCells);
        }
        assertArrayEquals(TetrominoType.I.getCells(0), TetrominoType.I.getCells(4));
    }

    @Test
    void tetrominoMovesAndRotatesWithoutMutating() {
        Tetromino original = new Tetromino(TetrominoType.T, 3, 0, 0);
        Tetromino moved = original.moved(-1, 2);
        Tetromino rotated = original.rotatedClockwise();

        assertEquals(3, original.getX());
        assertEquals(0, original.getY());
        assertEquals(0, original.getRotation());
        assertEquals(2, moved.getX());
        assertEquals(2, moved.getY());
        assertEquals(1, rotated.getRotation());
        assertEquals(3, rotated.getX());
        assertTrue(original.getCells().contains(new Tetromino.Cell(4, 1)));
        assertTrue(moved.getCells().contains(new Tetromino.Cell(3, 3)));
        assertEquals(3, new Tetromino(TetrominoType.T, 0, 0, -1).getRotation());
        assertEquals(1, new Tetromino(TetrominoType.T, 0, 0, 5).getRotation());
    }

    @Test
    void initialStateIgnoresCommandsUntilNewGame() {
        TetrisModel model = model(TetrominoType.O);

        assertEquals(GameState.WAITING, model.getState());
        assertNull(model.getCurrentPiece());
        assertFalse(model.moveLeft());
        assertFalse(model.moveRight());
        assertFalse(model.rotateClockwise());
        assertFalse(model.softDrop());
        assertFalse(model.pause());
        assertFalse(model.togglePause());
        model.tick();
        assertEquals(GameState.WAITING, model.getState());
        assertBoardEmpty(model);

        model.startNewGame();

        assertEquals(GameState.PLAYING, model.getState());
        assertEquals(0, model.getScore());
        assertEquals(0, model.getLinesCleared());
        assertNotNull(model.getCurrentPiece());
        assertEquals(TetrominoType.O, model.getCurrentPiece().getType());
        assertEquals(3, model.getCurrentPiece().getX());
        assertEquals(0, model.getCurrentPiece().getY());
        assertBoardEmpty(model);
    }

    @Test
    void horizontalShiftStopsAtWalls() {
        TetrisModel model = model(TetrominoType.O);
        model.startNewGame();

        for (int i = 0; i < 4; i++) {
            assertTrue(model.moveLeft());
        }
        assertEquals(-1, model.getCurrentPiece().getX());
        assertEquals(0, model.getCurrentPiece().getCells().stream()
                .mapToInt(Tetromino.Cell::x).min().orElseThrow());
        assertFalse(model.moveLeft());
        assertEquals(-1, model.getCurrentPiece().getX());

        for (int i = 0; i < 8; i++) {
            assertTrue(model.moveRight());
        }
        assertEquals(7, model.getCurrentPiece().getX());
        assertEquals(9, model.getCurrentPiece().getCells().stream()
                .mapToInt(Tetromino.Cell::x).max().orElseThrow());
        assertFalse(model.moveRight());
        assertEquals(7, model.getCurrentPiece().getX());
    }

    @Test
    void rotationNearWallIsRejectedWithoutKick() {
        TetrisModel model = model(TetrominoType.I);
        model.startNewGame();
        assertTrue(model.rotateClockwise());
        assertEquals(1, model.getCurrentPiece().getRotation());

        int leftMoves = 0;
        while (model.moveLeft()) {
            leftMoves++;
        }
        assertEquals(5, leftMoves);
        Tetromino before = model.getCurrentPiece();
        assertEquals(-2, before.getX());
        assertEquals(1, before.getRotation());
        assertEquals(0, before.getCells().stream().mapToInt(Tetromino.Cell::x).min().orElseThrow());

        // Поворот из вертикального положения в горизонтальное не помещается слева.
        assertFalse(model.rotateClockwise());
        assertEquals(before.getX(), model.getCurrentPiece().getX());
        assertEquals(before.getY(), model.getCurrentPiece().getY());
        assertEquals(before.getRotation(), model.getCurrentPiece().getRotation());
    }

    @Test
    void rotationBlockedByOccupiedCellStaysUnchanged() {
        TetrisModel model = model(TetrominoType.O, TetrominoType.O, TetrominoType.T);
        model.startNewGame();
        placeO(model, 1); // столбец 2–3, ряды 18–19
        placeO(model, 1); // столбец 2–3, ряды 16–17

        assertEquals(TetrominoType.T, model.getCurrentPiece().getType());
        moveToX(model, 1);
        for (int i = 0; i < 13; i++) {
            model.tick();
        }
        Tetromino resting = model.getCurrentPiece();
        assertEquals(TetrominoType.T, resting.getType());
        assertEquals(1, resting.getX());
        assertEquals(13, resting.getY());
        assertEquals(0, resting.getRotation());
        assertEquals(0, model.getCell(15, 1));

        assertTrue(model.rotateClockwise());
        assertEquals(1, model.getCurrentPiece().getRotation());
        assertTrue(model.rotateClockwise());
        assertEquals(2, model.getCurrentPiece().getRotation());

        // Следующий поворот задел бы занятую клетку (x=3, row=16).
        assertFalse(model.rotateClockwise());
        assertEquals(2, model.getCurrentPiece().getRotation());
        assertEquals(1, model.getCurrentPiece().getX());
        assertEquals(13, model.getCurrentPiece().getY());
        assertEquals(TetrominoType.O.ordinal() + 1, model.getCell(16, 3));
    }

    @Test
    void horizontalShiftBlockedByOccupiedCell() {
        TetrisModel model = model(TetrominoType.O, TetrominoType.I);
        model.startNewGame();
        placeO(model, 1); // столбцы 2–3, ряды 18–19

        assertEquals(TetrominoType.I, model.getCurrentPiece().getType());
        assertTrue(model.rotateClockwise());
        moveToX(model, -1); // вертикальная I в столбце 1
        for (int i = 0; i < 16; i++) {
            model.tick();
        }
        assertEquals(16, model.getCurrentPiece().getY());
        assertEquals(1, model.getCurrentPiece().getRotation());

        // Вправо — в столбец 2, где заняты ряды 18–19.
        assertFalse(model.moveRight());
        assertEquals(-1, model.getCurrentPiece().getX());
        assertTrue(model.moveLeft()); // в столбец 0
        assertEquals(-2, model.getCurrentPiece().getX());
        assertTrue(model.moveRight());
        assertFalse(model.moveRight());
    }

    @Test
    void lockPieceWhenItCannotFallFurther() {
        TetrisModel model = model(TetrominoType.O, TetrominoType.O);
        model.startNewGame();
        Tetromino first = model.getCurrentPiece();
        dropCurrent(model);

        assertEquals(TetrominoType.O.ordinal() + 1, model.getCell(19, 4));
        assertEquals(TetrominoType.O.ordinal() + 1, model.getCell(18, 5));
        assertEquals(0, model.getScore());
        assertEquals(0, model.getLinesCleared());
        assertEquals(GameState.PLAYING, model.getState());

        Tetromino second = model.getCurrentPiece();
        assertNotNull(second);
        dropCurrent(model);
        // Вторая O встала сверху: ряды 16–17, столбцы 4–5.
        assertEquals(TetrominoType.O.ordinal() + 1, model.getCell(17, 4));
        assertEquals(TetrominoType.O.ordinal() + 1, model.getCell(16, 5));
        assertEquals(0, model.getCell(15, 4));
        assertFalse(first == second);
    }

    @Test
    void singleLineClearScores100AndShiftsUpperCellsDown() {
        TetrisModel model = model(TetrominoType.I);
        model.startNewGame();

        // Горизонтальные I: низ ряда 19 в столбцах 0–3 и 4–7.
        moveToX(model, 0);
        dropCurrent(model);
        assertTrue(model.moveRight());
        dropCurrent(model);

        // Две вертикальные I в столбцах 8 и 9.
        placeVerticalI(model, 8);
        placeVerticalI(model, 9);

        assertEquals(1, model.getLinesCleared());
        assertEquals(100, model.getScore());
        assertEquals(GameState.PLAYING, model.getState());

        int[][] board = model.getBoardCopy();
        // Столбцы 8–9 (ряды 16–19 до очистки) после удаления ряда 19 сдвинулись на 1 вниз.
        for (int row = 0; row <= 16; row++) {
            assertEquals(0, board[row][8], "Строка " + row + " столбец 8 должна быть пустой");
            assertEquals(0, board[row][9], "Строка " + row + " столбец 9 должна быть пустой");
        }
        for (int row = 17; row <= 19; row++) {
            assertEquals(TetrominoType.I.ordinal() + 1, board[row][8]);
            assertEquals(TetrominoType.I.ordinal() + 1, board[row][9]);
        }
        for (int row = 17; row <= 19; row++) {
            for (int col = 0; col < 8; col++) {
                assertEquals(0, board[row][col]);
            }
        }
    }

    @Test
    void twoLinesClearScores200AndKeepsOrderOfUpperRows() {
        TetrisModel model = model(TetrominoType.O);
        model.startNewGame();
        // Стек из двух O в столбцах 0–1: нижний (18–19) и верхний (16–17).
        placeO(model, -1);
        placeO(model, -1);
        // Заполняем оставшиеся столбцы 2–9 в нижних двух рядах.
        placeO(model, 1);
        placeO(model, 3);
        placeO(model, 5);
        placeO(model, 7);

        assertEquals(2, model.getLinesCleared());
        assertEquals(200, model.getScore());
        assertEquals(GameState.PLAYING, model.getState());

        int[][] board = model.getBoardCopy();
        int value = TetrominoType.O.ordinal() + 1;
        for (int row = 0; row <= 17; row++) {
            for (int col = 0; col < TetrisModel.COLUMNS; col++) {
                assertEquals(0, board[row][col], "Пустая клетка после сдвига: " + row + "," + col);
            }
        }
        // Верхняя O (ряды 16–17) сдвинулась на две строки вниз (ряды 18–19).
        for (int row = 18; row <= 19; row++) {
            assertEquals(value, board[row][0]);
            assertEquals(value, board[row][1]);
            for (int col = 2; col < TetrisModel.COLUMNS; col++) {
                assertEquals(0, board[row][col]);
            }
        }
    }

    @Test
    void fourLinesClearAtOnceScores400AndBoardBecomesEmpty() {
        TetrisModel model = model(TetrominoType.I);
        model.startNewGame();
        for (int col = 0; col < 10; col++) {
            placeVerticalI(model, col);
        }

        assertEquals(4, model.getLinesCleared());
        assertEquals(400, model.getScore());
        assertEquals(GameState.PLAYING, model.getState());
        assertNotNull(model.getCurrentPiece());
        assertBoardEmpty(model);
    }

    @Test
    void pauseBlocksAllMutationsAndResumeContinues() {
        TetrisModel model = model(TetrominoType.O);
        model.startNewGame();
        model.tick();
        Tetromino beforePause = model.getCurrentPiece();
        int[][] boardBefore = model.getBoardCopy();
        assertEquals(1, beforePause.getY());

        assertTrue(model.pause());
        assertEquals(GameState.PAUSED, model.getState());
        assertFalse(model.pause());
        assertFalse(model.moveLeft());
        assertFalse(model.moveRight());
        assertFalse(model.rotateClockwise());
        assertFalse(model.softDrop());
        model.tick();
        model.tick();
        assertEquals(GameState.PAUSED, model.getState());
        assertEquals(beforePause.getX(), model.getCurrentPiece().getX());
        assertEquals(beforePause.getY(), model.getCurrentPiece().getY());
        assertEquals(beforePause.getRotation(), model.getCurrentPiece().getRotation());
        assertArrayEquals(boardBefore, model.getBoardCopy());
        assertEquals(0, model.getScore());

        assertTrue(model.togglePause());
        assertEquals(GameState.PLAYING, model.getState());
        model.tick();
        assertEquals(beforePause.getY() + 1, model.getCurrentPiece().getY());
        assertFalse(model.resume());
    }

    @Test
    void newGameResetsBoardScoreLinesAndPiece() {
        TetrisModel model = model(TetrominoType.I);
        model.startNewGame();
        moveToX(model, 0);
        dropCurrent(model);
        assertTrue(model.moveRight());
        dropCurrent(model);
        placeVerticalI(model, 8);
        placeVerticalI(model, 9);
        assertEquals(100, model.getScore());
        assertEquals(1, model.getLinesCleared());

        model.startNewGame();

        assertEquals(GameState.PLAYING, model.getState());
        assertEquals(0, model.getScore());
        assertEquals(0, model.getLinesCleared());
        assertBoardEmpty(model);
        Tetromino piece = model.getCurrentPiece();
        assertNotNull(piece);
        assertEquals(TetrominoType.I, piece.getType());
        assertEquals(3, piece.getX());
        assertEquals(0, piece.getY());
        assertEquals(0, piece.getRotation());
    }

    @Test
    void gameOverWhenNewPieceDoesNotFitSpawnPosition() {
        TetrisModel model = model(TetrominoType.O);
        model.startNewGame();
        for (int i = 0; i < 9; i++) {
            assertEquals(GameState.PLAYING, model.getState());
            assertEquals(TetrominoType.O, model.getCurrentPiece().getType());
            assertEquals(3, model.getCurrentPiece().getX());
            dropCurrent(model);
        }

        assertEquals(GameState.GAME_OVER, model.getState());
        assertTrue(model.isGameOver());
        assertNull(model.getCurrentPiece());
        assertEquals(0, model.getScore());
        assertEquals(0, model.getLinesCleared());
        assertFalse(TetrisModel.GAME_OVER_REASON.isBlank());

        int[][] boardBefore = model.getBoardCopy();
        assertFalse(model.moveLeft());
        assertFalse(model.moveRight());
        assertFalse(model.rotateClockwise());
        assertFalse(model.softDrop());
        assertFalse(model.pause());
        assertFalse(model.togglePause());
        model.tick();
        assertEquals(GameState.GAME_OVER, model.getState());
        assertArrayEquals(boardBefore, model.getBoardCopy());
    }
}
