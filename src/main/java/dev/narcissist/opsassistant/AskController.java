package dev.narcissist.opsassistant;

import jakarta.validation.Valid;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AskController {

	private final ChatClient chatClient;

	public AskController(ChatClient.Builder chatClientBuilder) {
		this.chatClient = chatClientBuilder.build();
	}

	@PostMapping("/ask")
	public AskResponse ask(@Valid @RequestBody AskRequest request) {
		String answer = chatClient.prompt()
				.user(request.question())
				.call()
				.content();

		if (!StringUtils.hasText(answer)) {
			throw new EmptyAnswerException();
		}

		return new AskResponse(answer);
	}

}
