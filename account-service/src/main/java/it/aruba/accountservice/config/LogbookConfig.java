package it.aruba.accountservice.config;

import io.micrometer.tracing.Tracer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.zalando.logbook.Correlation;
import org.zalando.logbook.CorrelationId;
import org.zalando.logbook.HttpLogWriter;
import org.zalando.logbook.Logbook;
import org.zalando.logbook.Precorrelation;
import org.zalando.logbook.core.DefaultCorrelationId;

@Configuration(proxyBeanMethods = false)
public class LogbookConfig {

  private static final Logger LOG = LoggerFactory.getLogger(Logbook.class);

  @Bean
  CorrelationId logbookCorrelationId(Tracer tracer) {
    CorrelationId fallback = new DefaultCorrelationId();
    return request -> {
      var span = tracer.currentSpan();
      return span == null ? fallback.generate(request) : span.context().traceId();
    };
  }

  @Bean
  HttpLogWriter logbookHttpLogWriter() {
    return new HttpLogWriter() {
      @Override
      public boolean isActive() {
        return LOG.isInfoEnabled();
      }

      @Override
      public void write(Precorrelation precorrelation, String request) {
        LOG.info("{}", request);
      }

      @Override
      public void write(Correlation correlation, String response) {
        LOG.info("{}", response);
      }
    };
  }
}
