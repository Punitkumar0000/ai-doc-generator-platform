package com.mock.docgenerator.Service;

import com.mock.docgenerator.Model.CodeRequest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.client.RestTemplate;
import org.springframework.test.web.client.MockRestServiceServer;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class DocServiceTest {

    private static final String AI_URL = "http://ai-service/generate-docs";

    @Test
    void generateDocsPostsRequestToConfiguredAiService() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        DocService service = new DocService(restTemplate, AI_URL);

        CodeRequest request = new CodeRequest();
        request.setCode("class Example {}");
        request.setLanguage("java");

        server.expect(requestTo(AI_URL))
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(content().json("{\"code\":\"class Example {}\",\"language\":\"java\"}"))
                .andRespond(withSuccess("{\"result\":\"Documented\"}", MediaType.APPLICATION_JSON));

        String response = service.generateDocs(request);

        assertThat(response).contains("Documented");
        server.verify();
    }

    @Test
    void processFileReadsFileContentAndForwardsLanguage() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        DocService service = new DocService(restTemplate, AI_URL);
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "example.py",
                "text/plain",
                "def hello():\n    return 'hi'\n".getBytes(StandardCharsets.UTF_8)
        );

        server.expect(requestTo(AI_URL))
                .andExpect(content().json("{\"code\":\"def hello():\\n    return 'hi'\\n\",\"language\":\"python\"}"))
                .andRespond(withSuccess("{\"result\":\"Python docs\"}", MediaType.APPLICATION_JSON));

        String response = service.processFile(file, "python");

        assertThat(response).contains("Python docs");
        server.verify();
    }
}
