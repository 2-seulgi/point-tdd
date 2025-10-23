package io.hhplus.tdd.point;

import io.hhplus.tdd.database.PointHistoryTable;
import io.hhplus.tdd.database.UserPointTable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

public class PointServiceConcurrencyTest {

    private PointService pointService;

    @BeforeEach
    void setUp() {
        UserPointTable userPointTable = new UserPointTable();
        PointHistoryTable pointHistoryTable = new PointHistoryTable();
        pointService = new PointService(userPointTable, pointHistoryTable);
    }

    @Test
    @DisplayName("동시에 여러번 충전해도 포인트가 정확히 계산되어야 한다")
    void concurrentCharge() throws InterruptedException {
        //given
        long userId = 1L;
        int threadCount = 10; // 10개 스레드
        long chargeAmount = 100L; // 각 스레드당 충전 금액

        // 예상결과 : 10 * 100 = 1000
        long expectedPoint = threadCount * chargeAmount;
        //when : 10개의 스레드가 동시에 충전 요청
        ExecutorService executorService = Executors.newFixedThreadPool(threadCount); // 스레드 풀 생성
        CountDownLatch latch = new CountDownLatch(threadCount); // 모든 스레드가 완료될 때까지 대기하기 위한 래치 ex 카운트다운

        for (int i = 0; i < threadCount; i++) {
            executorService.submit(() -> {
                try{
                    pointService.chargePoint(userId, chargeAmount);
                }finally {
                    latch.countDown(); // 각 스레드에서 count 감소
                }
            });
        }
        latch.await(); // 모든 스레드가 완료될 때까지 대기
        executorService.shutdown(); // 스레드 풀 종료
        //then
        UserPoint result = pointService.getPoint(userId);
        assertThat(result.point()).isEqualTo(expectedPoint);
    }

    @Test
    @DisplayName("동시에 여러 번 차감해도 포인트가 정확히 계산되어야 한다")
    void concurrentUse_success() throws InterruptedException {
        // given
        long userId = 2L;
        long initialCharge = 1000L;
        pointService.chargePoint(userId, initialCharge);

        int threadCount = 5;
        long useAmount = 100L;
        long expectedPoint = initialCharge - (threadCount * useAmount); // 500

        ExecutorService executorService = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);

        // when
        for (int i = 0; i < threadCount; i++) {
            executorService.submit(() -> {
                try {
                    pointService.usePoint(userId, useAmount);
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await();
        executorService.shutdown();

        // then
        UserPoint result = pointService.getPoint(userId);
        assertThat(result.point()).isEqualTo(expectedPoint);
    }

    @Test
    @DisplayName("동시 차감 시 잔액 초과하면 일부만 성공하고 나머지는 실패해야 한다")
    void concurrentUse_partialSuccess() throws InterruptedException {
        // given
        long userId = 3L;
        long initialCharge = 500L;
        pointService.chargePoint(userId, initialCharge);

        int threadCount = 10;
        long useAmount = 100L;
        // 500원 잔액에 100원씩 10번 시도 -> 5번만 성공해야 함

        ExecutorService executorService = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failCount = new AtomicInteger(0);

        // when
        for (int i = 0; i < threadCount; i++) {
            executorService.submit(() -> {
                try {
                    pointService.usePoint(userId, useAmount);
                    successCount.incrementAndGet();
                } catch (IllegalArgumentException e) {
                    failCount.incrementAndGet();
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await();
        executorService.shutdown();

        // then
        assertThat(successCount.get()).isEqualTo(5); // 5번 성공
        assertThat(failCount.get()).isEqualTo(5);     // 5번 실패

        UserPoint result = pointService.getPoint(userId);
        assertThat(result.point()).isEqualTo(0L);     // 잔액 0
    }


}
