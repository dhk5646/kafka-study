# Kafka Outbox/Inbox Pattern 예제

Spring Boot 4.0.1과 Java 25를 사용하는 Kafka Outbox/Inbox 패턴 학습 프로젝트입니다.

## 🏗️ 아키텍처

회원 서비스와 쿠폰 서비스 간의 이벤트 기반 통신을 Outbox/Inbox 패턴으로 구현했습니다.

```
Member Service (회원 서비스)
  └─> [회원 생성] 
       └─> DB Transaction
            ├─> members 테이블에 회원 저장
            └─> outbox 테이블에 이벤트 저장 (같은 트랜잭션)
       └─> OutboxEventPublisher (Scheduler)
            └─> outbox 테이블에서 PENDING 이벤트 조회
                 └─> Kafka로 이벤트 발행
                      └─> 성공 시 PROCESSED로 상태 변경

                                ↓ Kafka Topic: member-events
                                
Coupon Service (쿠폰 서비스)
  └─> MemberEventConsumer
       └─> Kafka 이벤트 수신
            └─> inbox 테이블에 저장 (멱등성 체크)
                 └─> InboxEventProcessor (Scheduler)
                      └─> inbox 테이블에서 PENDING 이벤트 조회
                           └─> 비즈니스 로직 처리 (웰컴 쿠폰 발급)
                                └─> 성공 시 PROCESSED로 상태 변경
```

## 🛠️ 기술 스택

- **Language**: Java 25
- **Framework**: Spring Boot 4.0.1
- **Database**: MySQL 8.0
- **Message Broker**: Apache Kafka 3.x
- **Build Tool**: Gradle 9.2.1
- **Libraries**: 
  - Spring Data JPA
  - Spring Kafka
  - Lombok

## 📁 프로젝트 구조

```
kafka-study/
├── member-service/           # 회원 서비스 (Outbox 패턴)
│   ├── domain/
│   │   ├── member/          # 회원 엔티티 및 리포지토리
│   │   └── outbox/          # Outbox 패턴 구현
│   ├── application/
│   │   ├── dto/             # DTO
│   │   ├── event/           # 도메인 이벤트
│   │   └── service/         # 비즈니스 로직
│   ├── infrastructure/
│   │   ├── kafka/           # Outbox 이벤트 발행
│   │   └── config/          # Kafka 설정
│   └── presentation/
│       └── controller/      # REST API
│
└── coupon-service/          # 쿠폰 서비스 (Inbox 패턴)
    ├── domain/
    │   ├── coupon/         # 쿠폰 엔티티 및 리포지토리
    │   └── inbox/          # Inbox 패턴 구현
    ├── application/
    │   ├── dto/            # DTO 및 이벤트
    │   └── service/        # 비즈니스 로직
    ├── infrastructure/
    │   └── kafka/          # Inbox 이벤트 수신 및 처리
    └── presentation/
        └── controller/     # REST API
```

## 🚀 실행 방법

### 1. MySQL 및 Kafka 실행 (Docker Compose)

```bash
docker-compose up -d
```

### 2. Member Service 실행

```bash
./gradlew :member-service:bootRun
```

또는

```bash
cd member-service
../gradlew bootRun
```

### 3. Coupon Service 실행

```bash
./gradlew :coupon-service:bootRun
```

또는

```bash
cd coupon-service
../gradlew bootRun
```

## 📝 API 테스트

### Member Service (Port: 8081)

#### 1. 회원 생성
```bash
curl -X POST http://localhost:8081/api/members \
  -H "Content-Type: application/json" \
  -d '{
    "email": "test@example.com",
    "name": "홍길동"
  }'
```

#### 2. 회원 조회
```bash
curl http://localhost:8081/api/members/1
```

#### 3. 전체 회원 조회
```bash
curl http://localhost:8081/api/members
```

### Coupon Service (Port: 8082)

#### 1. 회원의 쿠폰 조회
```bash
curl http://localhost:8082/api/coupons/member/1
```

#### 2. 쿠폰 사용
```bash
curl -X POST http://localhost:8082/api/coupons/1/use
```

## 🔍 패턴 설명

### Outbox 패턴 (Member Service)

1. **문제점**: 데이터베이스 트랜잭션과 Kafka 메시지 발행의 원자성 보장 불가
2. **해결 방법**: 
   - 비즈니스 데이터와 이벤트를 같은 트랜잭션에서 저장
   - 별도의 Scheduler가 Outbox 테이블을 폴링하여 Kafka로 발행
   - 발행 성공 시 상태를 PROCESSED로 변경

### Inbox 패턴 (Coupon Service)

1. **문제점**: Kafka 메시지 중복 수신 가능성
2. **해결 방법**:
   - Kafka 메시지를 받으면 먼저 Inbox 테이블에 저장 (eventId로 멱등성 보장)
   - 별도의 Scheduler가 Inbox 테이블을 폴링하여 비즈니스 로직 처리
   - 처리 성공 시 상태를 PROCESSED로 변경

## 🎯 주요 특징

### 1. 데이터 일관성 보장
- Outbox: 비즈니스 로직과 이벤트 저장이 같은 트랜잭션
- Inbox: 이벤트 수신과 처리를 분리하여 안정성 향상

### 2. 멱등성 보장
- Inbox의 eventId를 통한 중복 처리 방지
- 재처리 시에도 동일한 결과 보장

### 3. 재시도 메커니즘
- 실패한 이벤트는 FAILED 상태로 표시
- retryCount와 errorMessage 기록
- 필요 시 수동으로 재처리 가능

### 4. 모니터링 용이
- Outbox/Inbox 테이블을 통한 이벤트 추적
- 각 이벤트의 상태 및 처리 시간 확인 가능

## 📊 데이터베이스 스키마

### Member Service

#### members 테이블
```sql
id, email, name, status, created_at, updated_at
```

#### outbox 테이블
```sql
id, aggregate_type, aggregate_id, event_type, payload, 
status, created_at, processed_at, retry_count, error_message
```

### Coupon Service

#### coupons 테이블
```sql
id, member_id, coupon_code, coupon_name, discount_amount, 
status, created_at, used_at
```

#### inbox 테이블
```sql
id, event_id, event_type, payload, status, 
created_at, processed_at, retry_count, error_message
```

## 🐛 트러블슈팅

### Outbox 이벤트가 발행되지 않는 경우
- OutboxEventPublisher의 스케줄러 동작 확인
- Kafka 연결 상태 확인
- outbox 테이블의 status 확인

### Inbox 이벤트가 처리되지 않는 경우
- InboxEventProcessor의 스케줄러 동작 확인
- inbox 테이블의 status 및 error_message 확인
- Consumer Group 상태 확인

## 🔧 설정

### Member Service
- Port: 8081
- Database: member_db
- Kafka Topic: member-events (Producer)

### Coupon Service
- Port: 8082
- Database: coupon_db
- Kafka Topic: member-events (Consumer)

## 📚 참고 자료

- [Transactional Outbox Pattern](https://microservices.io/patterns/data/transactional-outbox.html)
- [Inbox Pattern](https://event-driven.io/en/outbox_inbox_patterns_and_delivery_guarantees_explained/)
- [Apache Kafka Documentation](https://kafka.apache.org/documentation/)

