# Artinus Subscription API

구독 서비스 백엔드 API입니다.

---

## 기술 스택

| 항목 | 선택 | 이유 |
|---|---|---|
| Language | Java 17 | LTS, Record/Switch Expression 활용 |
| Framework | Spring Boot 3.2 | 표준적인 백엔드 프레임워크 |
| Database | H2 (in-memory) | 과제 환경 간소화, 운영 시 RDS로 교체 가정 |
| ORM | Spring Data JPA | 간단한 CRUD에 적합 |
| 외부 API 재시도 | Spring Retry | 선언적 재시도, 별도 라이브러리 없이 간단 |
| LLM | Anthropic Claude (Haiku) | 비용 효율적, 한국어 품질 우수 |

---

## 실행 방법

### 환경변수 설정

```bash
export LLM_API_KEY=your_anthropic_api_key
```

### 실행

```bash
./mvnw spring-boot:run
```

서버: `http://localhost:8080`  
H2 콘솔: `http://localhost:8080/h2-console`

---

## API 명세

### 1. 구독하기
```
POST /api/subscriptions/subscribe
Content-Type: application/json

{
  "phone": "01012345678",
  "channelId": 1,
  "targetStatus": "NORMAL"
}
```

**targetStatus**: `NORMAL` | `PREMIUM`

### 2. 구독 해지
```
POST /api/subscriptions/unsubscribe
Content-Type: application/json

{
  "phone": "01012345678",
  "channelId": 5,
  "targetStatus": "NONE"
}
```

**targetStatus**: `NONE` | `NORMAL`

### 3. 구독 이력 조회
```
GET /api/subscriptions/history?phone=01012345678
```

**응답 예시**
```json
{
  "history": [
    {
      "channelName": "홈페이지",
      "statusBefore": "NONE",
      "statusAfter": "NORMAL",
      "createdAt": "2026-01-01T10:00:00"
    }
  ],
  "summary": "2026년 1월 1일 홈페이지를 통해 일반 구독으로 가입하였습니다."
}
```

---

## 채널 ID

| ID | 채널 | 구독 | 해지 |
|---|---|---|---|
| 1 | 홈페이지 | O | O |
| 2 | 모바일앱 | O | O |
| 3 | 네이버 | O | X |
| 4 | SKT | O | X |
| 5 | 콜센터 | X | O |
| 6 | 이메일 | X | O |

---

## 구독 상태 전이 규칙

### 구독하기
| 현재 상태 | 가능한 목표 상태 |
|---|---|
| 없음(신규) | NONE, NORMAL, PREMIUM |
| NONE | NORMAL, PREMIUM |
| NORMAL | PREMIUM |
| PREMIUM | 불가 |

### 구독 해지
| 현재 상태 | 가능한 목표 상태 |
|---|---|
| PREMIUM | NORMAL, NONE |
| NORMAL | NONE |
| NONE | 불가 |

---

## 외부 API 장애 대응 전략

`CsrngClient`에 **Spring Retry** 적용:

- **최대 3회 재시도** (초기 500ms, 2배 지수 백오프)
- 3회 모두 실패 시 `@Recover`로 503 응답 반환
- 네트워크 타임아웃, 응답 오류 모두 재시도 대상

```
1차 호출 실패 → 500ms 대기 → 2차 호출 실패 → 1000ms 대기 → 3차 호출 실패 → Recover
```

---

## 클라우드 아키텍처 설계 (AWS)

```
[Client]
   │
   ▼
[Route53] → [CloudFront]
   │
   ▼
[ALB (Application Load Balancer)]
   │
   ├─ [ECS Fargate - API Server] (Auto Scaling)
   │        │
   │        ├─ [RDS Aurora MySQL] (Multi-AZ)
   │        │        └─ Read Replica (조회 분산)
   │        │
   │        └─ [ElastiCache Redis] (세션/캐시, 선택)
   │
   └─ [CloudWatch] (로그, 메트릭, 알람)
```

### 구성 요소별 선택 근거

| 컴포넌트 | 선택 | 이유 |
|---|---|---|
| 컨테이너 | ECS Fargate | 서버 관리 불필요, 간단한 Auto Scaling |
| DB | RDS Aurora MySQL | 고가용성 Multi-AZ, 자동 장애조치 |
| LB | ALB | HTTP/HTTPS 라우팅, 헬스체크 |
| 로그/모니터링 | CloudWatch | AWS 네이티브, 별도 설치 불필요 |

### 보안

- API Key (`LLM_API_KEY`) → **AWS Secrets Manager** 저장, 앱에서 런타임에 로드
- DB 접속 정보 → Secrets Manager
- VPC 내 Private Subnet에 ECS, RDS 배치
- ALB만 Public Subnet에 노출
- Security Group으로 포트 최소화 (ALB → 8080, RDS → 3306 only)

### 확장성

- ECS Auto Scaling: CPU 70% 이상 시 태스크 수평 확장
- RDS Read Replica: 이력 조회 트래픽 분산
- H2 → RDS 전환 시 `application.yml`의 datasource만 변경

---

## 프로젝트 구조

```
src/main/java/com/artinus/subscription/
├── SubscriptionApplication.java
├── controller/
│   └── SubscriptionController.java
├── service/
│   └── SubscriptionService.java
├── domain/
│   ├── Member.java
│   ├── Channel.java
│   ├── ChannelType.java
│   ├── SubscriptionHistory.java
│   └── SubscriptionStatus.java
├── repository/
│   ├── MemberRepository.java
│   ├── ChannelRepository.java
│   └── SubscriptionHistoryRepository.java
├── client/
│   ├── CsrngClient.java
│   └── LlmClient.java
├── dto/
│   ├── SubscriptionRequest.java
│   └── HistoryResponse.java
└── config/
    └── GlobalExceptionHandler.java
```
