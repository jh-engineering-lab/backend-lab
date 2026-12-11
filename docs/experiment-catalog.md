# Backend Lab 학습 및 실험 목록

주제별 문제 상황, 해결 방법, 비교 대상 및 검증 항목을 정리한 실험 후보 목록이다. 실험 ID와 우선순위는 [학습 로드맵](learning-roadmap.md#2-우선-진행할-실험), 진행 절차와 측정 도구는 [실험 가이드](experiment-guide.md)를 참고한다.

## 01. 멱등성 및 중복 요청 (Idempotency)

| 실험 주제 | 문제 상황 | 해결 및 비교 대상 |
|---|---|---|
| 중복 주문 | 동일 주문 API를 여러 번 호출 | Idempotency-Key, UNIQUE 제약조건 |
| 응답 유실 | 서버는 처리했지만 클라이언트가 응답을 받지 못함 | 처리 결과 저장 및 재반환 |
| 동시 중복 요청 | 동일한 요청이 동시에 100건 도착 | DB 제약조건, Lock, 트랜잭션 |
| 요청 데이터 불일치 | 동일한 멱등성 키에 다른 요청 데이터 전달 | Request Hash 검증 |
| 서버 재시작 | 서버 재시작 이후 동일 요청 재전송 | 메모리, DB, Redis 저장 방식 비교 |
| 멱등성 키 만료 | 처리된 요청 정보가 계속 누적 | TTL, 데이터 제거 정책 |
| 중복 결제 | 결제 요청이 반복적으로 전달됨 | 결제 식별자 및 멱등성 처리 |
| 중복 취소 | 이미 취소된 주문을 다시 취소 | 상태 전이 검증 |

**검증 항목**

실제 처리 건수, 중복 데이터, 응답 일관성, 재시도 성공 여부, 저장 공간 사용량.

## 02. 동시성 제어 (Concurrency)

| 실험 주제 | 문제 상황 | 해결 및 비교 대상 |
|---|---|---|
| 재고 동시 차감 | 재고 10개에 100명이 동시 주문 | 동시성 제어 방식 비교 |
| Race Condition | 여러 스레드가 동일한 자원에 접근 | synchronized, ReentrantLock |
| Lost Update | 다른 트랜잭션의 변경 결과를 덮어씀 | Lock, Atomic UPDATE |
| 비관적 락 | 동일 데이터에 대한 동시 수정 | Pessimistic Lock |
| 낙관적 락 | 여러 사용자가 동일 상품 수정 | Optimistic Lock, @Version |
| 원자적 연산 | 조회 후 수정 사이에 다른 요청 개입 | 조건부 UPDATE, AtomicInteger |
| 분산 락 | 여러 서버가 동일 재고에 접근 | Redis Distributed Lock, DB Lock |
| Deadlock | 서로 상대방의 Lock 해제를 기다림 | Lock 순서 통일, 재시도 |
| 중복 회원가입 | 동일 이메일로 동시에 회원가입 | UNIQUE 제약조건 |
| 포인트 동시 사용 | 보유 포인트보다 많은 금액 사용 | Lock, 조건부 UPDATE |
| 선착순 쿠폰 | 쿠폰 100개에 10,000명이 요청 | DB, Redis 기반 처리 |
| 서버 다중화 | 단일 JVM에서 해결한 동시성 문제가 재발 | 서버 1대와 2대 이상 비교 |

**검증 항목**

데이터 정합성, 초과 판매 건수, TPS, Lock 대기 시간, 응답 시간, 충돌 및 재시도 횟수.

## 03. 트랜잭션 (Transaction)

| 실험 주제 | 문제 상황 | 해결 및 비교 대상 |
|---|---|---|
| Atomicity | 주문 저장 성공 후 재고 차감 실패 | 단일 트랜잭션 |
| Rollback | 예외 발생 후에도 데이터가 저장됨 | 예외 종류별 롤백 정책 |
| Self Invocation | 내부 메서드 호출 시 트랜잭션 미적용 | Spring Proxy, 서비스 분리 |
| Propagation | 트랜잭션 내부에서 다른 트랜잭션 호출 | REQUIRED, REQUIRES_NEW, NESTED |
| Dirty Read | 커밋되지 않은 데이터 조회 | DB별 격리 수준 동작 비교 |
| Non-repeatable Read | 동일 데이터를 다시 조회했더니 변경됨 | Isolation Level |
| Phantom Read | 동일 조건의 조회 결과가 변경됨 | Isolation Level, MVCC |
| Write Skew | 서로 다른 데이터 변경으로 업무 규칙 위반 | SERIALIZABLE, Lock |
| Read Only | 조회 전용 트랜잭션의 동작 차이 | readOnly 설정 |
| Long Transaction | 외부 API 응답 대기로 트랜잭션 장기화 | 트랜잭션 범위 축소 |
| Rollback Only | 내부 트랜잭션 실패 후 외부 커밋 시도 | UnexpectedRollbackException |
| 보상 트랜잭션 | 외부 결제 성공 후 주문 저장 실패 | Compensation, Saga |

**검증 항목**

COMMIT, ROLLBACK, 데이터 정합성, 트랜잭션 유지 시간, Lock 점유 시간.

## 04. JPA 및 ORM

| 실험 주제 | 문제 상황 | 해결 및 비교 대상 |
|---|---|---|
| N+1 | 상품 100개 조회 시 연관 SQL이 반복 실행 | Fetch Join, EntityGraph, Batch Fetching |
| Lazy Loading | 연관 데이터 접근 시 추가 SQL 발생 | LAZY, EAGER |
| Dirty Checking | 엔티티 수정 시 UPDATE 실행 | 변경 감지 과정 |
| 영속성 컨텍스트 | 동일 엔티티를 반복 조회 | 1차 캐시 |
| Flush | SQL 실행 시점과 COMMIT 시점의 차이 | Flush Mode |
| Bulk Update | DB와 영속성 컨텍스트 데이터 불일치 | flush, clear |
| OSIV | 트랜잭션 외부에서 연관 데이터 조회 | OSIV 활성화 및 비활성화 |
| Fetch Join Pagination | 컬렉션 조회와 페이징 충돌 | ID 페이징, Batch Fetching |
| DTO Projection | 불필요한 컬럼과 엔티티 조회 | Entity 조회와 DTO 조회 |
| 대량 INSERT | 데이터 100만 건 저장 | saveAll, JDBC Batch, Bulk Insert |
| 대량 UPDATE | 엔티티별 UPDATE 반복 | Dirty Checking, Bulk UPDATE |
| 영속성 컨텍스트 누적 | 대량 데이터 처리 시 메모리 증가 | 주기적인 flush 및 clear |
| Cascade | 연관 엔티티까지 의도치 않게 변경 | CascadeType 비교 |
| Orphan Removal | 연관관계 제거 시 데이터 삭제 | orphanRemoval 동작 |
| JPA vs JDBC | 동일 데이터 처리 방식 비교 | SQL, 성능, 코드 복잡도 |

**검증 항목**

SQL 실행 횟수, 조회 시간, 메모리 사용량, DB 전송 데이터, 엔티티 수.

## 05. 데이터베이스 성능

| 실험 주제 | 문제 상황 | 해결 및 비교 대상 |
|---|---|---|
| Index | 데이터 100만 건 조회가 느림 | 인덱스 적용 전후 |
| Composite Index | 복합 인덱스 효율 차이 | 컬럼 순서 및 조회 조건 |
| Covering Index | 테이블 접근 비용 증가 | Index Only Scan |
| Execution Plan | 예상과 다른 실행계획 선택 | EXPLAIN ANALYZE |
| Join | 대량 테이블 JOIN 성능 저하 | Nested Loop, Hash, Merge Join |
| Offset Pagination | 뒤쪽 페이지로 갈수록 느려짐 | Cursor Pagination |
| COUNT 성능 | 대량 데이터 전체 건수 조회 | 정확한 COUNT, 추정값 |
| MVCC | 읽기와 쓰기가 동시에 발생 | PostgreSQL Snapshot |
| Connection Pool | DB 연결 부족으로 요청 대기 | HikariCP Pool Size |
| Slow Query | 특정 SQL이 서버 병목을 발생시킴 | 쿼리 튜닝 |
| 인덱스 과다 생성 | INSERT 및 UPDATE 성능 저하 | 인덱스 개수별 비교 |
| Vacuum | UPDATE 및 DELETE 반복으로 Dead Tuple 누적 | VACUUM, Autovacuum |
| 대량 데이터 삭제 | DELETE 실행 시 부하 증가 | DELETE, Batch Delete, TRUNCATE |
| Partitioning | 대용량 테이블 조회 및 관리 비용 증가 | 파티셔닝 적용 전후 |

**검증 항목**

실행계획, SQL 실행 시간, CPU, Buffer Hit, 디스크 I/O, 테이블 및 인덱스 크기.

## 06. 네트워크 및 외부 API 통신

| 실험 주제 | 문제 상황 | 해결 및 비교 대상 |
|---|---|---|
| 순차 및 병렬 요청 | 여러 외부 API 호출로 응답 지연 | 순차 호출, CompletableFuture |
| Connection Timeout | 외부 서버에 연결되지 않음 | 연결 제한 시간 |
| Read Timeout | 연결됐지만 응답이 오지 않음 | 응답 제한 시간 |
| 클라이언트 연결 종료 | 요청 처리 중 사용자가 연결을 끊음 | 서버 처리 지속 여부, 취소 정책 |
| 응답 유실 | 서버 COMMIT 이후 응답 전달 실패 | 멱등성, 결과 조회 |
| Retry | 일시적인 외부 API 장애 | 재시도 정책 |
| Exponential Backoff | 반복 재시도로 외부 서버 부하 증가 | 지수 백오프 |
| Jitter | 여러 요청이 동시에 재시도 | 재시도 시간 분산 |
| Circuit Breaker | 장애 서버에 계속 요청 | 장애 차단 및 복구 |
| Bulkhead | 특정 서비스 장애가 전체 서버로 전파 | 리소스 격리 |
| HTTP Connection Pool | 요청마다 연결 생성 | 연결 재사용 |
| RestClient vs WebClient | 블로킹 및 논블로킹 처리 차이 | 처리량 및 리소스 비교 |
| Webhook | 동일 외부 이벤트 반복 수신 | 이벤트 멱등성, 서명 검증 |
| 부분 실패 | 여러 외부 API 중 하나만 실패 | Fallback, 부분 응답 |
| 대용량 응답 | 큰 JSON 응답으로 네트워크 비용 증가 | 압축, 페이징, Streaming |

**검증 항목**

연결 시간, 응답 시간, 재시도 횟수, 오류율, 네트워크 전송량, 장애 전파 여부.

## 07. 스레드 및 비동기 처리

| 실험 주제 | 문제 상황 | 해결 및 비교 대상 |
|---|---|---|
| Thread Pool | 동시 요청 증가로 스레드 부족 | Pool Size 비교 |
| Blocking I/O | 외부 응답을 기다리며 스레드 점유 | 블로킹 및 논블로킹 비교 |
| Virtual Thread | 대량 I/O 요청으로 플랫폼 스레드 부족 | Platform Thread, Virtual Thread |
| CompletableFuture | 독립 작업을 순차적으로 실행 | 병렬 처리 |
| @Async | 이메일 발송으로 API 응답 지연 | 동기 및 비동기 처리 |
| ThreadLocal | 재사용 스레드에 이전 요청 정보 유지 | ThreadLocal 정리 |
| Context Switching | 스레드 증가로 CPU 비용 증가 | 스레드 수별 성능 |
| Thread Starvation | 특정 작업으로 다른 요청 처리 지연 | 스레드 풀 분리 |
| Thread Pool Exhaustion | 실행 가능한 스레드 및 큐 고갈 | Queue, Rejection Policy |
| Backpressure | 처리 가능한 속도보다 요청이 빠르게 들어옴 | 요청 및 작업량 제한 |
| 비동기 예외 | 비동기 작업의 오류가 호출자에게 전달되지 않음 | 예외 처리 및 결과 추적 |

**검증 항목**

TPS, 활성 스레드 수, 대기 작업 수, CPU, 메모리, p95 및 p99 응답 시간.

## 08. 캐싱 (Caching)

| 실험 주제 | 문제 상황 | 해결 및 비교 대상 |
|---|---|---|
| 캐시 적용 | 동일 데이터를 반복적으로 DB 조회 | 캐시 사용 전후 |
| Local Cache | 서버별 캐시 데이터 불일치 | Caffeine, Redis |
| Cache Aside | 캐시에 없는 데이터 조회 | DB 조회 후 캐시 저장 |
| Write Through | DB 저장과 캐시 갱신 | 쓰기 정책 비교 |
| Write Behind | 캐시 저장 후 비동기 DB 반영 | 처리 성능 및 데이터 유실 |
| TTL | 오래된 데이터가 계속 반환됨 | 만료 시간 정책 |
| Cache Invalidation | 상품 수정 후 이전 가격 반환 | 캐시 무효화 |
| Cache Stampede | 인기 상품 캐시 만료 후 DB 요청 폭증 | Lock, 요청 병합 |
| Cache Penetration | 존재하지 않는 데이터 반복 조회 | Negative Cache |
| Cache Avalanche | 여러 캐시가 동시에 만료 | TTL 분산 |
| Eviction Policy | 캐시 누적으로 메모리 부족 | LRU, LFU, 크기 제한 |
| Hot Key | 특정 캐시 키에 요청 집중 | 캐시 부하 분산 |
| Cache Consistency | DB와 캐시 데이터 불일치 | 갱신 순서 및 실패 처리 |
| 캐시 서버 장애 | Redis 연결 실패 | DB Fallback, 장애 대응 |

**검증 항목**

Cache Hit Ratio, DB 요청 수, 응답 시간, 메모리 사용량, 데이터 정합성.

## 09. JVM 및 메모리 관리

| 실험 주제 | 문제 상황 | 해결 및 비교 대상 |
|---|---|---|
| Heap Memory | 대량 객체 생성으로 메모리 증가 | Heap 크기별 비교 |
| Stack Memory | 깊은 재귀 호출 | StackOverflowError |
| Garbage Collection | 객체 생성량 증가로 GC 빈도 증가 | GC 로그 분석 |
| Memory Leak | 사용하지 않는 객체가 계속 유지됨 | 객체 참조 및 Heap Dump 분석 |
| OutOfMemoryError | 메모리 한계 초과 | 메모리 제한 및 원인 분석 |
| Static Collection | 전역 컬렉션에 데이터 계속 누적 | 크기 제한 및 제거 |
| ThreadLocal Leak | 스레드에 객체 참조가 유지됨 | remove 처리 |
| Metaspace | 클래스 메타데이터 사용량 증가 | 클래스 로딩 분석 |
| G1GC vs ZGC | GC 방식에 따른 성능 차이 | 처리량, GC Pause |
| 대용량 파일 처리 | 파일 전체를 메모리에 적재 | Streaming, Buffer |
| 대량 JSON 처리 | 응답 데이터로 Heap 사용량 증가 | 페이징, Streaming |
| Heap Dump | 메모리를 점유하는 객체 확인 | 객체 참조 및 Retained Size |
| Thread Dump | 요청이 멈추거나 처리되지 않음 | 스레드 상태 분석 |

**검증 항목**

Heap, GC 횟수, GC Pause, 객체 수, CPU, 프로세스 메모리.

## 10. 메시징 및 이벤트 처리

| 실험 주제 | 문제 상황 | 해결 및 비교 대상 |
|---|---|---|
| 동기 및 비동기 처리 | 주문 후 이메일 발송으로 응답 지연 | 동기 호출, 비동기 이벤트 |
| Event Driven | 서비스 간 결합도 증가 | 이벤트 기반 처리 |
| Message Queue | 처리할 작업이 한꺼번에 증가 | Kafka, RabbitMQ |
| Duplicate Message | 동일 메시지가 반복 전달됨 | Consumer Idempotency |
| Message Ordering | 주문 이벤트 순서가 뒤바뀜 | Partition Key, 순서 제어 |
| Message Loss | 메시지 처리 도중 서버 종료 | ACK, 재처리 |
| Dead Letter Queue | 동일 메시지가 반복 실패 | 실패 메시지 격리 |
| Transactional Outbox | DB 저장 성공 후 이벤트 발행 실패 | Outbox Pattern |
| Eventual Consistency | 서비스 간 데이터가 일시적으로 불일치 | 최종 일관성 |
| Consumer Lag | 메시지 생산 속도가 소비 속도를 초과 | Consumer 확장 |
| Delivery Semantics | 메시지 유실 또는 중복 전달 | At-most-once, At-least-once, Exactly-once의 적용 범위 |

**검증 항목**

메시지 처리량, 중복 처리, 메시지 유실, 처리 지연, 데이터 정합성.

## 11. HTTP 및 API 설계

| 실험 주제 | 문제 상황 | 해결 및 비교 대상 |
|---|---|---|
| HTTP Method | 요청 목적에 맞지 않는 메서드 사용 | GET, POST, PUT, PATCH, DELETE |
| HTTP Status | 모든 API가 200 응답 반환 | 상태 코드별 처리 |
| Validation | 잘못된 데이터가 서버로 전달됨 | Bean Validation, 업무 규칙 검증 |
| Exception Handling | API마다 오류 응답 구조가 다름 | ControllerAdvice, ProblemDetail |
| API Versioning | API 변경으로 기존 클라이언트 오류 | URL, Header 기반 버전 관리 |
| Pagination | 전체 데이터 조회로 응답 지연 | Offset, Cursor |
| Serialization | 불필요한 필드 노출 및 순환 참조 | Entity, DTO |
| File Upload | 대용량 파일로 서버 리소스 증가 | Multipart, Streaming |
| Compression | 대량 응답으로 전송 비용 증가 | Gzip 적용 전후 |
| Rate Limiting | 특정 사용자가 API를 과도하게 호출 | Token Bucket, Sliding Window |
| API Contract | 프론트엔드와 백엔드 명세 불일치 | OpenAPI, Contract Test |

**검증 항목**

상태 코드, 응답 구조, 데이터 크기, 오류 처리, 하위 호환성.

## 12. 인증 및 보안

| 실험 주제 | 문제 상황 | 해결 및 비교 대상 |
|---|---|---|
| Session vs JWT | 인증 방식에 따른 서버 구조 차이 | 세션 및 토큰 인증 |
| Session Storage | 서버 재시작 시 로그인 정보 유실 | 메모리, Redis |
| 서버 다중화 인증 | 다른 서버에서 세션을 찾지 못함 | 공유 세션 |
| JWT Expiration | 만료된 토큰으로 API 요청 | 토큰 검증 |
| Refresh Token Rotation | 갱신 토큰 재사용 | 토큰 회전 및 폐기 |
| 동시 토큰 갱신 | 여러 요청이 동시에 Refresh 수행 | 갱신 동시성 제어 |
| Authentication | 인증되지 않은 사용자 접근 | Spring Security |
| Authorization | 일반 사용자가 관리자 API 호출 | Role, Permission |
| IDOR | 다른 사용자의 주문 정보 조회 | 리소스 소유권 검증 |
| Password Hashing | 비밀번호 저장 및 검증 | BCrypt, Argon2 |
| SQL Injection | 입력값이 SQL로 해석됨 | Parameter Binding |
| CSRF | 사용자 인증 정보를 이용한 요청 | CSRF Token |
| CORS | 서로 다른 Origin 간 API 요청 | Origin 허용 정책 |
| 로그인 요청 폭증 | 반복적인 인증 요청 | Rate Limiting |

**검증 항목**

인증 성공 및 실패, 권한 위반 차단, 데이터 노출, 인증 처리 비용.

## 13. 코드 설계 및 아키텍처

| 실험 주제 | 비교 대상 |
|---|---|
| DI / IoC | 직접 객체 생성과 의존성 주입 |
| Bean Lifecycle | Spring Bean 생성 및 소멸 |
| AOP / Proxy | 직접 호출과 프록시 호출 |
| Bean Scope | Singleton, Prototype, Request |
| SOLID | 기능 추가 및 변경 시 코드 영향 범위 |
| Strategy Pattern | 여러 결제 및 할인 정책 |
| Factory Pattern | 객체 생성 책임 분리 |
| Adapter Pattern | 외부 결제 API 교체 |
| Template Method | 공통 처리 흐름 재사용 |
| Observer Pattern | 상태 변경에 따른 이벤트 처리 |
| Layered Architecture | 계층 중심 패키지 구조 |
| Package by Feature | 기능 중심 패키지 구조 |
| Clean Architecture | 비즈니스 로직과 외부 기술 분리 |
| Hexagonal Architecture | Port와 Adapter 기반 설계 |
| Domain Modeling | 데이터 중심 및 행위 중심 도메인 |
| Modular Monolith | 모듈 경계 및 의존성 관리 |
| Refactoring | 복잡한 서비스 코드의 단계적 개선 |

**검증 항목**

결합도, 응집도, 변경 파일 수, 의존성 방향, 테스트 용이성, 코드 복잡도.

## 14. 성능 및 장애 대응

| 실험 주제 | 문제 상황 |
|---|---|
| Load Testing | 정상적인 트래픽 처리 능력 확인 |
| Stress Testing | 서버 처리 한계를 초과하는 요청 |
| Spike Testing | 순간적으로 요청이 폭증 |
| Soak Testing | 장시간 실행 시 성능 저하 |
| Bottleneck Analysis | CPU, DB, 네트워크 병목 발생 |
| Connection Pool 고갈 | DB 연결 부족으로 API 요청 대기 |
| Thread Pool 고갈 | 요청 처리 스레드 부족 |
| Graceful Shutdown | 요청 처리 도중 서버 종료 |
| DB 장애 | PostgreSQL 연결 중단 |
| DB 복구 | DB 재시작 이후 서버 연결 복구 |
| Redis 장애 | 캐시 서버 연결 중단 |
| 외부 API 장애 | 외부 서비스 응답 실패 |
| Logging | 요청 및 오류 발생 원인 추적 |
| Metrics | 서버 리소스 및 처리량 분석 |
| Distributed Tracing | 여러 서비스에 걸친 요청 추적 |
| Fault Injection | 의도적으로 장애를 발생시켜 복구 검증 |

**검증 항목**

TPS, RPS, 평균 응답 시간, p95, p99, 오류율, CPU, 메모리, 복구 시간.

## 15. 테스트 및 검증 방법

| 학습 주제 | 검증 대상 |
|---|---|
| Unit Test | 개별 비즈니스 로직 |
| Integration Test | API, 서비스, DB 연동 |
| Concurrency Test | 동시에 실행되는 요청 |
| Transaction Test | COMMIT, ROLLBACK |
| Testcontainers | 실제 PostgreSQL 기반 테스트 |
| Mocking | 외부 서비스 의존성 분리 |
| Contract Test | API 계약 |
| Regression Test | 기존 오류 재발 방지 |
| Failure Recovery Test | 장애 이후 복구 |
| Load Test | 서버 처리량 및 응답 시간 |
| Boundary Test | 입력값 및 업무 규칙의 경계 조건 |
