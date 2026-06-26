package com.spacebook.coworking.availability;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.spacebook.coworking.availability.dto.AvailabilityResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

class AvailabilityCacheTest {

  @Test
  void disabledCacheDoesNotCallRedis() {
    RedisTemplate<String, AvailabilityResponse> redisTemplate = Mockito.mock(RedisTemplate.class);
    AvailabilityCache cache = new AvailabilityCache(redisTemplate, false, Duration.ofMinutes(5));
    UUID spaceId = UUID.randomUUID();
    LocalDate date = LocalDate.of(2026, 6, 22);

    Optional<AvailabilityResponse> result = cache.get(spaceId, date);

    assertThat(result).isEmpty();
    verify(redisTemplate, never()).opsForValue();
  }

  @Test
  void enabledCacheReadsAndWritesRedis() {
    RedisTemplate<String, AvailabilityResponse> redisTemplate = Mockito.mock(RedisTemplate.class);
    ValueOperations<String, AvailabilityResponse> valueOperations = Mockito.mock(ValueOperations.class);
    AvailabilityCache cache = new AvailabilityCache(redisTemplate, true, Duration.ofMinutes(5));
    UUID spaceId = UUID.randomUUID();
    LocalDate date = LocalDate.of(2026, 6, 22);
    AvailabilityResponse response = new AvailabilityResponse(spaceId, date, List.of());
    String key = "availability:" + spaceId + ":" + date;

    when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    when(valueOperations.get(key)).thenReturn(response);

    Optional<AvailabilityResponse> result = cache.get(spaceId, date);
    cache.put(response);

    assertThat(result).contains(response);
    verify(valueOperations).set(key, response, Duration.ofMinutes(5));
  }

  @Test
  void evictAllForSpaceDeletesMatchingKeys() {
    RedisTemplate<String, AvailabilityResponse> redisTemplate = Mockito.mock(RedisTemplate.class);
    AvailabilityCache cache = new AvailabilityCache(redisTemplate, true, Duration.ofMinutes(5));
    UUID spaceId = UUID.randomUUID();
    Set<String> keys = Set.of("availability:" + spaceId + ":2026-06-22");

    when(redisTemplate.keys("availability:" + spaceId + ":*")).thenReturn(keys);

    cache.evictAllForSpace(spaceId);

    verify(redisTemplate).delete(keys);
  }
}
