package ru.javarush.app.task.exception;

public class TaskEditingNotAllowedException extends RuntimeException {
    public TaskEditingNotAllowedException(String message) {
        super(message);
    }
}
