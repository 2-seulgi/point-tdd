package io.hhplus.tdd.point;

import io.hhplus.tdd.database.PointHistoryTable;
import io.hhplus.tdd.database.UserPointTable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

@Service
public class PointService {

    private final UserPointTable userPointTable;
    private final PointHistoryTable pointHistoryTable;
    private final ConcurrentHashMap<Long, ReentrantLock> userLocks = new ConcurrentHashMap<>();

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

    /**
     * 특정 유저의 포인트를 충전합니다.
     *
     * @param id 유저 ID
     * @param amount 충전할 포인트 금액
     * @return 충전 후 유저 포인트 정보
     * @throws IllegalArgumentException 사용자 ID가 0 이하이거나 충전 금액이 0 이하인 경우
     */
    public  UserPoint chargePoint(long id, long amount) {
        validateUserId(id);
        validateChargeAmount(amount);

        ReentrantLock lock = lockOf(id); // 유저별 락 객체 획득
        lock.lock(); // 해당 유저에 대한 락 획득
        try{
            UserPoint currentPoint = userPointTable.selectById(id);
            long newAmount = currentPoint.point() + amount;

            UserPoint updatedPoint = userPointTable.insertOrUpdate(id, newAmount);
            pointHistoryTable.insert(id, amount, TransactionType.CHARGE, updatedPoint.updateMillis());

            return updatedPoint;
        }finally {
            lock.unlock(); // 락 해제
        }
    }

    /**
     * 유저별 락 객체를 반환합니다.
     *
     * @param id 유저 ID
     * @return 해당 유저의 ReentrantLock 객체
     */
    private ReentrantLock lockOf(long id) {
        userLocks.computeIfAbsent(id, key -> new ReentrantLock());
        return userLocks.get(id);
    }

    /**
     * 충전 금액 유효성 검증
     *
     * @param amount 충전 금액
     * @throws IllegalArgumentException 충전 금액이 0 이하인 경우
     */
    private void validateChargeAmount(long amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("충전 금액은 양수여야 합니다.");
        }
    }

    /**
     * 특정 유저의 포인트를 사용합니다.
     *
     * @param id 유저 ID
     * @param amount 사용할 포인트 금액
     * @return 사용 후 유저 포인트 정보
     * @throws IllegalArgumentException 사용자 ID가 0 이하이거나 사용 금액이 0 이하이거나 잔액이 부족한 경우
     */
    public UserPoint usePoint(long id, long amount) {
        validateUserId(id);
        validateUseAmount(amount);

        ReentrantLock lock = lockOf(id); // 유저별 락 객체 획득
        lock.lock(); // 해당 유저에 대한 락 획득
        try {
            UserPoint currentPoint = userPointTable.selectById(id);
            validateSufficientBalance(currentPoint.point(), amount);

            long newAmount = currentPoint.point() - amount;

            UserPoint updatedPoint = userPointTable.insertOrUpdate(id, newAmount);
            pointHistoryTable.insert(id, amount, TransactionType.USE, updatedPoint.updateMillis());

            return updatedPoint;
        } finally {
            lock.unlock(); // 락 해제
        }
    }

    /**
     * 사용 금액 유효성 검증
     *
     * @param amount 사용 금액
     * @throws IllegalArgumentException 사용 금액이 0 이하인 경우
     */
    private void validateUseAmount(long amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("사용 금액은 양수여야 합니다.");
        }
    }

    /**
     * 잔액 충분 여부 검증
     *
     * @param currentPoint 현재 포인트
     * @param useAmount 사용할 금액
     * @throws IllegalArgumentException 잔액이 부족한 경우
     */
    private void validateSufficientBalance(long currentPoint, long useAmount) {
        if (currentPoint < useAmount) {
            throw new IllegalArgumentException("포인트 잔액이 부족합니다.");
        }
    }

    /**
     * 특정 유저의 포인트 충전/사용 내역을 조회합니다.
     *
     * @param id 유저 ID
     * @return 포인트 내역 리스트
     * @throws IllegalArgumentException 사용자 ID가 0 이하인 경우
     */
    public List<PointHistory> getHistory(long id) {
        validateUserId(id);
        return pointHistoryTable.selectAllByUserId(id);
    }
}