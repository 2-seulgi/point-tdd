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

    // 포인트 사용 테스트

    @Test
    @DisplayName("포인트 사용 시 기존 포인트에서 금액이 차감된다")
    void usePoint_success() {
        // given
        long userId = 1L;
        long initialPoint = 1000L;
        long useAmount = 300L;
        userPointTable.insertOrUpdate(userId, initialPoint);

        // when
        UserPoint result = pointService.usePoint(userId, useAmount);

        // then
        assertThat(result.id()).isEqualTo(userId);
        assertThat(result.point()).isEqualTo(initialPoint - useAmount);
    }

    @Test
    @DisplayName("포인트 사용 시 히스토리가 기록된다")
    void usePoint_recordsHistory() {
        // given
        long userId = 1L;
        long useAmount = 500L;
        userPointTable.insertOrUpdate(userId, 1000L);

        // when
        pointService.usePoint(userId, useAmount);

        // then
        var histories = pointHistoryTable.selectAllByUserId(userId);
        assertThat(histories).hasSize(1);
        assertThat(histories.get(0).userId()).isEqualTo(userId);
        assertThat(histories.get(0).amount()).isEqualTo(useAmount);
        assertThat(histories.get(0).type()).isEqualTo(TransactionType.USE);
    }

    @Test
    @DisplayName("잔액이 부족한 경우 포인트 사용 시 예외가 발생한다")
    void usePoint_withInsufficientBalance_throwsException() {
        // given
        long userId = 1L;
        long currentPoint = 500L;
        long useAmount = 1000L;
        userPointTable.insertOrUpdate(userId, currentPoint);

        // when & then
        assertThatThrownBy(() -> pointService.usePoint(userId, useAmount))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("포인트 잔액이 부족합니다.");
    }

    @Test
    @DisplayName("음수 금액으로 포인트 사용 시 예외가 발생한다")
    void usePoint_withNegativeAmount_throwsException() {
        // given
        long userId = 1L;
        long invalidAmount = -100L;
        userPointTable.insertOrUpdate(userId, 1000L);

        // when & then
        assertThatThrownBy(() -> pointService.usePoint(userId, invalidAmount))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("사용 금액은 양수여야 합니다.");
    }

    @Test
    @DisplayName("0원으로 포인트 사용 시 예외가 발생한다")
    void usePoint_withZeroAmount_throwsException() {
        // given
        long userId = 1L;
        long invalidAmount = 0L;
        userPointTable.insertOrUpdate(userId, 1000L);

        // when & then
        assertThatThrownBy(() -> pointService.usePoint(userId, invalidAmount))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("사용 금액은 양수여야 합니다.");
    }

    @Test
    @DisplayName("잘못된 사용자 ID로 포인트 사용 시 예외가 발생한다")
    void usePoint_withInvalidUserId_throwsException() {
        // given
        long invalidUserId = -1L;
        long amount = 500L;

        // when & then
        assertThatThrownBy(() -> pointService.usePoint(invalidUserId, amount))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("사용자 ID는 양수여야 합니다.");
    }

    // 포인트 내역 조회 테스트

    @Test
    @DisplayName("포인트 내역이 없는 경우 빈 리스트를 반환한다")
    void getHistory_whenNoHistory_returnsEmptyList() {
        // given
        long userId = 1L;

        // when
        var histories = pointService.getHistory(userId);

        // then
        assertThat(histories).isEmpty();
    }

    @Test
    @DisplayName("포인트 충전 및 사용 내역을 모두 조회할 수 있다")
    void getHistory_returnsAllHistories() {
        // given
        long userId = 1L;
        pointService.chargePoint(userId, 1000L);
        pointService.usePoint(userId, 300L);
        pointService.chargePoint(userId, 500L);

        // when
        var histories = pointService.getHistory(userId);

        // then
        assertThat(histories).hasSize(3);
        assertThat(histories.get(0).type()).isEqualTo(TransactionType.CHARGE);
        assertThat(histories.get(0).amount()).isEqualTo(1000L);
        assertThat(histories.get(1).type()).isEqualTo(TransactionType.USE);
        assertThat(histories.get(1).amount()).isEqualTo(300L);
        assertThat(histories.get(2).type()).isEqualTo(TransactionType.CHARGE);
        assertThat(histories.get(2).amount()).isEqualTo(500L);
    }

    @Test
    @DisplayName("잘못된 사용자 ID로 포인트 내역 조회 시 예외가 발생한다")
    void getHistory_withInvalidUserId_throwsException() {
        // given
        long invalidUserId = -1L;

        // when & then
        assertThatThrownBy(() -> pointService.getHistory(invalidUserId))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("사용자 ID는 양수여야 합니다.");
    }
}