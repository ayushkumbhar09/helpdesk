package com.ayushkumbhar.helpdesk.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.ayushkumbhar.helpdesk.config.AiProperties;
import com.ayushkumbhar.helpdesk.entity.Priority;
import com.ayushkumbhar.helpdesk.exception.AiUnavailableException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/** Uses a fake provider, so the tests need no key and cost nothing. */
class AiClientTest {

    private static final List<String> CATEGORIES = List.of("Hardware", "Network");

    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer provider = MockRestServiceServer.bindTo(builder).build();
    private final AiClient aiClient = new AiClient(
            builder, new AiProperties("https://ai.example.com/v1", "test-key", "test-model", 10));

    @Test
    void sendsTheAllowedValuesAndReadsTheAnswer() {
        provider.expect(requestTo("https://ai.example.com/v1/chat/completions"))
                .andExpect(header("Authorization", "Bearer test-key"))
                .andExpect(jsonPath("$.model").value("test-model"))
                .andExpect(jsonPath("$.response_format.json_schema.schema.properties.category.enum[1]")
                        .value("Network"))
                .andRespond(withSuccess("""
                        {"id": "1", "choices": [{"index": 0, "message": {"role": "assistant", "content":
                        "{\\"category\\": \\"Network\\", \\"priority\\": \\"HIGH\\", \\"reply\\": \\"Hello\\"}"}}]}
                        """, MediaType.APPLICATION_JSON));

        assertThat(aiClient.triage("VPN down", "Cannot connect", CATEGORIES))
                .isEqualTo(new Triage("Network", Priority.HIGH, "Hello"));
        provider.verify();
    }

    @Test
    void aProviderErrorBecomesAClearException() {
        provider.expect(requestTo("https://ai.example.com/v1/chat/completions")).andRespond(withServerError());

        assertThatThrownBy(() -> aiClient.triage("VPN down", "Cannot connect", CATEGORIES))
                .isInstanceOf(AiUnavailableException.class);
    }

    @Test
    void anAnswerThatIsNotTheAgreedJsonIsRefused() {
        provider.expect(requestTo("https://ai.example.com/v1/chat/completions")).andRespond(withSuccess("""
                {"choices": [{"message": {"content": "I think this is urgent!"}}]}
                """, MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> aiClient.triage("VPN down", "Cannot connect", CATEGORIES))
                .isInstanceOf(AiUnavailableException.class);
    }
}
