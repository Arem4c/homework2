package ru.guu.homework2;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.media.AudioClip;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.net.URL;

/**
 * JavaFX-интерфейс игры «Тетрис» (вариант 4).
 * Отображение и обработка клавиш отделены от модели и хранилища результатов.
 */
public class App extends Application {
    private static final int CELL_SIZE = 28;
    private static final int BOARD_WIDTH = TetrisModel.COLUMNS * CELL_SIZE;
    private static final int BOARD_HEIGHT = TetrisModel.ROWS * CELL_SIZE;
    private static final double GRAVITY_MILLIS = 550.0;

    private static final Color BOARD_BACKGROUND = Color.web("#0b1018");
    private static final Color GRID_COLOR = Color.web("#1e2a3a");
    private static final Color[] PIECE_COLORS = {
            Color.web("#29c5d6"), // I
            Color.web("#f2c94c"), // O
            Color.web("#9b51e0"), // T
            Color.web("#27ae60"), // S
            Color.web("#eb5757"), // Z
            Color.web("#2d9cdb"), // J
            Color.web("#f2994a")  // L
    };

    private final TetrisModel model = new TetrisModel();
    private final GameController controller =
            new GameController(model, ResultStorage.withDefaultLocation());

    private Stage stage;
    private Scene scene;
    private StackPane sceneRoot;
    private StackPane gamePane;
    private VBox startRoot;
    private VBox finishOverlay;
    private VBox finishCard;
    private Canvas canvas;
    private Label scoreValue;
    private Label linesValue;
    private Label stateValue;
    private Button pauseButton;
    private Label finishReasonLabel;
    private Label finishScoreLabel;
    private Label finishLinesLabel;
    private Label finishSaveLabel;
    private Label finishSoundLabel;
    private Timeline gravityTimeline;
    private AudioClip finishSound;
    private String soundWarning;
    private boolean finishOverlayShown;
    private boolean soundPlayedForCurrentGame;

    @Override
    public void start(Stage primaryStage) {
        this.stage = primaryStage;
        loadFinishSound();

        sceneRoot = new StackPane();
        sceneRoot.setStyle("-fx-background-color: linear-gradient(to bottom, #101722, #0a0f17);");
        startRoot = createStartScreen();
        gamePane = createGameScreen();

        scene = new Scene(sceneRoot, 720, 700);
        scene.addEventFilter(KeyEvent.KEY_PRESSED, this::handleKeyPressed);
        sceneRoot.getChildren().setAll(startRoot);

        gravityTimeline = new Timeline(new KeyFrame(Duration.millis(GRAVITY_MILLIS), event -> {
            controller.tick();
            afterModelChange();
        }));
        gravityTimeline.setCycleCount(Timeline.INDEFINITE);

        primaryStage.setTitle("Тетрис — ДЗ2, вариант 4");
        primaryStage.setScene(scene);
        primaryStage.setResizable(false);
        primaryStage.setOnCloseRequest(event -> {
            if (gravityTimeline != null) {
                gravityTimeline.stop();
            }
            if (finishSound != null) {
                finishSound.stop();
            }
        });
        primaryStage.show();
        sceneRoot.requestFocus();
    }

    private void loadFinishSound() {
        URL soundUrl = App.class.getResource("/sounds/gameover.wav");
        if (soundUrl == null) {
            soundWarning = "Звук завершения недоступен: ресурс /sounds/gameover.wav не найден.";
            return;
        }
        try {
            finishSound = new AudioClip(soundUrl.toExternalForm());
        } catch (Exception exception) {
            finishSound = null;
            String message = exception.getMessage();
            soundWarning = "Звук завершения недоступен: "
                    + (message == null || message.isBlank() ? exception.getClass().getSimpleName() : message);
        }
    }

