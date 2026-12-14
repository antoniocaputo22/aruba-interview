package it.aruba.accountservice.config;

import io.micrometer.tracing.Tracer;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(Ordered.LOWEST_PRECEDENCE)
@RequiredArgsConstructor
public class TraceIdConfig implements Filter {

  private final Tracer tracer;

  @Override
  @SneakyThrows
  public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain) {
    try {
      String traceId =
          tracer.currentSpan() != null
              ? Objects.requireNonNull(tracer.currentSpan()).context().traceId()
              : "no-trace";
      MDC.put("traceId", traceId);
      chain.doFilter(request, response);
    } finally {
      MDC.remove("traceId");
    }
  }
}
