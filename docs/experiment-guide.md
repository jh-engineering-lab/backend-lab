# Backend Lab 실험 가이드

## 1. 학습 및 실험 절차

1. **문제 설정:** 실제로 발생할 수 있는 서버 문제와 검증할 질문을 정한다.
2. **개념 학습:** Java, Spring, JPA, PostgreSQL 등 실제 사용 버전의 공식 문서를 확인한다.
3. **가설 및 조건 설정:** 입력, 동시 요청 수, 지연, 초기 데이터, 예상 결과 및 성공 기준을 정한다.
4. **기준 구현:** 가장 단순한 구현을 직접 작성하고 정상 요청을 확인한다.
5. **문제 재현:** 중복 요청, 예외, 경쟁, 장애, 대량 데이터 등으로 문제를 관찰한다.
6. **대안 구현:** 해결 방법을 비교하고 실패·경계 조건과 다중 인스턴스 범위를 검증한다.
7. **측정 및 리뷰:** 테스트, HTTP 응답, DB 상태, 로그, SQL, 실행계획, 메트릭으로 결과를 검증한다.
8. **기록:** 원인, 실제 결과, 장단점, 한계 및 실무 적용 기준을 정리한다.

실험은 작게 시작한다. 멱등성이나 동시성 검증에 쇼핑몰 전체, 실제 결제, 로그인 화면 등이 필요하지는 않다. 성능 수치보다 데이터 정합성이 중요한 실험에서는 업무 불변조건을 먼저 검증한다.

## 2. 실행 환경 및 구조 규칙

기본 기술과 초기화 절차는 [README](../README.md)를 따른다.

- 실험별 API는 `/api/labs/<category>/<resource>` 경로를 사용한다. 구현 전략을 비교할 때는 하위 경로 또는 명시적인 실험 설정으로 분리한다.
- 실험 고유 Controller, Service, Repository, Entity, DTO 및 설정은 해당 패키지에 둔다. 실제로 재사용되는 코드만 `common/`에 배치한다.
- 테스트는 `src/test/java`의 대응 패키지, 부하 스크립트는 `scripts/load-tests/`, 수동 HTTP 요청 예제는 필요 시 `scripts/http/`에 둔다.
- Flyway로 실험 스키마를 관리하고 JPA의 임의 스키마 변경에 의존하지 않는다. 실험별 테이블 또는 스키마, 초기 데이터, 리셋 방법을 구분한다.
- 의도적인 버그, 보안 취약점, 메모리 고갈, 장애 주입은 격리된 로컬·테스트 환경에서만 실행한다. 실제 서비스나 개인정보, 결제 정보, 회사 시스템을 대상으로 하지 않는다.
- 캐시·DB·스레드 풀·JVM 옵션 등 전역 상태의 영향이 크면 별도 프로필, 프로세스 또는 모듈로 격리한다. 실험 종료 후 리소스를 정리한다.
- 단일 JVM에서 성공한 결과를 다중 인스턴스에서도 유효하다고 가정하지 않는다.

## 3. 요청 전송 및 검증 도구

백엔드 실험실은 화면 없이도 동작하고 검증할 수 있어야 한다. Swagger UI, curl, Postman, k6, 자동화 테스트, frontend-lab은 서로 다른 역할을 갖는다.

| 도구 | 사용 방법 | 적합한 실험 |
| --- | --- | --- |
| Swagger UI | 브라우저에서 OpenAPI 문서 열기, Try it out, Execute | 정상·실패 API, 헤더, JSON 계약 |
| curl | 터미널에서 메서드, 헤더, body, timeout 지정 | 동일 요청 재전송, 상태 코드 및 네트워크 확인 |
| Postman | 요청 컬렉션, 환경 변수, 쿠키 등 관리 | 로그인부터 여러 API를 순차 검증 |
| JUnit / Mockito | 메서드 및 업무 로직 자동 검증 | 단위 테스트, 실패·경계 조건 |
| Testcontainers | 테스트에서 임시 PostgreSQL 실행 | 실제 DB 트랜잭션, JPA, Lock, 제약조건 |
| k6 | 스크립트에서 가상 사용자·반복·요청 정의 | 동시 요청, 부하, 처리량 및 지연 |
| WireMock | 외부 API를 모의하고 지연·오류 응답 제어 | 서버의 외부 호출, retry, timeout |
| Toxiproxy | 로컬 프록시를 통해 네트워크 지연·끊김 제어 | 응답 유실 및 연결 장애 |
| frontend-lab | Next.js 화면에서 실제 백엔드 API 호출 | 사용자 행동, UI 방어, 통합 오류 처리 |

