package dev.narcissist.opsassistant;

import java.net.ConnectException;

import io.netty.handler.timeout.ReadTimeoutException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.ResourceAccessException;

@RestControllerAdvice
public class AskExceptionHandler {

    @ExceptionHandler(ResourceAccessException.class)
    public ProblemDetail handleOllamaFailure(ResourceAccessException e) {
        Throwable cause = e.getMostSpecificCause();

        if (cause instanceof ConnectException) {
            return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
                    "The AI model is unavailable, please try again shortly.");
        }

        if (cause instanceof ReadTimeoutException) {
            return ProblemDetail.forStatusAndDetail(HttpStatus.GATEWAY_TIMEOUT,
                    "The AI model took too long to answer.");
        }

        return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR,
                "Something went wrong while asking the AI model.");
    }

    @ExceptionHandler(EmptyAnswerException.class)
    public ProblemDetail handleEmptyAnswer() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY,
                "The AI model returned an empty answer, please try again.");
    }
}
