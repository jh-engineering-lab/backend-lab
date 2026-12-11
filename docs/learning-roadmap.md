# Backend Lab 학습 로드맵

실제 서버 문제를 중심으로 학습 범위를 분류한다. 목록은 학습 후보이며 전부 순서대로 구현해야 하는 것은 아니다. 필요한 선행 개념은 실험 과정에서 보완한다. 실험별 성공 기준과 실제 측정 결과를 구분한다.

주제별 문제 상황, 해결 방법 및 검증 항목은 [학습 및 실험 목록](experiment-catalog.md)을 참고한다.

## 1. 학습 영역

### A. HTTP 및 API 설계 (`api`, `idempotency`)

| 주제 | 실험 상황 및 비교 | 주요 검증 |
| --- | --- | --- |
| HTTP / REST | 메서드, 상태 코드, 헤더, 안전성·멱등성 | 계약과 실제 응답 |
| 업무 멱등성 | 중복 주문, 결제 요청 재전송, 동일 키·다른 데이터 | 처리 횟수, UNIQUE, 결과 재사용 |
| 응답 유실 | DB COMMIT 후 응답을 받지 못해 재요청 | 처리 결과 불명, 동일 주문 반환 |
| Validation | 누락, 음수, 잘못된 JSON, 업무 제약 | 4xx, DB 변경 없음 |
| 예외 처리 | ControllerAdvice 및 일관된 오류 계약 | 상태 코드, 정보 노출 방지 |
| API Versioning | 필드 변경과 기존 클라이언트 | 호환성, 계약 테스트 |
| Pagination | 대량 응답 및 페이지 조회 | 응답 크기, 누락·중복 |
| Serialization | 엔티티 직접 노출, 순환 참조, DTO | JSON 크기, 추가 SQL, 정보 노출 |
| Upload / Download | 대용량 파일, 스트리밍, 제한 | Heap, 처리 시간, 파일 검증 |
| Compression | 압축 전후 동일 응답 | 전송량, CPU, 지연 |

### B. 트랜잭션 (`transaction`)

| 주제 | 실험 상황 및 비교 | 주요 검증 |
| --- | --- | --- |
| Atomicity / Rollback | 주문 저장 후 재고 차감 실패, checked/unchecked 예외 | 전체 롤백, 예외 정책 |
| Propagation | REQUIRED, REQUIRES_NEW, NESTED 지원 조건 | 커밋 경계, 연결 점유 |
| Isolation | 동시 읽기·쓰기, READ COMMITTED와 REPEATABLE READ, SERIALIZABLE | 관찰 결과, 직렬화 실패 및 재시도 |
| Self Invocation | 같은 객체 내부에서 @Transactional 메서드 호출 | 프록시 적용 여부, 실제 트랜잭션 |
| Read Only | 읽기 전용 힌트와 DB 제약의 차이 | flush, SQL, 실제 쓰기 제한 |
| Long Transaction | 외부 API 대기 중 DB 연결·Lock 유지 | 대기 시간, 풀 고갈 |
| Transaction Boundary | 업무 단위에 맞춘 트랜잭션 분리 | 부분 실패, 정합성 |
| Compensation | 외부 결제 성공 후 로컬 저장 실패 | 상태 복구, 재시도 및 보상 |

DB 격리 수준과 Spring 전파 동작은 실제 PostgreSQL·트랜잭션 매니저에서 검증한다. PostgreSQL의 READ UNCOMMITTED는 READ COMMITTED와 동일하게 동작하는 등 DB별 차이가 있다.

### C. 동시성 및 데이터 정합성 (`concurrency`)

| 주제 | 실험 상황 및 비교 | 주요 검증 |
| --- | --- | --- |
| Race Condition / Lost Update | 재고 10개에 서로 다른 주문 100건 | 초과 판매, 최종 재고 |
| JVM Lock | synchronized, ReentrantLock | 단일 JVM 범위, 대기 시간 |
| Pessimistic Lock | DB 행 잠금으로 재고 변경 | Lock 대기, 처리량 |
| Optimistic Lock | 버전 충돌 및 제한된 재시도 | 충돌 수, 실패율, 정합성 |
| Atomic UPDATE | 조건부 재고 차감 및 영향 행 수 확인 | 음수 재고 방지, 처리량 |
| Deadlock | 두 트랜잭션이 서로 다른 순서로 행 잠금 | 교착 감지, 롤백, 잠금 순서 |
| Unique Constraint | 동일 이메일로 동시에 가입 | 중복 저장 방지 |
| Double Spending | 동일 포인트를 동시에 차감 | 잔액 및 거래 정합성 |
| State Transition | 취소·환불 요청 반복 또는 경쟁 | 허용 상태, 중복 복원 방지 |
| Distributed Lock | 서버 2대 이상, Redis 잠금 | 만료, 소유권, 장애, DB 최종 정합성 |

