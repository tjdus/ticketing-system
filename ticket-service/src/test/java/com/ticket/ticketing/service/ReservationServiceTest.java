package com.ticket.ticketing.service;

import com.ticket.common.exception.BusinessException;
import com.ticket.common.exception.ErrorCode;
import com.ticket.ticketing.dto.request.ReservationRequest;
import com.ticket.ticketing.kafka.ReservationEventProducer;
import com.ticket.ticketing.lock.DistributedLockService;
import com.ticket.ticketing.repository.ReservationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.doThrow;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ReservationServiceTest {

    @Mock private ReservationRepository reservationRepository;
    @Mock private StockService stockService;
    @Mock private DistributedLockService lockService;
    @Mock private StringRedisTemplate redisTemplate;
    @Mock private ValueOperations<String, String> valueOperations;
    @Mock private HashOperations<String, Object, Object> hashOperations;
    @Mock private ReservationEventProducer eventProducer;

    private ReservationService reservationService;

    @BeforeEach
    void setUp() {
        given(redisTemplate.opsForValue()).willReturn(valueOperations);
        given(redisTemplate.opsForHash()).willReturn(hashOperations);

        reservationService = new ReservationService(
                reservationRepository, stockService, lockService, redisTemplate, eventProducer);
        ReflectionTestUtils.setField(reservationService, "tempTtlMinutes", 10);
    }

    @Test
    @DisplayName("입장 토큰 없으면 NOT_ADMITTED 예외")
    void reserve_noAdmissionToken() {
        given(redisTemplate.hasKey(anyString())).willReturn(false);

        assertThatThrownBy(() ->
                reservationService.reserve(1L, new ReservationRequest(1L, 1L, 0)))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e).getErrorCode())
                        .isEqualTo(ErrorCode.NOT_ADMITTED));
    }

    @Test
    @DisplayName("재고 소진 시 SEAT_ALREADY_RESERVED 예외")
    void reserve_outOfStock() {
        given(redisTemplate.hasKey(anyString())).willReturn(true);
        given(lockService.executeWithLock(anyLong(), anyLong(), any(Supplier.class)))
                .willAnswer(inv -> {
                    Supplier<?> task = inv.getArgument(2);
                    return task.get();
                });
        doThrow(new BusinessException(ErrorCode.SEAT_ALREADY_RESERVED))
                .when(stockService).decreaseStock(anyLong(), anyLong());

        assertThatThrownBy(() ->
                reservationService.reserve(1L, new ReservationRequest(1L, 1L, 0)))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e).getErrorCode())
                        .isEqualTo(ErrorCode.SEAT_ALREADY_RESERVED));
    }
}
