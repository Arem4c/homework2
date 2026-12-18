package ru.guu.homework2;

import java.io.IOException;
import java.util.Objects;

/**
 * Контроллер игры: связывает команды интерфейса с моделью и отвечает
 * за однократное сохранение результата завершённой партии.
 */
public class GameController {
    private final TetrisModel model;
    private final ResultStorage storage;
    private boolean finishHandled;
    private String saveErrorMessage;

    public GameController(TetrisModel model, ResultStorage storage) {
        this.model = Objects.requireNonNull(model, "Модель не может быть null");
        this.storage = Objects.requireNonNull(storage, "Хранилище результатов не может быть null");
    }

    public TetrisModel getModel() {
        return model;
    }

    public ResultStorage getStorage() {
        return storage;
    }

    /** Начинает новую партию и сбрасывает флаг обработки завершения. */
    public void newGame() {
        model.startNewGame();
        finishHandled = false;
        saveErrorMessage = null;
    }

    public boolean moveLeft() {
        return model.moveLeft();
    }

    public boolean moveRight() {
        return model.moveRight();
    }

    public boolean rotateClockwise() {
        return model.rotateClockwise();
    }

    public boolean softDrop() {
        return model.softDrop();
    }

    public void tick() {
        model.tick();
    }

    public boolean togglePause() {
        return model.togglePause();
    }

    public boolean pause() {
        return model.pause();
    }

    public boolean resume() {
        return model.resume();
    }

    /**
     * Проверяет окончание партии. Для одной завершённой партии запись
     * выполняется ровно один раз: повторные вызовы возвращают ALREADY_HANDLED.
     */
    public FinishStatus checkFinished() {
        if (model.getState() != GameState.GAME_OVER) {
            return FinishStatus.NOT_FINISHED;
        }
        if (finishHandled) {
            return FinishStatus.ALREADY_HANDLED;
        }
        finishHandled = true;
        try {
            storage.saveResult(model.getScore());
            saveErrorMessage = null;
            return FinishStatus.RECORDED;
        } catch (IOException | RuntimeException exception) {
            String message = exception.getMessage();
            saveErrorMessage = (message == null || message.isBlank())
                    ? exception.getClass().getSimpleName()
                    : message;
            return FinishStatus.SAVE_FAILED;
        }
    }

    /** Текст ошибки последней неудачной попытки сохранения (или null). */
    public String getSaveErrorMessage() {
        return saveErrorMessage;
    }
}