동일한 논리 요청의 중복은 멱등성으로, 서로 다른 요청이 동일 자원에 접근하는 경쟁은 동시성 제어로 검증한다. 두 문제는 함께 발생할 수 있다.

### D. JPA 및 데이터 접근 (`persistence`)

| 주제 | 실험 상황 및 비교 | 주요 검증 |
| --- | --- | --- |
| N+1 | 상품 100개와 옵션 조회 | SQL 수, 응답 시간 |
| Fetch Strategy | Lazy/Eager, Fetch Join, EntityGraph, Batch Fetching, DTO Projection | SQL, 전송 행·컬럼 수, 메모리 |
| Persistence Context | 동일 엔티티 반복 조회, 1차 캐시 | SQL 실행 시점, 객체 동일성 |
| Dirty Checking / Flush | 엔티티 변경, flush와 commit | UPDATE 시점, 트랜잭션 결과 |
| Bulk Update | JPQL bulk 변경 후 기존 엔티티 조회 | stale 상태, clear/refresh |
| OSIV | 트랜잭션 외부 연관관계 조회 | 추가 SQL, 예외, 연결 점유 |
| Collection Fetch Join | 컬렉션 JOIN과 페이지 조회 | 행 증가, 페이징 정확성, 메모리 |
| JPA vs JDBC | 동일 조회·저장 기능 | SQL 제어, 처리 시간, 코드 구조 |
| JDBC Batch | 대량 INSERT 및 batch size, flush/clear | 처리량, SQL 왕복, Heap |

쿼리 수가 적어도 결과 행 수와 전송량이 늘면 느려질 수 있다. 동일한 결과 데이터를 반환하는 구현끼리 비교한다.

### E. 데이터베이스 성능 (`database`)

| 주제 | 실험 상황 및 비교 | 주요 검증 |
| --- | --- | --- |
| Index | 100만 건에서 인덱스 유무 비교 | EXPLAIN ANALYZE, 버퍼, 조회·쓰기 비용 |
| Composite Index | 조건과 정렬, 컬럼 순서 | 실행계획, 선택도 |
| Join / Optimizer | 데이터 분포 및 조인 조건 변경 | 계획, 실제·예상 행 수 |
| Offset vs Cursor | 깊은 페이지와 키셋 페이지네이션 | 지연, 정렬, 누락·중복 |
| MVCC | 장기 트랜잭션 및 동시 조회 | 스냅샷, 잠금, vacuum 영향 |
| Connection Pool | DB 연결 부족 및 연결 누수 | active/pending, 획득 시간, timeout |
| Slow Query | 느린 쿼리로 요청 대기 증가 | DB 및 API 지연, 병목 |
| Schema / Constraints | 애플리케이션 검증과 DB 제약 비교 | 무결성, 오류 처리 |

### F. 네트워크 및 외부 서비스 (`networking`)

| 주제 | 실험 상황 및 비교 | 주요 검증 |
| --- | --- | --- |
| Sequential / Parallel | 독립 외부 API 순차·병렬 호출 | 총 시간, 동시 연결, 부분 실패 |
| Connect / Read / Overall Timeout | 연결 실패, 응답 지연, 전체 기한 초과 | 실패 시점, 자원 반환 |
| Client Disconnect | 클라이언트 timeout·연결 종료 후 서버 작업 | 서버 완료 여부, DB 상태 |
| Retry | 일시 오류와 영구 오류, 안전한 재시도 | 시도 수, 중복 처리 |
| Backoff / Jitter | 여러 클라이언트의 동시 재시도 | 요청 집중, 부하, 복구 시간 |
| Circuit Breaker | 지속적인 외부 장애 | 차단·복구 상태, 실패율 |
| Bulkhead | 특정 외부 서비스의 지연 | 다른 API의 영향, 자원 격리 |
| HTTP Connection Pool | 연결 재사용과 매번 연결 | 연결 수, 응답 시간 |
| RestClient / WebClient | 블로킹·논블로킹 호출 및 실행 모델 | 스레드, 처리량, 복잡도 |
| Webhook | 중복 이벤트, 순서 역전, 서명 검증 | 처리 정합성, 재전송 |

