package com.example.template.shared.config;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.template.shared.api.ApiResponse;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * CORS on its own test endpoint, so it doesn't depend on any feature.
 */
class CorsConfigTest {

    private static final String DEV_SERVER = "http://localhost:5173";
    private static final String PATH = "/api/cors-test";

    @RestController
    static class TestEndpoint {

        @GetMapping(PATH)
        ApiResponse<String> get() {
            return ApiResponse.ok("ok");
        }

        @PostMapping(PATH)
        ApiResponse<String> post() {
            return ApiResponse.ok("ok");
        }
    }

    @Nested
    @WebMvcTest(controllers = TestEndpoint.class, properties = "app.cors.allowed-origins=" + DEV_SERVER)
    @Import(TestEndpoint.class)
    class WithAllowedOrigins {

        @Autowired
        MockMvc mvc;

        @Test
        void preflightFromAllowedOriginSucceeds() throws Exception {
            mvc.perform(options(PATH)
                            .header(HttpHeaders.ORIGIN, DEV_SERVER)
                            .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST")
                            .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "content-type"))
                    .andExpect(status().isOk())
                    .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, DEV_SERVER))
                    .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_MAX_AGE, "3600"));
        }

        @Test
        void requestFromAllowedOriginGetsTheHeader() throws Exception {
            mvc.perform(get(PATH).header(HttpHeaders.ORIGIN, DEV_SERVER))
                    .andExpect(status().isOk())
                    .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, DEV_SERVER));
        }

        @Test
        void preflightFromOtherOriginIsRejected() throws Exception {
            mvc.perform(options(PATH)
                            .header(HttpHeaders.ORIGIN, "https://evil.example")
                            .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST"))
                    .andExpect(status().isForbidden())
                    .andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
        }
    }

    @Nested
    @WebMvcTest(controllers = TestEndpoint.class, properties = "app.cors.allowed-origins=")
    @Import(TestEndpoint.class)
    class WithEmptyList {

        @Autowired
        MockMvc mvc;

        @Test
        void noOriginIsAllowed() throws Exception {
            mvc.perform(get(PATH).header(HttpHeaders.ORIGIN, DEV_SERVER))
                    .andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
        }
    }
}
