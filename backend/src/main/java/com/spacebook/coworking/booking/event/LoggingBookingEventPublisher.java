package com.spacebook.coworking.booking.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class LoggingBookingEventPublisher implements BookingEventPublisher {

  private static final Logger log = LoggerFactory.getLogger(LoggingBookingEventPublisher.class);

  private final boolean kafkaEnabled;

  public LoggingBookingEventPublisher(@Value("${KAFKA_ENABLED:false}") boolean kafkaEnabled) {
    this.kafkaEnabled = kafkaEnabled;
  }

  @Override
  public void publish(BookingEvent event) {
    if (kafkaEnabled) {
      log.info("Kafka booking publisher is enabled, using log publisher placeholder for event={}", event);
      return;
    }

    log.info("Booking event published with log publisher event={}", event);
  }
}
