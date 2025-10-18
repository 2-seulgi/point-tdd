package io.hhplus.tdd.point;

import io.hhplus.tdd.database.PointHistoryTable;
import io.hhplus.tdd.database.UserPointTable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PointServiceTest {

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
    @DisplayName("존재하는 사용자 ID로 포인트 조회 시 해당 사용자의 포인트를 반환한다")
    void getPoint_whenUserExists_returnsUserPoint() {
        // given
        long userId = 1L;
        long expectedPoint = 1000L;
        userPointTable.insertOrUpdate(userId, expectedPoint);

        // when
        UserPoint result = pointService.getPoint(userId);

        // then
        assertThat(result).isNotNull();
        assertThat(result.id()).isEqualTo(userId);
        assertThat(result.point()).isEqualTo(expectedPoint);
    }

    @Test
    @DisplayName("존재하지 않는 사용자 ID로 포인트 조회 시 0포인트를 반환한다")
    void getPoint_whenUserDoesNotExist_returnsZeroPoint() {
        // given
        long userId = 999L; // 존재하지 않는 사용자 ID

        // when
        UserPoint result = pointService.getPoint(userId);

        // then
        assertThat(result).isNotNull();
        assertThat(result.id()).isEqualTo(userId);
        assertThat(result.point()).isEqualTo(0L);
    }

    @Test
    @DisplayName("음수 ID로 포인트 조회 시 예외가 발생한다")
    void getPoint_withNegativeId_throwsException() {
        // given
        long invalidId = -1L;

        // when & then
        assertThatThrownBy(() -> pointService.getPoint(invalidId))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("사용자 ID는 양수여야 합니다.");
    }

    @Test
    @DisplayName("0인 ID로 포인트 조회 시 예외가 발생한다")
    void getPoint_withZeroId_throwsException() {
        // given
        long invalidId = 0L;

        // when & then
        assertThatThrownBy(() -> pointService.getPoint(invalidId))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("사용자 ID는 양수여야 합니다.");
    }

    // 포인트 충전 테스트

    @Test
    @DisplayName("포인트 충전 시 기존 포인트에 금액이 추가된다")
    void chargePoint_success() {
        // given
        long userId = 1L;
        long initialPoint = 1000L;
        long chargeAmount = 500L;
        userPointTable.insertOrUpdate(userId, initialPoint);

        // when
        UserPoint result = pointService.chargePoint(userId, chargeAmount);

        // then
        assertThat(result.id()).isEqualTo(userId);
        assertThat(result.point()).isEqualTo(initialPoint + chargeAmount);
    }

    @Test
    @DisplayName("포인트 충전 시 히스토리가 기록된다")
    void chargePoint_recordsHistory() {
        // given
        long userId = 1L;
        long chargeAmount = 1000L;

        // when
        pointService.chargePoint(userId, chargeAmount);

        // then
        var histories = pointHistoryTable.selectAllByUserId(userId);
        assertThat(histories).hasSize(1);
        assertThat(histories.get(0).userId()).isEqualTo(userId);
        assertThat(histories.get(0).amount()).isEqualTo(chargeAmount);
        assertThat(histories.get(0).type()).isEqualTo(TransactionType.CHARGE);
    }

    @Test
    @DisplayName("음수 금액으로 포인트 충전 시 예외가 발생한다")
    void chargePoint_withNegativeAmount_throwsException() {
        // given
        long userId = 1L;
        long invalidAmount = -100L;

        // when & then
        assertThatThrownBy(() -> pointService.chargePoint(userId, invalidAmount))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("충전 금액은 양수여야 합니다.");
    }

    @Test
    @DisplayName("0원으로 포인트 충전 시 예외가 발생한다")
    void chargePoint_withZeroAmount_throwsException() {
        // given
        long userId = 1L;
        long invalidAmount = 0L;

        // when & then
        assertThatThrownBy(() -> pointService.chargePoint(userId, invalidAmount))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("충전 금액은 양수여야 합니다.");
    }

    @Test
    @DisplayName("잘못된 사용자 ID로 포인트 충전 시 예외가 발생한다")
    void chargePoint_withInvalidUserId_throwsException() {
        // given
        long invalidUserId = -1L;
        long amount = 1000L;

        // when & then
        assertThatThrownBy(() -> pointService.chargePoint(invalidUserId, amount))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("사용자 ID는 양수여야 합니다.");
    }
}