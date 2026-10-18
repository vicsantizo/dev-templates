package com.example.template.features.example.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.template.MinioTestcontainersConfiguration;
import com.example.template.TestcontainersConfiguration;
import com.jayway.jsonpath.JsonPath;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MinioTestcontainersConfiguration.class})
class ExampleControllerTest {

    @Autowired
    MockMvc mvc;

    @Test
    void createReturnsTheEnvelopeWith201() throws Exception {
        mvc.perform(post("/api/examples")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"First\",\"description\":\"Hello\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").isNotEmpty())
                .andExpect(jsonPath("$.data.name").value("First"))
                .andExpect(jsonPath("$.error").doesNotExist())
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
    }

    @Test
    void invalidBodyReturnsValidationErrorWithFieldDetails() throws Exception {
        mvc.perform(post("/api/examples")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.error.details", hasSize(1)))
                .andExpect(jsonPath("$.error.details[0].field").value("name"))
                .andExpect(jsonPath("$.error.details[0].code").value("NotBlank"));
    }

    @Test
    void invalidQueryParameterReturnsValidationError() throws Exception {
        mvc.perform(get("/api/examples").param("size", "500"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.error.details[0].field").value("size"));
    }

    @Test
    void malformedJsonReturnsBadRequest() throws Exception {
        mvc.perform(post("/api/examples")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("BAD_REQUEST"));
    }

    @Test
    void unknownIdReturnsFeatureErrorCode() throws Exception {
        mvc.perform(get("/api/examples/does-not-exist"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("EXAMPLE_NOT_FOUND"))
                .andExpect(jsonPath("$.error.message").value("The example does not exist."));
    }

    @Test
    void unknownRouteReturnsNotFound() throws Exception {
        mvc.perform(get("/api/nothing-here"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
    }

    @Test
    void wrongMethodReturnsMethodNotAllowed() throws Exception {
        mvc.perform(delete("/api/examples"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.error.code").value("METHOD_NOT_ALLOWED"));
    }

    @Test
    void listReturnsAPage() throws Exception {
        create("Listed");
        mvc.perform(get("/api/examples").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items", hasSize(1)))
                .andExpect(jsonPath("$.data.page").value(0))
                .andExpect(jsonPath("$.data.size").value(1));
    }

    @Test
    void attachmentIsStoredInMinioAndServedThroughAPresignedUrl() throws Exception {
        String id = create("With file");
        byte[] bytes = "hello minio".getBytes();

        mvc.perform(multipart("/api/examples/{id}/attachment", id)
                        .file(new MockMultipartFile("file", "hello.txt", "text/plain", bytes))
                        .with(request -> {
                            request.setMethod("PUT");
                            return request;
                        }))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.attachment.fileName").value("hello.txt"))
                .andExpect(jsonPath("$.data.attachment.size").value(bytes.length));

        String body = mvc.perform(get("/api/examples/{id}/attachment/url", id))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        String url = JsonPath.read(body, "$.data.url");

        try (HttpClient http = HttpClient.newHttpClient()) {
            HttpResponse<byte[]> download =
                    http.send(HttpRequest.newBuilder(URI.create(url)).build(), HttpResponse.BodyHandlers.ofByteArray());
            assertThat(download.statusCode()).isEqualTo(200);
            assertThat(download.body()).isEqualTo(bytes);
        }
    }

    @Test
    void attachmentUrlWithoutAttachmentReturnsFeatureErrorCode() throws Exception {
        String id = create("No file");
        mvc.perform(get("/api/examples/{id}/attachment/url", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("EXAMPLE_ATTACHMENT_NOT_FOUND"));
    }

    @Test
    void deleteRemovesTheExample() throws Exception {
        String id = create("To delete");
        mvc.perform(delete("/api/examples/{id}", id)).andExpect(status().isOk());
        mvc.perform(get("/api/examples/{id}", id)).andExpect(status().isNotFound());
    }

    private String create(String name) throws Exception {
        String body = mvc.perform(post("/api/examples")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + name + "\"}"))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return JsonPath.read(body, "$.data.id");
    }
}