Swagger UI는 기본 API 명세와 수동 호출을 위한 도구다. 실제 부하를 만들거나 데이터 정합성을 자동 검증하는 도구는 아니다. JUnit 통합 테스트는 개발 서버를 별도로 실행하지 않고도 테스트 컨텍스트에서 수행할 수 있다. 실제 HTTP 서버를 통과하는 검증은 랜덤 포트 통합 테스트나 외부 HTTP 도구로 수행한다.

### 3.1 수동 요청 예시: curl

다음은 LAB-001에서 구현할 API 계약 예시다. 실제 서버 코드가 완성된 뒤 사용할 수 있다.

```bash
curl -i -X POST 'http://localhost:8080/api/labs/idempotency/orders' \
  -H 'Content-Type: application/json' \
  -H 'Idempotency-Key: lab-order-001' \
  -d '{"productId":1,"quantity":1}'
```

동일 명령을 다시 실행하여 상태 코드와 주문 ID를 확인한다. 다른 수량으로 동일 키를 보내면 충돌로 처리하는 계약을 검증한다. 요청을 2회 보냈다는 사실과 실제 주문이 2회 생성됐다는 사실을 구분한다. DB의 주문 수, 재고, 멱등성 레코드를 함께 확인한다.

Swagger UI에서는 같은 경로의 요청 body와 `Idempotency-Key` 헤더를 입력한다. 헤더가 OpenAPI 명세에 선언되어 있어야 UI에 입력 항목이 표시된다. 서버에 springdoc-openapi의 호환 버전이 설정되어 있어야 한다.

### 3.2 동시 요청 예시: k6

예상 스크립트 위치: `scripts/load-tests/idempotency.js`. 아래 코드는 실험 설계용 예시이며 아직 파일로 생성하거나 실행하지 않았다. k6 설치, 서버 실행, API 구현 및 DB 초기화가 선행되어야 한다.

```javascript
import http from 'k6/http';
import { check } from 'k6';

export const options = {
  scenarios: {
    duplicate_requests: {
      executor: 'shared-iterations',
      vus: 100,
      iterations: 100,
      maxDuration: '30s',
    },
  },
};

const baseUrl = __ENV.BASE_URL || 'http://localhost:8080';
const key = __ENV.IDEMPOTENCY_KEY || 'lab-order-001';

export default function () {
  const response = http.post(
    `${baseUrl}/api/labs/idempotency/orders`,
    JSON.stringify({ productId: 1, quantity: 1 }),
    {
      headers: {
        'Content-Type': 'application/json',
        'Idempotency-Key': key,
      },
    },
  );

  check(response, {
    'response matches example contract': (r) =>
      [200, 201, 409].includes(r.status),
  });
}
```

```bash
k6 run -e IDEMPOTENCY_KEY=lab-run-001 scripts/load-tests/idempotency.js
```

100 VU와 총 100회 반복을 설정한 예시다. 정확히 같은 시각에 100개 요청이 도착하는 것을 보장하지는 않는다. 정밀한 경쟁 재현에는 테스트 코드의 시작 장벽과 별도 트랜잭션을 사용한다. 409는 처리 중 충돌을 반환하도록 정한 경우의 예시이며, 실제 상태 코드·body 계약에 맞춰 검증을 강화한다. 모든 응답의 상태 코드만 검사해서는 주문 1건을 보장할 수 없으므로 실험 종료 후 DB 상태를 반드시 확인한다.

재고 동시성 실험에서는 동일한 멱등성 키가 아니라 서로 다른 논리 주문마다 고유한 키를 사용한다. 각 실험 실행 전 초기 데이터를 복원하거나 고유한 실행 ID를 사용한다.

### 3.3 자동화 테스트

- 단위 테스트: 주문 수량 검증, 상태 전이, 금액 계산, 요청 데이터 비교 등을 검증한다.
- 통합 테스트: 실제 PostgreSQL을 사용하는 Testcontainers로 UNIQUE 제약, JPA 동작, 롤백, 격리 수준 및 Lock을 확인한다.
- 동시성 테스트: ExecutorService, CountDownLatch 또는 CyclicBarrier로 여러 작업의 시작을 조정한다. 각 작업은 독립 트랜잭션 및 필요한 연결을 사용하고, 완료 후 새 트랜잭션에서 DB 상태를 검증한다.
- 테스트 메서드 전체를 감싸는 자동 롤백 트랜잭션이 별도 스레드나 실제 HTTP 요청의 커밋을 대신하지 않는다. 초기 데이터의 commit 가시성과 테스트 후 정리 방법을 명시한다.
- 테스트에는 무한 대기 방지를 위한 시간 제한과 자원 정리를 적용한다. 단순 sleep에만 의존해 경쟁 상태를 재현하지 않는다.

