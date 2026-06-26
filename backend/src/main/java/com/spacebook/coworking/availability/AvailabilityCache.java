package com.spacebook.coworking.availability;

import com.spacebook.coworking.availability.dto.AvailabilityResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class AvailabilityCache {

  private final RedisTemplate<String, AvailabilityResponse> redisTemplate;
  private final boolean enabled;
  private final Duration ttl;

  public AvailabilityCache(
      RedisTemplate<String, AvailabilityResponse> redisTemplate,
      @Value("${app.availability.cache.enabled}") boolean enabled,
      @Value("${app.availability.cache.ttl}") Duration ttl
  ) {
    this.redisTemplate = redisTemplate;
    this.enabled = enabled;
    this.ttl = ttl;
  }

  public Optional<AvailabilityResponse> get(UUID spaceId, LocalDate date) {
    if (!enabled) {
      return Optional.empty();
    }

    return Optional.ofNullable(redisTemplate.opsForValue().get(key(spaceId, date)));
  }

  public void put(AvailabilityResponse response) {
    if (!enabled) {
      return;
    }

    redisTemplate.opsForValue().set(key(response.spaceId(), response.date()), response, ttl);
  }

  public void evict(UUID spaceId, LocalDate date) {
    if (!enabled) {
      return;
    }

    redisTemplate.delete(key(spaceId, date));
  }

  public void evictAllForSpace(UUID spaceId) {
    if (!enabled) {
      return;
    }

    Set<String> keys = redisTemplate.keys("availability:" + spaceId + ":*");
    if (keys != null && !keys.isEmpty()) {
      redisTemplate.delete(keys);
    }
  }

  private String key(UUID spaceId, LocalDate date) {
    return "availability:" + spaceId + ":" + date;
  }
}
