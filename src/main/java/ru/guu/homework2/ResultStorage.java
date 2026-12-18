package ru.guu.homework2;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/**
 * Сохранение результата завершённой партии в текстовый файл UTF-8.
 * Существующие строки не перезаписываются: новая строка добавляется в конец.
 */
public final class ResultStorage {
    public static final String DEFAULT_RELATIVE_PATH = "data/results.txt";
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private final Path filePath;

    public ResultStorage(Path filePath) {
        this.filePath = Objects.requireNonNull(filePath, "Путь к файлу результатов не может быть null");
    }

    /** Хранилище по умолчанию: data/results.txt в рабочей папке приложения. */
    public static ResultStorage withDefaultLocation() {
        return new ResultStorage(Paths.get("data", "results.txt"));
    }

    public Path getFilePath() {
        return filePath;
    }

    /** Строка результата в согласованном формате. */
    public String formatLine(LocalDateTime finishedAt, int score) {
        Objects.requireNonNull(finishedAt, "Время завершения партии не может быть null");
        if (score < 0) {
            throw new IllegalArgumentException("Счёт не может быть отрицательным");
        }
        return FORMATTER.format(finishedAt) + " Score: " + score
                + " Game: Tetris Result: GameOver";
    }

    /** Добавляет одну строку результата; при необходимости создаёт каталог и файл. */
    public void saveResult(int score, LocalDateTime finishedAt) throws IOException {
        String line = formatLine(finishedAt, score) + "\n";
        Path parent = filePath.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Files.writeString(filePath, line, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    /** Сохраняет результат с текущими системными датой и временем. */
    public void saveResult(int score) throws IOException {
        saveResult(score, LocalDateTime.now());
    }
}