    private VBox createStartScreen() {
        Label title = styledLabel("ТЕТРИС", 42, "#f2c94c", true);
        Label subtitle = styledLabel(
                "Домашнее задание 2 · Вариант 4\nАртём Иванов Юрьевич · группа ПИ-2-1",
                14, "#b8c4d6", false);
        subtitle.setTextAlignment(TextAlignment.CENTER);

        Label rulesTitle = styledLabel("Правила и управление", 19, "#ffffff", true);
        Label rules = new Label(
                "Поле 10 столбцов × 20 строк. Используются все 7 тетромино: I, O, T, S, Z, J, L.\n\n"
                        + "← / → — сдвиг фигуры влево и вправо\n"
                        + "↓ — ускоренное падение на одну клетку\n"
                        + "↑ — поворот на 90° по часовой стрелке\n"
                        + "P — пауза / продолжить\n\n"
                        + "За каждую удалённую линию начисляется 100 очков: за k линий сразу — 100 × k.\n"
                        + "Если новая фигура не помещается в стартовую позицию, партия завершается.\n"
                        + "После завершения результат добавляется в data/results.txt и звучит короткий сигнал."
        );
        rules.setWrapText(true);
        rules.setMaxWidth(570);
        rules.setStyle("-fx-text-fill: #d7e0ec; -fx-font-family: 'Segoe UI'; -fx-font-size: 14px; "
                + "-fx-line-spacing: 3px; -fx-background-color: #1a2331; -fx-padding: 18; "
                + "-fx-background-radius: 10; -fx-border-color: #2c3b50; -fx-border-radius: 10;");

        Button startButton = createButton("Начать игру", "#2d9cdb");
        startButton.setPrefWidth(240);
        startButton.setPrefHeight(46);
        startButton.setOnAction(event -> startNewGame());

        VBox root = new VBox(16, title, subtitle, rulesTitle, rules, startButton);
        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(24, 40, 24, 40));
        return root;
    }

    private StackPane createGameScreen() {
        canvas = new Canvas(BOARD_WIDTH, BOARD_HEIGHT);
        StackPane boardFrame = new StackPane(canvas);
        boardFrame.setStyle("-fx-border-color: #3a4b63; -fx-border-width: 2px; "
                + "-fx-background-color: #0b1018;");
        boardFrame.setMaxSize(BOARD_WIDTH + 4, BOARD_HEIGHT + 4);
        boardFrame.setMinSize(BOARD_WIDTH + 4, BOARD_HEIGHT + 4);

        scoreValue = valueLabel();
        linesValue = valueLabel();
        stateValue = styledLabel("Ожидание", 18, "#7ee0a1", true);

        pauseButton = createButton("Пауза (P)", "#34465e");
        pauseButton.setOnAction(event -> {
            togglePause();
            sceneRoot.requestFocus();
        });

        Button newGameButton = createButton("Новая игра", "#7a5c1e");
        newGameButton.setOnAction(event -> startNewGame());

        Button exitButton = createButton("Выход", "#5a2a2a");
        exitButton.setOnAction(event -> {
            gravityTimeline.stop();
            stage.close();
        });

        Label controls = new Label("← → сдвиг   ↓ ускорение\n↑ поворот   P пауза");
        controls.setWrapText(true);
        controls.setStyle("-fx-text-fill: #8fa1b8; -fx-font-family: 'Segoe UI'; -fx-font-size: 12px; "
                + "-fx-line-spacing: 3px;");

        VBox sidebar = new VBox(7,
                sectionLabel("СЧЁТ"), scoreValue,
                sectionLabel("ЛИНИИ"), linesValue,
                sectionLabel("СОСТОЯНИЕ"), stateValue,
                new Separator(),
                pauseButton, newGameButton, exitButton,
                controls);
        sidebar.setPrefWidth(280);
        sidebar.setMinWidth(280);
        sidebar.setAlignment(Pos.TOP_LEFT);
        sidebar.setPadding(new Insets(4, 0, 0, 14));

        HBox layout = new HBox(14, boardFrame, sidebar);
        layout.setAlignment(Pos.TOP_CENTER);
        layout.setPadding(new Insets(4, 24, 8, 24));

        Label header = styledLabel("ТЕТРИС · вариант 4", 22, "#f2c94c", true);
        VBox gameContent = new VBox(10, header, layout);
        gameContent.setAlignment(Pos.TOP_CENTER);
        gameContent.setPadding(new Insets(12, 0, 8, 0));

        finishOverlay = createFinishOverlay();
        finishOverlay.setManaged(false);
        finishOverlay.setVisible(false);

        gamePane = new StackPane(gameContent, finishOverlay);
        gamePane.setStyle("-fx-background-color: linear-gradient(to bottom, #101722, #0a0f17);");
        return gamePane;
    }

    private VBox createFinishOverlay() {
        Label title = styledLabel("Игра завершена", 28, "#f2c94c", true);
        finishReasonLabel = overlayTextLabel("");
        finishScoreLabel = overlayTextLabel("");
        finishLinesLabel = overlayTextLabel("");
        finishScoreLabel.setStyle("-fx-text-fill: #ffffff; -fx-font-family: 'Segoe UI'; "
                + "-fx-font-size: 18px; -fx-font-weight: bold;");
        finishSaveLabel = overlayTextLabel("");
        finishSoundLabel = overlayTextLabel("");
        finishSoundLabel.setStyle("-fx-text-fill: #f2994a; -fx-font-family: 'Segoe UI'; "
                + "-fx-font-size: 13px; -fx-text-alignment: center;");

        Button newGameButton = createButton("Новая партия", "#2d9cdb");
        newGameButton.setOnAction(event -> startNewGame());
        Button exitButton = createButton("Выход", "#5a2a2a");
        exitButton.setOnAction(event -> {
            gravityTimeline.stop();
            stage.close();
        });
        HBox buttons = new HBox(14, newGameButton, exitButton);
        buttons.setAlignment(Pos.CENTER);

        finishCard = new VBox(12, title, finishReasonLabel, finishScoreLabel, finishLinesLabel,
                finishSaveLabel, finishSoundLabel, buttons);
        finishCard.setAlignment(Pos.CENTER);
        finishCard.setMaxWidth(540);
        finishCard.setPadding(new Insets(26, 28, 26, 28));
        finishCard.setStyle("-fx-background-color: #182230; -fx-background-radius: 14; "
                + "-fx-border-color: #3a4b63; -fx-border-width: 2px; -fx-border-radius: 14;");

        VBox overlay = new VBox(finishCard);
        overlay.setAlignment(Pos.CENTER);
        overlay.setStyle("-fx-background-color: rgba(8, 12, 18, 0.88);");
        return overlay;
    }

    private void startNewGame() {
        controller.newGame();
        finishOverlayShown = false;
        soundPlayedForCurrentGame = false;
        hideFinishOverlay();
        sceneRoot.getChildren().setAll(gamePane);
        updateView();
        if (gravityTimeline != null) {
            gravityTimeline.playFromStart();
        }
        sceneRoot.requestFocus();
    }

    private void togglePause() {
        GameState state = model.getState();
        if (state == GameState.PLAYING) {
            controller.pause();
            if (gravityTimeline != null) {
                gravityTimeline.pause();
            }
        } else if (state == GameState.PAUSED) {
            controller.resume();
            if (gravityTimeline != null) {
                gravityTimeline.play();
            }
        }
        updateView();
    }

    private void handleKeyPressed(KeyEvent event) {
        if (finishOverlayShown) {
            return;
        }
        KeyCode code = event.getCode();
        GameState state = model.getState();
        if (state == GameState.WAITING) {
            if (code == KeyCode.ENTER || code == KeyCode.SPACE) {
                startNewGame();
                event.consume();
            }
            return;
        }
        if (state == GameState.PLAYING) {
            boolean handled = true;
            switch (code) {
                case LEFT -> {
                    controller.moveLeft();
                    afterModelChange();
                }
                case RIGHT -> {
                    controller.moveRight();
                    afterModelChange();
                }
                case DOWN -> {
                    controller.softDrop();
                    afterModelChange();
                }
                case UP -> {
                    controller.rotateClockwise();
                    afterModelChange();
                }
                case P -> togglePause();
                default -> handled = false;
            }
            if (handled) {
                event.consume();
            }
        } else if (state == GameState.PAUSED && code == KeyCode.P) {
            togglePause();
            event.consume();
        }
    }

    /** Вызывается после каждого шага таймера или команды игрока. */
    private void afterModelChange() {
        updateView();
        FinishStatus status = controller.checkFinished();
        if (status == FinishStatus.RECORDED || status == FinishStatus.SAVE_FAILED) {
            showGameOver(status);
        }
    }

    private void showGameOver(FinishStatus status) {
        if (gravityTimeline != null) {
            gravityTimeline.stop();
        }
        if (finishOverlayShown) {
            return;
        }
        finishOverlayShown = true;

        finishReasonLabel.setText("Причина: " + TetrisModel.GAME_OVER_REASON);
        finishScoreLabel.setText("Итоговый счёт: " + model.getScore());
        finishLinesLabel.setText("Удалено линий: " + model.getLinesCleared());

        if (status == FinishStatus.RECORDED) {
            finishSaveLabel.setText("Результат сохранён в " + ResultStorage.DEFAULT_RELATIVE_PATH);
            finishSaveLabel.setStyle("-fx-text-fill: #7ee0a1; -fx-font-family: 'Segoe UI'; "
                    + "-fx-font-size: 14px; -fx-text-alignment: center;");
        } else {
            finishSaveLabel.setText("Не удалось сохранить результат: " + controller.getSaveErrorMessage());
            finishSaveLabel.setStyle("-fx-text-fill: #eb5757; -fx-font-family: 'Segoe UI'; "
                    + "-fx-font-size: 14px; -fx-text-alignment: center;");
        }

        if (finishSound != null) {
            finishSoundLabel.setText("");
            if (!soundPlayedForCurrentGame) {
                finishSound.play();
                soundPlayedForCurrentGame = true;
            }
        } else {
            finishSoundLabel.setText(soundWarning != null
                    ? soundWarning
                    : "Звук завершения недоступен.");
        }

        finishOverlay.setManaged(true);
        finishOverlay.setVisible(true);
        finishOverlay.toFront();
    }

    private void hideFinishOverlay() {
        if (finishOverlay != null) {
            finishOverlay.setVisible(false);
            finishOverlay.setManaged(false);
        }
    }

    private void updateView() {
        if (scoreValue == null) {
            return;
        }
        scoreValue.setText(String.valueOf(model.getScore()));
        linesValue.setText(String.valueOf(model.getLinesCleared()));
        stateValue.setText(stateText(model.getState()));

        boolean canPause = model.getState() == GameState.PLAYING || model.getState() == GameState.PAUSED;
        pauseButton.setDisable(!canPause);
        pauseButton.setText(model.getState() == GameState.PAUSED ? "Продолжить (P)" : "Пауза (P)");

        drawBoard();
    }

    private void drawBoard() {
        if (canvas == null) {
            return;
        }
        GraphicsContext g = canvas.getGraphicsContext2D();
        g.setFill(BOARD_BACKGROUND);
        g.fillRect(0, 0, BOARD_WIDTH, BOARD_HEIGHT);

        // Сетка поля
        g.setStroke(GRID_COLOR);
        g.setLineWidth(1);
        for (int col = 1; col < TetrisModel.COLUMNS; col++) {
            double x = col * CELL_SIZE + 0.5;
            g.strokeLine(x, 0, x, BOARD_HEIGHT);
        }
        for (int row = 1; row < TetrisModel.ROWS; row++) {
            double y = row * CELL_SIZE + 0.5;
            g.strokeLine(0, y, BOARD_WIDTH, y);
        }

        // Закреплённые клетки
        int[][] board = model.getBoardCopy();
        for (int row = 0; row < TetrisModel.ROWS; row++) {
            for (int col = 0; col < TetrisModel.COLUMNS; col++) {
                int value = board[row][col];
                if (value > 0) {
                    drawCell(g, col, row, PIECE_COLORS[Math.min(value - 1, PIECE_COLORS.length - 1)]);
                }
            }
        }

        // Текущая падающая фигура
        Tetromino piece = model.getCurrentPiece();
        if (piece != null && model.getState() != GameState.GAME_OVER) {
            Color color = PIECE_COLORS[piece.getType().ordinal()];
            for (Tetromino.Cell cell : piece.getCells()) {
                if (cell.y() >= 0 && cell.y() < TetrisModel.ROWS
                        && cell.x() >= 0 && cell.x() < TetrisModel.COLUMNS) {
                    drawCell(g, cell.x(), cell.y(), color);
                }
            }
        }
    }

    private void drawCell(GraphicsContext g, int column, int row, Color color) {
        double x = column * CELL_SIZE;
        double y = row * CELL_SIZE;
        g.setFill(color);
        g.fillRoundRect(x + 2, y + 2, CELL_SIZE - 4, CELL_SIZE - 4, 5, 5);
        g.setFill(color.brighter());
        g.fillRect(x + 5, y + 5, CELL_SIZE - 10, 4);
        g.setStroke(color.darker());
        g.setLineWidth(1);
        g.strokeRoundRect(x + 2, y + 2, CELL_SIZE - 4, CELL_SIZE - 4, 5, 5);
    }

    private String stateText(GameState state) {
        return switch (state) {
            case WAITING -> "Ожидание";
            case PLAYING -> "Игра";
            case PAUSED -> "Пауза";
            case GAME_OVER -> "Завершено";
        };
    }

    private Label styledLabel(String text, double size, String color, boolean bold) {
        Label label = new Label(text);
        label.setFont(Font.font("Segoe UI", bold ? FontWeight.BOLD : FontWeight.NORMAL, size));
        label.setStyle("-fx-text-fill: " + color + ";");
        return label;
    }

    private Label valueLabel() {
        Label label = new Label("0");
        label.setFont(Font.font("Segoe UI", FontWeight.BOLD, 30));
        label.setStyle("-fx-text-fill: #ffffff;");
        return label;
    }

    private Label sectionLabel(String text) {
        Label label = new Label(text);
        label.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
        label.setStyle("-fx-text-fill: #8fa1b8;");
        return label;
    }

    private Label overlayTextLabel(String text) {
        Label label = new Label(text);
        label.setWrapText(true);
        label.setMaxWidth(470);
        label.setTextAlignment(TextAlignment.CENTER);
        label.setStyle("-fx-text-fill: #d7e0ec; -fx-font-family: 'Segoe UI'; -fx-font-size: 15px;");
        return label;
    }

    private Button createButton(String text, String baseColor) {
        Button button = new Button(text);
        button.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        button.setPrefWidth(210);
        button.setPrefHeight(38);
        button.setStyle("-fx-background-color: " + baseColor + "; -fx-text-fill: white; "
                + "-fx-background-radius: 8; -fx-cursor: hand; -fx-padding: 6 14 6 14;");
        button.setOnMouseEntered(event -> button.setOpacity(0.88));
        button.setOnMouseExited(event -> button.setOpacity(1.0));
        return button;
    }

    @Override
    public void stop() {
        if (gravityTimeline != null) {
            gravityTimeline.stop();
        }
        if (finishSound != null) {
            finishSound.stop();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
