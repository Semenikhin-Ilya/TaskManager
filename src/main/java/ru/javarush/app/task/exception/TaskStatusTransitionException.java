package ru.javarush.app.task.exception;

public class TaskStatusTransitionException extends RuntimeException {
    public TaskStatusTransitionException(String message) {
        super(message);
    }
}
