package com.spacebook.coworking.booking.event;

public interface BookingEventPublisher {

  void publish(BookingEvent event);
}