### 3.4 프론트엔드 연결

`frontend-lab`의 중복 클릭 또는 Timeout 실험에서 Spring Boot API를 호출한다. Next.js Route Handler 모킹으로 검증할 수 없는 서버 측 정합성을 확인할 때만 연결한다. 브라우저에서 직접 호출하면 Origin이 다르므로 제한된 CORS 정책이 필요하며, Next.js rewrite/프록시를 사용하면 동일 출처 경로로 요청할 수 있다. 프록시 자체의 지연·타임아웃도 별도 조건으로 기록한다.

## 4. 첫 실험 설계: LAB-001 멱등성 및 중복 요청

목적: 동일한 논리 주문이 여러 번 전송되어도 업무 처리가 한 번만 일어나도록 설계하고 검증한다.

| 항목 | 초기 조건 |
| --- | --- |
| API | `POST /api/labs/idempotency/orders` |
| 요청 | 상품 ID, 수량, `Idempotency-Key` |
| 데이터 | 테스트 상품 1개, 초기 재고 10개, 요청당 수량 1개 |
| 중복 요청 | 동일 키·동일 body 2회 순차, 이후 100회 동시 요청 |
| 비교 | 중복 방지 없음, 조회 후 저장, DB UNIQUE 및 원자적 처리 |
| 성공 기준 | 동일 논리 주문의 주문 생성·재고 차감 각 1회, 최종 재고 9개 |
| 검증 도구 | curl 또는 Swagger UI, JUnit + Testcontainers, k6 |

### 구현 및 비교

1. 중복 방지 없이 주문을 저장하여 문제를 재현한다. 초과 판매는 별도 실험으로 구분한다.
2. 요청 키를 조회한 후 저장하는 방식에서 동시에 요청이 도착하면 경쟁이 발생할 수 있음을 검증한다.
3. DB UNIQUE 제약과 트랜잭션을 이용해 요청 키 확보와 업무 변경을 안전하게 처리한다. 단순 조회만으로 중복을 방지했다고 판단하지 않는다.
4. 요청 키를 사용자·업무 범위에 맞게 구분하고 요청 데이터의 동일성, 결과 저장 및 재사용 정책을 설계한다. 인증이 없는 초기 실험에서는 고정된 테스트 사용자 범위를 명시한다.
5. 같은 키에 다른 body가 들어오면 거부하고, 처리 중 요청은 대기 또는 명시적인 충돌 응답 중 하나로 계약을 정한다.
6. 트랜잭션 실패 시 키와 업무 데이터의 상태가 어떻게 되는지 검증한다. PostgreSQL에서 UNIQUE 위반 후 실패한 트랜잭션 안에서 그대로 조회를 계속하지 않는다. 충돌 처리 방식에 따라 원자적 INSERT 또는 새 트랜잭션에서 기존 결과를 조회하는 등의 대안을 검토한다.
7. 키 보관 기간, 만료 이후 재요청, 프로세스 재시작 및 다중 인스턴스에서의 한계를 확인한다.

초기 실험은 로컬 DB 안의 모의 주문과 재고 변경에 한정한다. 실제 외부 결제의 정확히 한 번 실행을 보장하는 모델이 아니다. 외부 결제의 멱등성 키, 상태 조회, 보상 및 복구는 후속 실험에서 다룬다.

## 5. 후속 실험 설계

### LAB-002: 응답 유실 및 안전한 재시도

1. 서버가 주문 트랜잭션을 commit한 뒤 HTTP 응답을 지연하도록 실험 경계를 설계한다. 응답 지연을 트랜잭션 내부에 넣으면 다른 상황이 되므로 구분한다.
2. curl의 `--max-time 1` 또는 프록시 장애 주입으로 클라이언트가 응답을 받지 못하는 상황을 만든다. 예를 들어 commit 이후 응답을 3초 지연시키는 조건을 사용한다.
3. 서버 로그와 DB에서 실제 commit이 완료됐는지 확인한다. 클라이언트 timeout만으로 commit 여부를 추정하지 않는다.
4. 동일한 키·body로 재요청하여 기존 주문 결과를 반환하고 추가 차감이 없는지 검증한다.
5. commit 이전 실패, 처리 중 재요청, commit 이후 프로세스 종료 등도 구분하여 검증한다.

응답 지연과 클라이언트 timeout은 응답 미수신을 재현하는 방법이다. 실제 패킷 유실이나 연결 단절을 검증하려면 Toxiproxy 등으로 별도 실험한다. 클라이언트 요청 취소가 서버 작업의 취소나 롤백을 자동 보장하지는 않는다.