클라이언트가 응답을 받지 못한 것과 서버가 작업에 실패한 것은 같은 상태가 아니다. 외부 호출의 재시도는 업무 멱등성과 함께 설계한다.

### G. 스레드 및 비동기 처리 (`threading`)

| 주제 | 실험 상황 및 비교 | 주요 검증 |
| --- | --- | --- |
| Thread Pool / Queue | 동시 요청 증가 및 작업 큐 포화 | active, queue, reject, 응답 시간 |
| Blocking / Non-blocking I/O | 외부 I/O 대기 | 스레드 수, CPU, 처리량 |
| Virtual Thread | 플랫폼 스레드와 가상 스레드 | 처리량, Heap, DB 풀 병목 |
| CompletableFuture | 독립 작업 병렬화 및 예외 처리 | 결과, 실패, 실행기 자원 |
| @Async | 주문 후 이메일 등 후속 작업 | 응답 지연, 실패 추적, 프록시 |
| ThreadLocal | 풀 스레드 재사용과 컨텍스트 정리 | 요청 간 데이터 누출 방지 |
| Starvation / Context Switching | 과도한 작업 및 스레드 수 | CPU, 대기, 처리량 |
| Backpressure | 처리량보다 입력이 빠른 상황 | 큐 길이, 제한·거부 정책 |

### H. 캐싱 (`caching`)

| 주제 | 실험 상황 및 비교 | 주요 검증 |
| --- | --- | --- |
| Local Cache / Redis | 반복 조회 및 여러 서버 | 적중률, DB 부하, 메모리 |
| Cache Aside / Write Through | 읽기·쓰기 경로 및 실패 | 최신성, 저장 순서, 장애 |
| TTL / Invalidation | 상품 가격 수정 후 이전 값 반환 | stale 데이터, 갱신 시간 |
| Cache Stampede | 인기 키 동시 만료 | DB 요청 폭증, 잠금·요청 병합 |
| Cache Penetration | 없는 데이터 반복 요청 | DB 조회 수, negative cache 한계 |
| Cache Avalanche | 여러 키 동시 만료 | DB 부하, TTL 분산 |
| Eviction / Memory | 고유 키 증가 및 메모리 제한 | 메모리, 제거 수, 적중률 |
| Cache Consistency | DB commit과 캐시 갱신 사이 실패·경쟁 | 최종 값, 복구, 허용 stale 범위 |

### I. JVM 및 메모리 (`memory`)

| 주제 | 실험 상황 및 비교 | 주요 검증 |
| --- | --- | --- |
| Heap / Stack / Metaspace | 객체 증가, 깊은 호출, 클래스 로딩 | 영역별 자원 사용량 |
| Memory Leak | 컬렉션, ThreadLocal, 캐시의 참조 누적 | Heap 추세, retaining path |
| GC | 객체 생성률 증가 및 회수 | GC pause, allocation rate, live set |
| G1GC / ZGC | 동일 workload에서 GC 비교 | 지연, CPU, 처리량, 메모리 |
| OutOfMemoryError | 격리된 제한 Heap 프로세스 | 오류 유형, dump, 복구 |
| Heap Dump / JFR | 메모리 점유 원인 | 객체 수, 참조, allocation |
| Thread Dump | 스레드 대기 및 교착 | 상태, stack trace |
| Streaming | 대량 결과 전체 적재와 스트리밍 | Heap, 첫 응답, 연결 점유 |

### J. 메시징 및 이벤트 (`messaging`)

| 주제 | 실험 상황 및 비교 | 주요 검증 |
| --- | --- | --- |
| Sync / Async / Event | 주문 이후 느린 후속 작업 분리 | 응답 시간, 실패 복구 |
| Queue | 작업 폭증과 소비 속도 차이 | backlog, lag, 처리량 |
| Duplicate Message | 소비 완료 전후 재전달 | 소비자 멱등성, 업무 처리 횟수 |
| Ordering | 상태 이벤트 순서 역전 | 버전, 최종 상태 |
| DLQ / Retry | 반복 실패 메시지 | 재시도 제한, 재처리 |
| Transactional Outbox | DB commit 후 이벤트 발행 실패 | 이벤트 유실 방지, 중복 소비 |
| Eventual Consistency | 여러 모듈의 일시적 불일치 | 수렴 시간, 복구 |

