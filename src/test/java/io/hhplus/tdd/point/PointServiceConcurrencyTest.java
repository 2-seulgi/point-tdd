package io.hhplus.tdd.point;

import io.hhplus.tdd.database.PointHistoryTable;
import io.hhplus.tdd.database.UserPointTable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.assertj.core.api.Assertions.assertThat;

public class PointServiceConcurrencyTest {

    private PointService pointService;
    private UserPointTable userPointTable;
    private PointHistoryTable pointHistoryTable;

    @BeforeEach
    void setUp() {
        userPointTable = new UserPointTable();
        pointHistoryTable = new PointHistoryTable();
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
}
