# CLAUDE.md

language: ko

이 파일은 Claude Code(claude.ai/code)가 이 저장소의 코드를 이해하고 작업할 때 참고하는 안내 문서입니다.  
Claude는 이 문서를 기반으로 코드 구조, 빌드 방법, 개발 규칙을 파악하며,  
**모든 제안과 설명을 한국어로 제공합니다.**

---

## 🧭 프로젝트 개요

이 프로젝트는 Java 17, Spring Boot, Gradle을 사용하여  
사용자 포인트 관리 시스템을 **TDD 학습 목적**으로 구현하는 예제입니다.  
코드에는 구현해야 할 기능이 `TODO` 주석으로 표시되어 있습니다.

---

## ⚙️ 빌드 및 실행 명령어

### ✅ 빌드
```bash
./gradlew build
```
### ✅ 테스트
```bash
./gradlew test
```
### ✅ 특정 테스트만 실행
```bash
./gradlew test --tests "패키지명.클래스명.메서드명"
```
### ✅ 애플리케이션 실행
```bash
./gradlew bootRun
```
### ✅ 코드 커버리지 리포트 생성
```bash
./gradlew test jacocoTestReport
```
리포트는 `build/reports/jacoco/test/html/index.html`에서 확인할 수 있습니다.

---

## 🧱 아키텍처 구조

### 패키지 구조
애플리케이션은 기능별 패키지 구조를 따릅니다:

- `io.hhplus.tdd.point` - 포인트 관리 도메인 (컨트롤러, 모델)
- `io.hhplus.tdd.database` - 데이터 접근 계층 (인메모리 테이블 구현체)

### 도메인 모델
- **UserPoint** - 사용자 포인트 잔액을 나타내는 레코드 (ID, 포인트 금액, 업데이트 시각)
- **PointHistory** - 포인트 거래 내역을 나타내는 레코드 (충전/사용 작업)
- **TransactionType** - CHARGE(충전), USE(사용) 작업을 정의하는 열거형

### 데이터 접근 계층
**중요**: 데이터베이스 테이블 클래스(`UserPointTable`, `PointHistoryTable`)는 **절대 수정하면 안 됩니다**.
이 클래스들은 데이터베이스 지연을 시뮬레이션하기 위해 랜덤 지연(200-300ms)을 포함하며, 공개 API만 제공합니다.

- `UserPointTable` - 사용자 포인트를 위한 인메모리 저장소
  - `selectById(Long id)` - 사용자 포인트 조회, 없으면 빈 객체 반환
  - `insertOrUpdate(long id, long amount)` - 사용자 포인트 잔액 업데이트

- `PointHistoryTable` - 포인트 거래 내역을 위한 인메모리 저장소
  - `insert(userId, amount, type, updateMillis)` - 거래 기록 삽입
  - `selectAllByUserId(long userId)` - 특정 사용자의 모든 거래 내역 조회

### 컨트롤러 계층
`PointController`는 `/point` 엔드포인트에서 다음 기능의 스텁 구현을 포함합니다:
- `GET /{id}` - 사용자 포인트 조회
- `GET /{id}/histories` - 포인트 거래 내역 조회
- `PATCH /{id}/charge` - 포인트 충전 (요청 본문에 금액 포함)
- `PATCH /{id}/use` - 포인트 사용 (요청 본문에 금액 포함)

### 예외 처리
`ApiControllerAdvice`를 통한 전역 예외 처리로 500 상태 코드와 함께 표준화된 에러 응답을 반환합니다.

---

## 📝 구현 시 주의사항

TODO 기능을 구현할 때 다음 사항을 고려하세요:

1. **서비스 계층 생성** - 컨트롤러와 데이터베이스 테이블 사이에 비즈니스 로직을 처리할 서비스 계층을 만드세요
2. **검증 로직 구현** - 음수 금액, 잔액 부족 등의 검증을 추가하세요
3. **동시성 고려** - 데이터베이스 지연 시뮬레이션으로 인한 스레드 안전성을 고려하세요
4. **테스트 작성** - 테이블 작업의 랜덤 지연을 고려하여 테스트를 작성하세요
5. **공개 API만 사용** - `UserPointTable`과 `PointHistoryTable` 클래스는 수정하지 말고 공개 API만 사용하세요

