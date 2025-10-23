# 포인트 관리 시스템 (TDD 학습 프로젝트)

> Java 17, Spring Boot, Gradle 기반의 사용자 포인트 관리 시스템
> TDD(Test-Driven Development) 방법론을 적용하여 구현한 학습 프로젝트입니다.

## 📋 목차
- [프로젝트 개요](#-프로젝트-개요)
- [기술 스택](#-기술-스택)
- [주요 기능](#-주요-기능)
- [동시성 제어](#-동시성-제어)
- [테스트](#-테스트)
- [실행 방법](#-실행-방법)
- [API 명세](#-api-명세)
- [프로젝트 구조](#-프로젝트-구조)

## 🎯 프로젝트 개요

사용자의 포인트 충전, 사용, 조회 기능을 제공하는 REST API 서버입니다.
**TDD(Test-Driven Development)** 방법론을 따라 **Red-Green-Refactor** 사이클로 개발했습니다.

### 개발 방식
1. **Red**: 실패하는 테스트 작성
2. **Green**: 테스트를 통과하는 최소한의 코드 작성
3. **Refactor**: 코드 개선 및 리팩토링

## 🛠 기술 스택

- **Java 17**
- **Spring Boot 3.x**
- **Gradle 8.4**
- **JUnit 5** - 단위 테스트
- **AssertJ** - 테스트 검증
- **MockMvc** - 통합 테스트
- **JaCoCo** - 코드 커버리지

## ✨ 주요 기능

### 1. 포인트 조회
- 사용자 ID로 현재 포인트 잔액 조회
- 유효하지 않은 사용자 ID 검증 (0 이하)

### 2. 포인트 충전
- 사용자 포인트 충전
- 충전 금액 유효성 검증 (양수만 허용)
- 충전 내역 자동 기록

### 3. 포인트 사용
- 사용자 포인트 차감
- 사용 금액 유효성 검증 (양수만 허용)
- 잔액 부족 시 예외 처리
- 사용 내역 자동 기록

### 4. 포인트 내역 조회
- 사용자의 모든 포인트 충전/사용 내역 조회
- 시간순 정렬

## 🔒 동시성 제어

### 문제 상황
데이터베이스 작업 시 지연(200-300ms)이 발생하는 환경에서 동시에 여러 요청이 들어오면 **Race Condition**이 발생합니다.

```java
// 동시성 문제 예시
Thread 1: 현재 포인트 1000원 읽기 → 100원 충전 → 1100원 저장
Thread 2: 현재 포인트 1000원 읽기 → 100원 충전 → 1100원 저장
결과: 1200원이 되어야 하지만 1100원이 됨 ❌
```

### 해결 방법: ReentrantLock 기반 사용자별 락

#### 구현 방식
```java
private final ConcurrentHashMap<Long, ReentrantLock> userLocks = new ConcurrentHashMap<>();

private ReentrantLock lockOf(long userId) {
    return userLocks.computeIfAbsent(userId, k -> new ReentrantLock());
}

public UserPoint chargePoint(long userId, long amount) {
    ReentrantLock lock = lockOf(userId);
    lock.lock();
    try {
        // 포인트 충전 로직
    } finally {
        lock.unlock();
    }
}
```

#### 특징
- **사용자별 락**: 각 사용자마다 독립적인 락 객체 사용
- **성능 최적화**: 사용자 A의 작업이 사용자 B의 작업을 블로킹하지 않음
- **메모리 효율**: `ConcurrentHashMap`의 `computeIfAbsent`로 필요한 락만 생성

#### 동시성 제어 적용 메서드
- `chargePoint()` - 포인트 충전
- `usePoint()` - 포인트 사용

## 🧪 테스트

### 테스트 전략
- **단위 테스트**: 비즈니스 로직 검증
- **통합 테스트**: HTTP API 엔드포인트 검증
- **동시성 테스트**: 멀티스레드 환경에서의 정확성 검증

### 테스트 현황

| 테스트 유형 | 테스트 수 | 파일 |
|-----------|---------|------|
| 단위 테스트 | 17개 | `PointServiceTest.java` |
| 통합 테스트 | 6개 | `PointControllerIntegrationTest.java` |
| 동시성 테스트 | 4개 | `PointServiceConcurrencyTest.java` |
| **합계** | **27개** | - |

### 동시성 테스트 상세

#### 1. 동시 충전 테스트 (`concurrentCharge`)
10개 스레드가 동시에 100원씩 충전 → 정확히 1000원이 되는지 검증

#### 2. 동시 차감 성공 테스트 (`concurrentUse_success`)
1000원 잔액에서 5개 스레드가 동시에 100원씩 차감 → 정확히 500원이 되는지 검증

#### 3. 동시 차감 부분 성공 테스트 (`concurrentUse_partialSuccess`)
500원 잔액에서 10개 스레드가 동시에 100원씩 차감 시도 → 5번만 성공하고 5번은 실패하는지 검증

#### 4. 충전과 차감 동시 실행 테스트 (`concurrentChargeAndUse`)
충전과 차감이 동시에 실행되어도 최종 잔액이 정확한지 검증

### 테스트 커버리지 확인
```bash
./gradlew test jacocoTestReport
```
리포트 위치: `build/reports/jacoco/test/html/index.html`

## 🚀 실행 방법

### 프로젝트 클론
```bash
git clone <repository-url>
cd hhplus-tdd-java
```

### 빌드
```bash
./gradlew build
```

### 테스트 실행
```bash
# 전체 테스트 실행
./gradlew test

# 특정 테스트만 실행
./gradlew test --tests "io.hhplus.tdd.point.PointServiceTest"
```

### 애플리케이션 실행
```bash
./gradlew bootRun
```

서버는 `http://localhost:8080`에서 실행됩니다.

## 📡 API 명세

### 1. 포인트 조회
```http
GET /point/{id}
```

**Response**
```json
{
  "id": 1,
  "point": 1000,
  "updateMillis": 1234567890
}
```

### 2. 포인트 충전
```http
PATCH /point/{id}/charge
Content-Type: application/json

1000
```

**Response**
```json
{
  "id": 1,
  "point": 1000,
  "updateMillis": 1234567890
}
```

### 3. 포인트 사용
```http
PATCH /point/{id}/use
Content-Type: application/json

500
```

**Response**
```json
{
  "id": 1,
  "point": 500,
  "updateMillis": 1234567890
}
```

### 4. 포인트 내역 조회
```http
GET /point/{id}/histories
```

**Response**
```json
[
  {
    "id": 1,
    "userId": 1,
    "amount": 1000,
    "type": "CHARGE",
    "updateMillis": 1234567890
  },
  {
    "id": 2,
    "userId": 1,
    "amount": 500,
    "type": "USE",
    "updateMillis": 1234567891
  }
]
```

## 📂 프로젝트 구조

```
src/
├── main/
│   └── java/io/hhplus/tdd/
│       ├── point/
│       │   ├── PointController.java      # REST API 엔드포인트
│       │   ├── PointService.java         # 비즈니스 로직 (동시성 제어 포함)
│       │   ├── UserPoint.java            # 사용자 포인트 도메인 모델
│       │   ├── PointHistory.java         # 포인트 내역 도메인 모델
│       │   └── TransactionType.java      # 거래 유형 (CHARGE/USE)
│       ├── database/
│       │   ├── UserPointTable.java       # 포인트 저장소 (인메모리)
│       │   └── PointHistoryTable.java    # 내역 저장소 (인메모리)
│       ├── ApiControllerAdvice.java      # 전역 예외 처리
│       └── ErrorResponse.java            # 에러 응답 모델
└── test/
    └── java/io/hhplus/tdd/point/
        ├── PointServiceTest.java                    # 단위 테스트
        ├── PointControllerIntegrationTest.java      # 통합 테스트
        └── PointServiceConcurrencyTest.java         # 동시성 테스트
```

## 🎓 학습 내용

### TDD 방법론
- Red-Green-Refactor 사이클 실습
- 테스트 우선 개발의 장점 체험
- 리팩토링의 안정성 확보

### 동시성 제어
- Race Condition 문제 이해
- `ReentrantLock`을 활용한 동시성 제어
- `ConcurrentHashMap`을 활용한 사용자별 락 관리
- `ExecutorService`와 `CountDownLatch`를 활용한 동시성 테스트

### 테스트 기법
- 단위 테스트 작성 (`@SpringBootTest`, `@BeforeEach`)
- 통합 테스트 작성 (`MockMvc`, `@AutoConfigureMockMvc`)
- 동시성 테스트 작성 (`ExecutorService`, `CountDownLatch`, `AtomicInteger`)

---

**프로젝트 기간**: 2025년 1월
**개발자**: [@seulki](https://github.com/seulki)