### K. 인증 및 보안 (`security`)

| 주제 | 실험 상황 및 비교 | 주요 검증 |
| --- | --- | --- |
| Session / JWT | 로그인, 만료, 로그아웃 | 검증 위치, 상태 저장, 폐기 |
| Session Storage | 서버 재시작 및 다중 인스턴스 | 세션 유지 및 격리 |
| Refresh Rotation | 토큰 갱신과 재사용 | 동시 갱신, 폐기 정책 |
| Authentication / Authorization | 일반 사용자의 관리자 API 호출 | 401/403, 데이터 변경 없음 |
| Object-level Authorization | 타 사용자 주문 접근 | 소유권 검증, 정보 노출 방지 |
| Password Hashing | 안전한 비밀번호 해시 및 비용 | 검증 시간, 저장 형태 |
| SQL Injection / CSRF / CORS | 격리된 로컬 환경에서 취약 구현과 방어 비교 | 입력 바인딩, 요청 검증, Origin 정책 |
| Rate Limiting | 로그인 및 API 요청 폭증 | 제한 기준, 429, 복구 |

### L. 코드 설계 및 아키텍처 (`architecture`)

| 주제 | 실험 상황 및 비교 | 주요 검증 |
| --- | --- | --- |
| DI / IoC | 직접 생성과 생성자 주입 | 결합도, 대체 및 테스트 |
| AOP / Proxy | 트랜잭션·로그·비동기 프록시 | 호출 경계, 실제 동작 |
| SOLID / Refactoring | 기능 추가로 서비스 클래스 비대화 | 변경 범위, 책임 |
| Strategy / Factory / Adapter | 할인, 결제, 외부 API 교체 | 확장성, 의존성, 테스트 |
| Layered / Package by Feature | 동일 기능의 계층·기능별 배치 | 탐색성, 수정 범위 |
| Clean / Hexagonal | 외부 기술 교체와 업무 규칙 분리 | 의존성 방향, 복잡도 |
| Domain Modeling | 상태 전이와 업무 규칙 배치 | 불변조건, 테스트 |
| Modular Monolith | 상품·주문·회원 모듈 경계 | 공개 인터페이스, 순환 의존성 |

아키텍처 비교는 여러 기능과 변경 시나리오가 있는 독립 모듈 또는 종합 프로젝트에서 수행한다. 폴더 수만으로 우열을 판단하지 않는다.

### M. 성능 및 장애 분석 (`performance`)

| 주제 | 실험 상황 및 비교 | 주요 검증 |
| --- | --- | --- |
| Load / Stress / Spike / Soak | 정상·한계·급증·장시간 부하 | RPS, p95/p99, 오류율, 자원 |
| Bottleneck Analysis | CPU, DB, I/O, 스레드·연결 풀 병목 | 대기 위치, 개선 효과 |
| Graceful Shutdown | 처리 중 서버 종료 | 완료·중단 요청, 재시도 |
| Health Check | DB 또는 의존 서비스 장애 | 상태 판단, readiness/liveness |
| Logging / Metrics / Tracing | 요청 하나의 전체 흐름 | correlation ID, 지연, 오류 원인 |
| Fault Injection | DB·외부 서버 지연 및 끊김 | 장애 범위, 복구, 정합성 |

### N. 테스트 및 품질 (각 실험의 `src/test`)

| 주제 | 실험 상황 및 비교 | 주요 검증 |
| --- | --- | --- |
| Unit / Integration | 업무 로직과 실제 API·DB 연동 | 정상, 실패, 경계 조건 |
| Concurrency Test | 시작 시점을 맞춘 동시 작업 | 재현 가능성, 최종 DB |
| Transaction Test | 예외·롤백·commit 이후 결과 | 실제 트랜잭션 경계 |
| Testcontainers | PostgreSQL 실제 환경 | DB별 동작, 격리, 초기화 |
| Mocking / Contract | 외부 API 지연·실패 및 계약 변경 | 오류 처리, 호환성 |
| Regression / Recovery | 버그 재발 및 장애 복구 | 기존 기능, 최종 정합성 |

테스트와 기본 보안은 마지막까지 미루지 않고 각 실험에서 함께 적용한다.

## 2. 우선 진행할 실험