### LAB-004: 재고 동시성

| 항목 | 조건 |
| --- | --- |
| 초기 재고 | 10개 |
| 요청 | 서로 다른 논리 주문 100건, 각 수량 1개 |
| 비교 | 제어 없음, synchronized, ReentrantLock, 비관적 락, 낙관적 락, 조건부 UPDATE |
| 서버 | 단일 JVM부터 시작하고 이후 2개 인스턴스에서 비교 |
| 성공 기준 | 초과 판매 0건, 성공 주문 수와 차감 수 일치, 재고 음수 없음 |

모든 요청이 정상 처리되거나 재고 부족으로 종료되는 조건에서는 성공 10건, 재고 0개를 목표로 한다. 락 충돌, 타임아웃, 재시도 제한으로 인한 실패는 별도 집계한다. synchronized나 ReentrantLock의 잠금 범위가 실제 DB commit까지 포함되는지 확인한다. 다중 JVM에서는 로컬 락만으로 정합성을 보장할 수 없다.

### LAB-007: JPA N+1

상품 100개와 각 상품의 옵션 목록을 반환하는 API를 만든다. Lazy Loading으로 연관 컬렉션을 순회하는 기준 구현과 Fetch Join, EntityGraph, Batch Fetching, DTO Projection을 비교한다.

- 동일한 응답 필드, 데이터 분포 및 페이지 조건을 사용한다.
- Hibernate Statistics 또는 SQL 계측으로 실제 SQL 실행 수를 확인한다. 테스트 데이터 생성 및 초기화 SQL은 조회 측정과 분리한다.
- 1차 캐시, 2차 캐시, DB 캐시 및 OSIV 조건을 기록한다.
- SQL 수 외에도 결과 행 수, 전송량, API 응답 시간, Heap, 페이지 정확성을 확인한다.
- 컬렉션 Fetch Join과 페이징을 함께 사용할 때 발생하는 제약과 대안을 검증한다.

## 6. 측정 기준 및 도구

| 영역 | 측정 지표 | 도구 |
| --- | --- | --- |
| API / 네트워크 | 상태 코드, 요청 수, 응답 크기, 지연, 재시도 | curl, Swagger UI, k6, 서버 로그 |
| 정합성 | 주문 수, 잔액, 재고, 중복, 롤백, 최종 상태 | SQL, JUnit, Testcontainers |
| 동시성 | 성공·실패·충돌, Lock 대기, 재시도, 처리량 | k6, pg_locks, pg_stat_activity |
| JPA / DB | SQL 수, 실제 행 수, 실행계획, 버퍼, DB 시간 | Hibernate Statistics, EXPLAIN (ANALYZE, BUFFERS) |
| 서버 자원 | CPU, Heap, GC pause, 스레드, 연결 풀 active/pending | Actuator, Micrometer, JFR, Java Mission Control, VisualVM, JDK 도구 |
| 캐시 | 적중률, DB 요청, 키 수, TTL, 메모리, stale 응답 | Redis 지표, Micrometer, 로그 |
| 부하 | RPS/TPS, p50/p95/p99, 오류율, 처리량, 큐 길이 | k6, Actuator, Prometheus/Grafana |
| 설계 | 변경 범위, 책임, 결합도, 의존성 방향, 테스트 용이성 | 코드 리뷰, 테스트 |
| 장애 복구 | 실패 범위, 복구 시간, 재시도, 최종 데이터 | WireMock, Toxiproxy, 로그, DB |

### 비교 조건

- OS, CPU, 메모리, JDK·Spring Boot·DB·Gradle 버전, JVM 옵션, 서버 수, 연결 풀·스레드 풀 설정을 기록한다.
- 동일한 데이터 분포, 요청 payload, 동시성, 테스트 기간 및 기능 계약을 유지한다. 비교 대상 변수만 변경한다.
- 워밍업, 초기 DB 상태, 캐시 cold/warm, 커넥션 재사용, JIT 및 GC 조건을 구분한다. 부하 생성기의 CPU·네트워크 병목도 확인한다.
- 충분한 표본을 수집하고 반복 횟수, 중앙값, p95/p99, 오류율을 기록한다. 작은 표본의 p99를 일반화하지 않는다.
- RPS(HTTP 요청 수)와 업무 TPS(성공적으로 처리한 업무 트랜잭션 수)를 구분한다. 중복 요청이 많은 경우 둘의 값이 다를 수 있다.
- 성공과 실패를 섞은 평균만 비교하지 않는다. 상태 코드별·업무 결과별 지연과 성공률을 함께 기록한다.
- SQL 로깅, 프로파일링, 계측의 오버헤드를 고려한다. EXPLAIN ANALYZE는 실제 SQL을 실행하므로 변경 쿼리는 격리된 테스트 환경에서 주의하여 사용한다.
- 메모리는 JVM Heap, 프로세스 RSS, native memory, DB·Redis 메모리를 구분한다. 캐시 증가가 곧 누수는 아니며 GC 이후 살아 있는 객체와 참조를 확인한다.
- 실제 측정하지 않은 수치나 테스트하지 않은 장애 복구를 검증 완료로 기록하지 않는다.

