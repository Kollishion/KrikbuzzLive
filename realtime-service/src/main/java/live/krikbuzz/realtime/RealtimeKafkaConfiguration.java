package live.krikbuzz.realtime;

import io.micrometer.core.instrument.MeterRegistry;
import org.apache.kafka.common.TopicPartition;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
public class RealtimeKafkaConfiguration {
    @Bean
    DeadLetterPublishingRecoverer deadLetterRecoverer(KafkaTemplate<Object, Object> template,
                                                       MeterRegistry registry,
                                                       @Value("${match.events.topic:match.events.v1}") String topic) {
        var recoverer = new DeadLetterPublishingRecoverer(template,
                (record, exception) -> new TopicPartition(record.topic() + ".DLT", record.partition()));
        recoverer.setFailIfSendResultIsError(true);
        return recoverer;
    }

    @Bean
    CommonErrorHandler kafkaErrorHandler(DeadLetterPublishingRecoverer recoverer, MeterRegistry registry,
                                         @Value("${kafka.retry.interval-ms:1000}") long retryInterval,
                                         @Value("${kafka.retry.count:3}") long retryCount) {
        var routedCounter = registry.counter("kafka.dlt.routed");
        var handler = new DefaultErrorHandler((record, exception) -> {
            recoverer.accept(record, exception);
            routedCounter.increment();
        }, new FixedBackOff(retryInterval, retryCount));
        handler.addNotRetryableExceptions(InvalidMatchEventException.class);
        return handler;
    }

    @Bean
    ConcurrentKafkaListenerContainerFactory<String, String> kafkaListenerContainerFactory(
            ConsumerFactory<String, String> consumerFactory, CommonErrorHandler kafkaErrorHandler) {
        var factory = new ConcurrentKafkaListenerContainerFactory<String, String>();
        factory.setConsumerFactory(consumerFactory);
        factory.setCommonErrorHandler(kafkaErrorHandler);
        return factory;
    }
}