| ID | 실험 | 완료 기준 |
| --- | --- | --- |
| LAB-000 | 개발 환경 구성 | Spring Boot 실행, PostgreSQL 연결, 기본 테스트·빌드 |
| LAB-001 | 멱등성 및 중복 요청 | 동일 논리 요청의 업무 처리 1회, 키 충돌 검증 |
| LAB-002 | 네트워크 응답 유실 | commit 후 응답 미수신, 동일 키 재시도 결과 검증 |
| LAB-003 | 트랜잭션 및 롤백 | 주문·재고 변경의 원자성 및 프록시 경계 |
| LAB-004 | 재고 동시성 | 초과 판매 0, 최종 재고 및 주문 수 일치, 방식 비교 |
| LAB-005 | Deadlock | 교착 재현, 롤백 및 잠금 순서 개선 |
| LAB-006 | 격리 수준 | 동시 트랜잭션별 관찰 결과 및 재시도 |
| LAB-007 | JPA N+1 | 동일 응답에서 SQL 수·시간·결과 크기 비교 |
| LAB-008 | 인덱스 | 실행계획 및 읽기·쓰기 비용 비교 |
| LAB-009 | 대량 INSERT | batch, flush/clear, JDBC 비교 |
| LAB-010 | Connection Pool 고갈 | 획득 대기, timeout, 자원 반환 |
| LAB-011 | Thread Pool / Virtual Thread | 동일 부하에서 처리량·자원·병목 비교 |
| LAB-012 | 외부 API 장애 | timeout, 제한된 retry, circuit breaker 비교 |
| LAB-013 | 캐시 및 정합성 | DB 부하, 캐시 적중률, 최신성, 만료 폭증 |
| LAB-014 | JVM 메모리 누수 | 반복 작업의 Heap 및 객체 참조 분석 |
| LAB-015 | 아키텍처 비교 | 동일 요구사항 변경의 영향 범위와 테스트 비교 |

LAB-001의 선행 조건으로 최소 DB 트랜잭션과 UNIQUE 제약을 이해한다. LAB-002에서 응답 유실을 재현하고, LAB-003에서 트랜잭션을 더 깊이 다룬다. 필요한 경우 실험 순서를 조정한다. 실제 측정 전에는 성공 여부를 기록하지 않는다.

### 후속 실험 후보

| 영역 | 실험 후보 |
| --- | --- |
| 동시성 | 동일한 동시 요청을 서버 1대와 여러 대에서 처리하고 최종 DB 상태 비교 |
| JPA 및 데이터베이스 | 영속성 컨텍스트와 Dirty Checking, 대량 UPDATE, Offset·Cursor Pagination 비교 |
| 외부 API 및 캐시 | 외부 API 순차·병렬 호출, Caffeine·Redis 비교, Cache Stampede 완화 |
| JVM | 대량 객체 생성 시 GC 횟수, 정지 시간 및 처리량 비교 |
| 메시징 | 비동기 이벤트 처리, 소비자 멱등성, Transactional Outbox 검증 |
| 인증 및 인가 | Session·JWT 비교, 인증 만료와 토큰 갱신, API 권한 검증 |
| 성능 및 통합 | 서버 처리 한계 측정, 장애 복구, 프론트엔드·백엔드 통합 검증 |

## 3. 프론트엔드 통합 실험

| frontend-lab | backend-lab | 통합 검증 |
| --- | --- | --- |
| 중복 클릭 방지 | LAB-001 멱등성 | UI 방어를 우회해도 중복 주문 없음 |
| Timeout / Retry | LAB-002 응답 유실 | 재요청 시 기존 주문 결과 반환 |
| 요청 취소 | Client Disconnect | UI 취소와 서버 작업 완료 여부 구분 |
| 순차·병렬 요청 | 외부 API 및 스레드 풀 | 전체 응답 시간과 서버 자원 |
| Optimistic Update | 동시성 및 상태 전이 | 충돌 이후 UI와 DB 일치 |
| TanStack Query | 서버 캐시 | 캐시 계층별 최신성 및 무효화 |
| 무한 스크롤 | 페이지네이션 | 누락·중복 및 깊은 페이지 성능 |
| 인증 만료 | Session / JWT | 재인증, 권한 및 사용자별 데이터 격리 |
| 브라우저 메모리 | JVM 메모리 | 각 실행 환경의 독립적인 리소스 분석 |

화면은 기존 frontend-lab에 필요한 실험 페이지만 추가한다. 백엔드 단독 검증은 curl, Swagger UI, 테스트 코드 및 부하 스크립트를 우선 사용한다.