## 7. 코드 및 테스트 규칙

- Java 식별자는 의미 있는 영어를 사용한다. 변수·메서드는 camelCase, 클래스는 PascalCase, 상수는 UPPER_SNAKE_CASE, 패키지는 소문자를 사용한다.
- 들여쓰기는 공백 4칸, K&R 중괄호, 한 줄 120자 목표를 기본으로 한다. Checkstyle 및 Spotless 설정은 초기 환경에서 검증한다.
- 생성자 주입을 기본으로 하고 Controller, 업무 로직, 데이터 접근 책임을 구분한다. 실험을 위해 불필요한 계층을 만들지 않는다.
- 금액은 BigDecimal 또는 정수 최소 화폐 단위를 사용한다. 입력 검증과 권한, 가격·재고 등 신뢰가 필요한 판단은 서버에서 수행한다.
- SQL은 파라미터 바인딩을 사용한다. DB의 PK, FK, UNIQUE, CHECK 등 필요한 제약을 활용한다.
- 트랜잭션 경계는 업무 작업 단위와 일치시키고 예외를 무조건 성공으로 변환하지 않는다.
- 테스트 이름은 대상, 조건, 예상 결과를 표현한다. 정상·실패·경계 조건을 검증하고 고정 데이터와 재현 가능한 초기화 방법을 사용한다.
- 로그에는 실험 실행 ID, 요청 ID, 처리 상태 및 시간을 기록하되 인증 토큰, 비밀번호, 개인정보 등 비밀정보는 기록하지 않는다.

## 8. 학습 기록 및 Git

각 실험의 README는 다음 내용을 필요한 만큼 기록한다.

```markdown
# LAB-XXX. 실험 이름

## 학습 목적 및 문제 상황
## 개념 및 동작 원리
## 가설, 환경, 입력 조건, 성공 기준
## 기준 구현 및 문제 재현
## 해결 방법 및 비교
## 실행 방법 (서버, 요청, 테스트, DB 초기화)
## 실제 결과 (HTTP, SQL, 로그, 측정값)
## 장단점, 한계 및 실무 적용 기준
## 참고 자료
```

- 실행하지 않은 결과는 미검증으로 표시한다. 예상 결과와 실제 결과를 분리한다.
- 기본 브랜치는 `main`, 실험 브랜치는 `experiment/idempotency` 등의 형식을 사용한다. 의도적인 문제 구현은 실험 코드로 명확히 격리한다.
- 커밋은 목적별로 나누고 `feat`, `fix`, `refactor`, `test`, `docs`, `chore`, `perf` 등을 사용한다.
- Gradle Wrapper, 빌드 설정, 마이그레이션, 테스트 및 부하 스크립트를 필요한 범위에서 커밋한다. 빌드 결과물, 실제 비밀정보, 로컬 DB 데이터, 대용량 dump 등은 제외한다.
- AI는 개념 설명, 실험 설계, 코드 리뷰 및 디버깅 파트너로 활용한다. 명시적인 요청 없이 기존 기준 문서나 기술 스택을 변경하지 않는다.
- 별도 CHANGELOG는 만들지 않고 변경 이력은 Git으로 관리한다.

## 9. 참고 공식 자료

실험 시 실제 사용 버전에 맞는 문서를 확인한다. 아래 링크는 탐색 시작점이며 현재 의존성 호환성이나 설정의 검증 완료를 의미하지 않는다.

- Spring Boot: https://docs.spring.io/spring-boot/
- Spring Framework: https://docs.spring.io/spring-framework/reference/
- Hibernate ORM: https://hibernate.org/orm/documentation/
- PostgreSQL: https://www.postgresql.org/docs/
- springdoc-openapi: https://springdoc.org/
- k6: https://grafana.com/docs/k6/latest/
- Testcontainers for Java: https://java.testcontainers.org/
- WireMock: https://wiremock.org/docs/
- Toxiproxy: https://github.com/Shopify/toxiproxy
- AWS Builders' Library (안전한 재시도, 멱등성): https://aws.amazon.com/builders-library/
