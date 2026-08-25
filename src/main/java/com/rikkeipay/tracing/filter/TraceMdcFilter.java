package com.rikkeipay.tracing.filter;

import io.opentelemetry.api.trace.Span;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class TraceMdcFilter extends OncePerRequestFilter {

    private static final String TRACE_ID_KEY = "trace_id";

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        try {
            // Trích xuất traceId từ ngữ cảnh OpenTelemetry hiện tại
            String traceId = Span.current().getSpanContext().getTraceId();

            if (traceId != null && !traceId.equals("00000000000000000000000000000000")) {
                // Nạp traceId vào SLF4J MDC
                MDC.put(TRACE_ID_KEY, traceId);
            } else {
                // Hỗ trợ tự sinh Trace nếu chưa có (trong môi trường test)
                // String generatedTraceId = java.util.UUID.randomUUID().toString().replace("-", "");
                // MDC.put(TRACE_ID_KEY, generatedTraceId);
                MDC.put(TRACE_ID_KEY, "NO_OTEL_TRACE");
            }

            // Tiếp tục vòng đời xử lý Filter Chain
            filterChain.doFilter(request, response);
            
        } finally {
            // CƠ CHẾ AN TOÀN BẮT BUỘC: Xoá context để ngăn rò rỉ bộ nhớ/nhiễm chéo Thread
            MDC.clear();
        }
    }
}
