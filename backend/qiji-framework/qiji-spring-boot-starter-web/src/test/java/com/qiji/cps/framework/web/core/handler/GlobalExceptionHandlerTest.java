package com.qiji.cps.framework.web.core.handler;

import com.qiji.cps.framework.common.biz.infra.logger.ApiErrorLogCommonApi;
import jakarta.servlet.Filter;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletResponseWrapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.async.AsyncRequestNotUsableException;
import org.springframework.web.context.request.async.AsyncRequestTimeoutException;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GlobalExceptionHandlerTest {

    private ApiErrorLogCommonApi apiErrorLogApi;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        apiErrorLogApi = mock(ApiErrorLogCommonApi.class);
        GlobalExceptionHandler handler = new GlobalExceptionHandler("qiji-server", apiErrorLogApi);
        // Mirror Tomcat's Servlet spec behavior: once committed, setHeader is a no-op so
        // preset Content-Type: text/event-stream stays intact during exception handling.
        Filter preserveCommittedHeadersFilter = (request, response, chain) -> {
            HttpServletResponse wrapped = new HttpServletResponseWrapper((HttpServletResponse) response) {
                @Override
                public void setHeader(String name, String value) {
                    if (!isCommitted()) {
                        super.setHeader(name, value);
                    }
                }
            };
            chain.doFilter(request, wrapped);
        };
        mockMvc = MockMvcBuilders.standaloneSetup(new SseTimeoutTestController())
                .setControllerAdvice(handler)
                .addFilters(preserveCommittedHeadersFilter)
                .build();
    }

    @Test
    void handlesAsyncRequestTimeoutOnCommittedSseWithoutConverterFailure() throws Exception {
        MvcResult result = mockMvc.perform(get("/sse-committed-timeout"))
                .andReturn();

        assertEquals(HttpServletResponse.SC_OK, result.getResponse().getStatus());
        assertTrue(result.getResponse().getContentType().startsWith(MediaType.TEXT_EVENT_STREAM_VALUE));
        assertEquals("", result.getResponse().getContentAsString());
        assertInstanceOf(AsyncRequestTimeoutException.class, result.getResolvedException());
        verifyNoInteractions(apiErrorLogApi);
    }

    @Test
    void handlesAsyncRequestTimeoutOnUncommittedSseWithServiceUnavailableAndNoJsonBody() throws Exception {
        MvcResult result = mockMvc.perform(get("/sse-uncommitted-timeout"))
                .andExpect(status().isServiceUnavailable())
                .andReturn();

        assertEquals("", result.getResponse().getContentAsString());
        assertInstanceOf(AsyncRequestTimeoutException.class, result.getResolvedException());
        verifyNoInteractions(apiErrorLogApi);
    }

    @Test
    void handlesAsyncRequestNotUsableOnCommittedSseWithoutConverterFailure() throws Exception {
        MvcResult result = mockMvc.perform(get("/sse-client-disconnect"))
                .andReturn();

        assertEquals(HttpServletResponse.SC_OK, result.getResponse().getStatus());
        assertTrue(result.getResponse().getContentType().startsWith(MediaType.TEXT_EVENT_STREAM_VALUE));
        assertEquals("", result.getResponse().getContentAsString());
        assertInstanceOf(AsyncRequestNotUsableException.class, result.getResolvedException());
        verifyNoInteractions(apiErrorLogApi);
    }

    @RestController
    static class SseTimeoutTestController {

        @GetMapping("/sse-committed-timeout")
        void committedTimeout(HttpServletResponse response) throws IOException {
            response.setContentType(MediaType.TEXT_EVENT_STREAM_VALUE);
            response.flushBuffer();
            throw new AsyncRequestTimeoutException();
        }

        @GetMapping("/sse-uncommitted-timeout")
        void uncommittedTimeout(HttpServletResponse response) {
            response.setContentType(MediaType.TEXT_EVENT_STREAM_VALUE);
            throw new AsyncRequestTimeoutException();
        }

        @GetMapping("/sse-client-disconnect")
        void clientDisconnect(HttpServletResponse response) throws IOException {
            response.setContentType(MediaType.TEXT_EVENT_STREAM_VALUE);
            response.flushBuffer();
            throw new AsyncRequestNotUsableException("Broken pipe");
        }
    }

}
