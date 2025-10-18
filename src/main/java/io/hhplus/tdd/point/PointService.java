package io.hhplus.tdd.point;

import io.hhplus.tdd.database.PointHistoryTable;
import io.hhplus.tdd.database.UserPointTable;
import org.springframework.stereotype.Service;

@Service
public class PointService {

    private final UserPointTable userPointTable;
    private final PointHistoryTable pointHistoryTable;

    public PointService(UserPointTable userPointTable, PointHistoryTable pointHistoryTable) {
        this.userPointTable = userPointTable;
        this.pointHistoryTable = pointHistoryTable;
    }

    /**
     * 특정 유저의 포인트를 조회합니다.
     *
     * @param id 유저 ID
     * @return 유저 포인트 정보
     * @throws IllegalArgumentException 사용자 ID가 0 이하인 경우
     */
    public UserPoint getPoint(long id) {
        validateUserId(id);
        return userPointTable.selectById(id);
    }

    /**
     * 사용자 ID 유효성 검증
     *
     * @param id 유저 ID
     * @throws IllegalArgumentException 사용자 ID가 0 이하인 경우
     */
    private void validateUserId(long id) {
        if (id <= 0) {
            throw new IllegalArgumentException("사용자 ID는 양수여야 합니다.");
        }
    }
}