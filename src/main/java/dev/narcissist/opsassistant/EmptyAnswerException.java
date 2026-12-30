package dev.narcissist.opsassistant;

public class EmptyAnswerException extends RuntimeException{
    public EmptyAnswerException() {
        super("The AI model returned an empty answer");
    }
}