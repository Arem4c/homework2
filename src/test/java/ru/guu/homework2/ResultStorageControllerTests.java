package ru.guu.homework2;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ResultStorageControllerTests {

    @TempDir
    Path tempDir;

    private static final class FixedRandom extends Random {
        private final int value;

        FixedRandom(int value) {
            this.value = value;
        }

        @Override
        public int nextInt(int bound) {
            return Math.floorMod(value, bound);
        }
    }

    private static TetrisModel topOutModel() {
        return new TetrisModel(new FixedRandom(TetrominoType.O.ordinal()));
    }

    private static void playToTopOut(TetrisModel model) {
        for (int piece = 0; piece < 9; piece++) {
            assertEquals(GameState.PLAYING, model.getState());
            assertNotNull(model.getCurrentPiece());
            int guard = 0;
            while (model.getState() == GameState.PLAYING && model.softDrop()) {
                if (++guard > TetrisModel.ROWS + 2) {
                    throw new AssertionError("Фигура не закрепилась");
                }
            }
        }
        assertEquals(GameState.GAME_OVER, model.getState());
    }

    @Test
    void formatLineUsesRequiredFieldsAndMinutePrecision() {
        ResultStorage storage = new ResultStorage(tempDir.resolve("results.txt"));
        LocalDateTime time = LocalDateTime.of(2026, 10, 21, 14, 35, 59);

        assertEquals("21.10.2026 14:35 Score: 120 Game: Tetris Result: GameOver",
                storage.formatLine(time, 120));
        assertEquals("21.10.2026 14:35 Score: 0 Game: Tetris Result: GameOver",
                storage.formatLine(time, 0));
        assertThrows(IllegalArgumentException.class, () -> storage.formatLine(time, -1));
    }

    @Test
    void saveCreatesMissingFileAndAppendsWithoutOverwriting() throws IOException {
        Path results = tempDir.resolve("data").resolve("nested").resolve("results.txt");
        assertFalse(Files.exists(results));
        ResultStorage storage = new ResultStorage(results);

        storage.saveResult(120, LocalDateTime.of(2026, 10, 21, 14, 35));
        assertTrue(Files.exists(results));
        storage.saveResult(40, LocalDateTime.of(2026, 10, 21, 14, 36));

        List<String> lines = Files.readAllLines(results, StandardCharsets.UTF_8);
        assertEquals(2, lines.size());
        assertEquals("21.10.2026 14:35 Score: 120 Game: Tetris Result: GameOver", lines.get(0));
        assertEquals("21.10.2026 14:36 Score: 40 Game: Tetris Result: GameOver", lines.get(1));
    }

    @Test
    void saveToUnavailablePathThrowsIOException() throws IOException {
        Path blocked = tempDir.resolve("blocked");
        Files.createDirectory(blocked);
        ResultStorage storage = new ResultStorage(blocked);

        assertThrows(IOException.class,
                () -> storage.saveResult(10, LocalDateTime.of(2026, 10, 21, 14, 35)));
    }

    @Test
    void controllerRecordsFinishedGameExactlyOnceAndTwoGamesAddTwoLines() throws IOException {
        Path results = tempDir.resolve("data").resolve("results.txt");
        TetrisModel model = topOutModel();
        GameController controller = new GameController(model, new ResultStorage(results));

        controller.newGame();
        assertEquals(FinishStatus.NOT_FINISHED, controller.checkFinished());
        playToTopOut(model);
        assertEquals(FinishStatus.RECORDED, controller.checkFinished());
        assertNull(controller.getSaveErrorMessage());
        assertEquals(FinishStatus.ALREADY_HANDLED, controller.checkFinished());
        assertEquals(FinishStatus.ALREADY_HANDLED, controller.checkFinished());

        List<String> firstGameLines = Files.readAllLines(results, StandardCharsets.UTF_8);
        assertEquals(1, firstGameLines.size());
        assertTrue(firstGameLines.get(0).matches(
                "\\d{2}\\.\\d{2}\\.\\d{4} \\d{2}:\\d{2} Score: 0 Game: Tetris Result: GameOver"));

        controller.newGame();
        assertEquals(GameState.PLAYING, model.getState());
        assertEquals(FinishStatus.NOT_FINISHED, controller.checkFinished());
        playToTopOut(model);
        assertEquals(FinishStatus.RECORDED, controller.checkFinished());
        assertEquals(FinishStatus.ALREADY_HANDLED, controller.checkFinished());

        List<String> secondGameLines = Files.readAllLines(results, StandardCharsets.UTF_8);
        assertEquals(2, secondGameLines.size());
        assertEquals(firstGameLines.get(0), secondGameLines.get(0));
        assertTrue(secondGameLines.get(1).matches(
                "\\d{2}\\.\\d{2}\\.\\d{4} \\d{2}:\\d{2} Score: 0 Game: Tetris Result: GameOver"));
    }

    @Test
    void controllerReportsSaveFailureWithoutCrashingAndResetsOnNewGame() throws IOException {
        Path blockedDirectory = tempDir.resolve("blocked");
        Files.createDirectory(blockedDirectory);
        TetrisModel model = topOutModel();
        GameController controller = new GameController(model, new ResultStorage(blockedDirectory));

        controller.newGame();
        playToTopOut(model);
        assertEquals(FinishStatus.SAVE_FAILED, controller.checkFinished());
        assertNotNull(controller.getSaveErrorMessage());
        assertFalse(controller.getSaveErrorMessage().isBlank());
        assertEquals(FinishStatus.ALREADY_HANDLED, controller.checkFinished());
        assertEquals(GameState.GAME_OVER, model.getState());

        controller.newGame();
        assertNull(controller.getSaveErrorMessage());
        assertEquals(GameState.PLAYING, model.getState());
        assertEquals(0, model.getScore());
        assertEquals(FinishStatus.NOT_FINISHED, controller.checkFinished());
    }

    @Test
    void abandonedUnfinishedGameDoesNotCreateRecord() throws IOException {
        Path results = tempDir.resolve("data").resolve("results.txt");
        TetrisModel model = topOutModel();
        GameController controller = new GameController(model, new ResultStorage(results));

        controller.newGame();
        model.tick();
        model.tick();
        controller.pause();
        assertEquals(GameState.PAUSED, model.getState());
        controller.newGame();
        assertEquals(GameState.PLAYING, model.getState());
        assertEquals(FinishStatus.NOT_FINISHED, controller.checkFinished());
        assertFalse(Files.exists(results));

        controller.tick();
        controller.moveLeft();
        controller.moveRight();
        controller.rotateClockwise();
        controller.softDrop();
        assertEquals(GameState.PLAYING, model.getState());
        assertFalse(Files.exists(results));
    }
}
