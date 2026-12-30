package dev.narcissist.opsassistant;

import java.io.IOException;
import java.net.ConnectException;
import java.util.List;

import io.netty.handler.timeout.ReadTimeoutException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.chat.client.autoconfigure.ChatClientAutoConfiguration;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.web.client.ResourceAccessException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AskController.class)
@ImportAutoConfiguration(ChatClientAutoConfiguration.class)
class AskControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private ChatModel chatModel;

	@Test
	void validQuestionReturnsAnswer() throws Exception {
		// ChatClient derives each request's options from the model's, so a null here would fail.
		when(chatModel.getOptions()).thenReturn(ChatOptions.builder().build());
		when(chatModel.call(any(Prompt.class)))
				.thenReturn(new ChatResponse(List.of(new Generation(new AssistantMessage("Restart the pod.")))));

		ask("""
				{"question": "How do I fix it?"}""")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.answer").value("Restart the pod."));

		ArgumentCaptor<Prompt> prompt = ArgumentCaptor.forClass(Prompt.class);
		verify(chatModel).call(prompt.capture());
		assertThat(prompt.getValue().getUserMessage().getText()).isEqualTo("How do I fix it?");
	}

	@Test
	void blankQuestionReturns400WithoutCallingModel() throws Exception {
		ask("""
				{"question": "   "}""")
				.andExpect(status().isBadRequest());

		verifyNoInteractions(chatModel);
	}

	@Test
	void missingQuestionReturns400WithoutCallingModel() throws Exception {
		ask("{}")
				.andExpect(status().isBadRequest());

		verifyNoInteractions(chatModel);
	}

	@Test
	void questionOver2000CharactersReturns400WithoutCallingModel() throws Exception {
		ask("""
				{"question": "%s"}""".formatted("a".repeat(2001)))
				.andExpect(status().isBadRequest());

		verifyNoInteractions(chatModel);
	}

	private ResultActions ask(String json) throws Exception {
		return mockMvc.perform(post("/ask").contentType(MediaType.APPLICATION_JSON).content(json));
	}

	@Test
	void ollamaDownReturns503() throws Exception {
		when(chatModel.getOptions()).thenReturn(ChatOptions.builder().build());
		when(chatModel.call(any(Prompt.class)))
				.thenThrow(new ResourceAccessException("down", new ConnectException("Connection refused")));

		ask("""
			{"question": "How do I fix it?"}""")
				.andExpect(status().isServiceUnavailable());
	}

	@Test
	void ollamaTooSlowReturns504() throws Exception {
		when(chatModel.getOptions()).thenReturn(ChatOptions.builder().build());
		when(chatModel.call(any(Prompt.class)))
				.thenThrow(new ResourceAccessException("slow",
						new IOException("read failed", new ReadTimeoutException())));

		ask("""
			{"question": "How do I fix it?"}""")
				.andExpect(status().isGatewayTimeout());
	}

	@Test
	void blankAnswerReturns502() throws Exception {
		when(chatModel.getOptions()).thenReturn(ChatOptions.builder().build());
		when(chatModel.call(any(Prompt.class)))
				.thenReturn(new ChatResponse(List.of(new Generation(new AssistantMessage(" ")))));

		ask("""
			{"question": "How do I fix it?"}""")
				.andExpect(status().isBadGateway());
	}
}
