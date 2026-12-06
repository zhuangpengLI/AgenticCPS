package com.qiji.cps.framework.web.core.handler;

import com.qiji.cps.framework.common.biz.infra.logger.ApiErrorLogCommonApi;
import com.qiji.cps.framework.web.config.WebProperties;
import com.qiji.cps.framework.web.core.util.WebFrameworkUtils;
import jakarta.servlet.Filter;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletResponseWrapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageNotWritableException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.async.AsyncRequestNotUsableException;
import org.springframework.web.context.request.async.AsyncRequestTimeoutException;

import java.io.IOException;
import java.io.UncheckedIOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GlobalExceptionHandlerTest {

    private ApiErrorLogCommonApi apiErrorLogApi;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        new WebFrameworkUtils(new WebProperties());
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

    @Test
    void handlesHttpMessageNotWritableCausedByAsyncRequestNotUsableWithoutErrorLog() throws Exception {
        MvcResult result = mockMvc.perform(get("/json-client-abort-async"))
                .andReturn();

        assertEquals("", result.getResponse().getContentAsString());
        assertInstanceOf(HttpMessageNotWritableException.class, result.getResolvedException());
        verifyNoInteractions(apiErrorLogApi);
    }

    @Test
    void handlesHttpMessageNotWritableCausedByClientAbortIoExceptionWithoutErrorLog() throws Exception {
        MvcResult result = mockMvc.perform(get("/json-client-abort-io"))
                .andReturn();

        assertEquals("", result.getResponse().getContentAsString());
        assertInstanceOf(HttpMessageNotWritableException.class, result.getResolvedException());
        verifyNoInteractions(apiErrorLogApi);
    }

    @Test
    void handlesRealHttpMessageNotWritableOnUncommittedResponseAsServerError() throws Exception {
        MvcResult result = mockMvc.perform(get("/json-real-write-error"))
                .andExpect(status().isOk())
                .andReturn();

        assertTrue(result.getResponse().getContentAsString().contains("\"code\":500"));
        assertInstanceOf(HttpMessageNotWritableException.class, result.getResolvedException());
        verify(apiErrorLogApi).createApiErrorLogAsync(any());
    }

    @Test
    void handlesRealHttpMessageNotWritableOnCommittedResponseWithoutSecondaryWrite() throws Exception {
        MvcResult result = mockMvc.perform(get("/json-real-write-error-committed"))
                .andReturn();

        assertEquals("", result.getResponse().getContentAsString());
        assertInstanceOf(HttpMessageNotWritableException.class, result.getResolvedException());
        verify(apiErrorLogApi).createApiErrorLogAsync(any());
    }

    @Test
    void handlesWrappedAsyncRequestNotUsableInDefaultExceptionHandlerWithoutErrorLog() throws Exception {
        MvcResult result = mockMvc.perform(get("/wrapped-client-disconnect"))
                .andReturn();

        assertEquals("", result.getResponse().getContentAsString());
        assertInstanceOf(UncheckedIOException.class, result.getResolvedException());
        verifyNoInteractions(apiErrorLogApi);
    }

    @Test
    void doesNotSwallowOutboundIoExceptionInDefaultExceptionHandler() throws Exception {
        MvcResult result = mockMvc.perform(get("/outbound-io-reset"))
                .andExpect(status().isOk())
                .andReturn();

        assertTrue(result.getResponse().getContentAsString().contains("\"code\":500"));
        assertInstanceOf(IOException.class, result.getResolvedException());
        verify(apiErrorLogApi).createApiErrorLogAsync(any());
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

        @GetMapping("/json-client-abort-async")
        void jsonClientAbortAsync(HttpServletResponse response) throws IOException {
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.flushBuffer();
            IOException rootCause = new IOException("你的主机中的软件中止了一个已建立的连接。");
            AsyncRequestNotUsableException asyncEx = new AsyncRequestNotUsableException(
                    "ServletOutputStream failed to write: " + rootCause, rootCause);
            RuntimeException databindEx = new RuntimeException("Databind wrapper", asyncEx);
            throw new HttpMessageNotWritableException("Could not write JSON: " + asyncEx.getMessage(), databindEx);
        }

        @GetMapping("/json-client-abort-io")
        void jsonClientAbortIo(HttpServletResponse response) throws IOException {
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.flushBuffer();
            IOException rootCause = new IOException("Broken pipe");
            throw new HttpMessageNotWritableException("Could not write JSON: Broken pipe", rootCause);
        }

        @GetMapping("/json-real-write-error")
        void jsonRealWriteError() {
            throw new HttpMessageNotWritableException("Could not write JSON: Direct self-reference leading to cycle",
                    new IllegalStateException("Circular reference"));
        }

        @GetMapping("/json-real-write-error-committed")
        void jsonRealWriteErrorCommitted(HttpServletResponse response) throws IOException {
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.flushBuffer();
            throw new HttpMessageNotWritableException("Could not write JSON: Getter failed",
                    new IllegalStateException("Getter failed"));
        }

        @GetMapping("/wrapped-client-disconnect")
        void wrappedClientDisconnect(HttpServletResponse response) throws IOException {
            response.setContentType(MediaType.APPLICATION_OCTET_STREAM_VALUE);
            response.flushBuffer();
            throw new UncheckedIOException(new AsyncRequestNotUsableException("Client aborted"));
        }

        @GetMapping("/outbound-io-reset")
        void outboundIoReset() throws IOException {
            throw new IOException("Connection reset by peer");
        }
    }

}
