# Backend Lab

Java, Spring Boot 및 데이터베이스를 기반으로 백엔드의 동작 원리, 실제 장애와 데이터 정합성 문제, 성능, 코드 설계를 직접 실험하고 검증하는 학습 저장소다.

## 1. 목적

- 중복 요청, 응답 유실, 동시 주문, 트랜잭션 실패, N+1, 자원 고갈 등 실제 개발 문제를 재현하고 해결한다.
- 동일한 요구사항을 여러 방식으로 구현하고 정합성, 응답 시간, 처리량, 리소스 사용량, 유지보수성을 비교한다.
- Java, Spring, JPA, PostgreSQL의 내부 동작과 기술 선택의 근거를 이해한다.
- 테스트, 로그, SQL, 실행계획 및 메트릭을 근거로 결과와 한계를 설명한다.

완성된 쇼핑몰이나 운영 인프라 구축이 목적은 아니다. 상품·주문·재고·회원·외부 결제 등은 문제 재현을 위한 모의 시나리오이며 특정 도메인에 제한하지 않는다.

## 2. 개발 환경

| 구분 | 초기 기준 |
| --- | --- |
| 언어 및 런타임 | Java 21 LTS |
| 프레임워크 | Spring Boot 4.2.0, Spring MVC |
| 빌드 | Gradle 9.x (Groovy DSL, Gradle Wrapper) |
| 패키지 | `com.backendlab` |
| 패키징 | Jar |
| 데이터베이스 | PostgreSQL 18.x |
| DB 실행 | Docker Compose |
| 데이터 접근 | Spring Data JPA, 필요 시 JDBC |
| 마이그레이션 | Flyway |
| API | REST, JSON, OpenAPI |
| 입력 검증 | Jakarta Bean Validation |
| 테스트 | JUnit, 필요 시 Mockito |
| 코드 품질 | Checkstyle, Spotless |
| 버전 관리 | Git, GitHub |

Spring Boot 버전은 `build.gradle`에, Gradle 버전은 `gradle/wrapper/gradle-wrapper.properties`에 기록한다. 버전을 변경할 때는 공식 문서와 Spring Initializr에서 지원 버전과 의존성 호환성을 확인한다.

### 도구 도입 시점

| 도구 | 도입 시점 및 역할 |
| --- | --- |
| curl | 초기 HTTP 요청 및 헤더 확인 |
| springdoc-openapi / Swagger UI | 초기 API 명세 및 수동 호출; Spring Boot 호환 버전 확인 후 추가 |
| Postman | 필요한 경우 요청 컬렉션 및 인증 흐름 관리 |
| Testcontainers | 실제 PostgreSQL 통합 테스트 |
| k6 | 동시 요청 및 부하 테스트 |
| Actuator, Micrometer | 서버 자원 및 API 성능 측정 |
| WireMock | 외부 HTTP 응답 및 오류 모의 |
| Toxiproxy | 연결 지연·끊김 등 네트워크 장애 실험 |
| Spring Security | 인증·인가 실험 |
| Redis | 캐시 및 분산 처리 실험 |
| Resilience4j | Retry, Circuit Breaker, Bulkhead 실험; 호환성 확인 |
| Kafka / RabbitMQ | 메시징 실험; 필요한 기술부터 선택 |
| Prometheus / Grafana | 장시간 메트릭 수집 및 시각화 |
| JFR, JDK 도구, VisualVM | JVM, GC, 스레드, 메모리 분석 |

모든 도구를 초기 설치하지 않는다. 초기에는 Spring MVC, 검증, DB 연결 및 기본 테스트 환경을 구성하고 실험에 따라 확장한다.

## 3. 저장소 구성

하나의 Spring Boot 애플리케이션을 기본 실험 환경으로 사용한다. 각 학습 영역은 독립적인 패키지와 API를 갖고, 실험 고유 코드는 해당 패키지에 배치한다. 아래는 전체 목표 구조이며 모든 폴더를 미리 만들지 않는다.

```text
backend-lab/
├── README.md
├── docs/
│   ├── learning-roadmap.md
│   ├── experiment-catalog.md
│   └── experiment-guide.md
├── src/
│   ├── main/
│   │   ├── java/com/backendlab/
│   │   │   ├── BackendLabApplication.java
│   │   │   ├── api/
│   │   │   ├── idempotency/
│   │   │   ├── transaction/
│   │   │   ├── concurrency/
│   │   │   ├── persistence/
│   │   │   ├── database/
│   │   │   ├── networking/
│   │   │   ├── threading/
│   │   │   ├── caching/
│   │   │   ├── memory/
│   │   │   ├── messaging/
│   │   │   ├── security/
│   │   │   ├── architecture/
│   │   │   ├── performance/
│   │   │   └── common/
│   │   └── resources/
│   │       ├── application.yml
│   │       └── db/migration/
│   └── test/
│       ├── java/com/backendlab/
│       └── resources/
├── scripts/
│   ├── http/                  # 수동 요청 예제, 필요 시
│   └── load-tests/            # k6 등 부하 테스트
├── gradle/wrapper/
├── compose.yaml
├── build.gradle
├── settings.gradle
├── gradlew
├── gradlew.bat
└── .gitignore
```

예를 들어 `idempotency/` 내부에는 주문 요청 Controller, Service, Repository, DTO 및 엔티티를 필요한 만큼 배치한다. 실험별 테스트는 `src/test/java`의 대응 패키지에 둔다. 개별 실험의 README는 해당 실험 패키지에 배치하거나, 소스와 분리해야 할 때 `docs/experiments/<experiment>/README.md`에 둔다. 같은 내용을 중복 기록하지 않는다.

실험 API는 `/api/labs/<category>/<resource>`를 기본 경로로 한다. DB 테이블은 실험별로 분리하고 Flyway 마이그레이션을 관리한다. 전역 설정, 캐시, 스레드 풀 등이 다른 실험에 영향을 주는 경우 별도 프로필·프로세스 또는 Gradle 모듈로 격리한다. `common/`은 실제 공유 코드에 한정한다.

## 4. 초기 환경 구성

저장소의 생성·clone 여부를 먼저 확인한다. 이미 로컬 저장소가 있다면 재생성하거나 `.git`을 삭제하지 않는다.

```bash
cd backend-lab
java -version
/usr/libexec/java_home -V  # macOS에서 설치된 JDK 확인
git status --short
```

[Spring Initializr](https://start.spring.io/)에서 다음 기준으로 프로젝트를 생성한다.

| 항목 | 선택 기준 |
| --- | --- |
| Project | Gradle - Groovy |
| Language | Java |
| Spring Boot | `build.gradle`에 지정된 버전 |
| Group | `com.backendlab` |
| Artifact / Name | `backend-lab` |
| Package name | `com.backendlab` |
| Packaging | Jar |
| Java | 21 |
| Dependencies | Spring Web (MVC), Validation, Spring Data JPA, PostgreSQL Driver, Flyway Migration |

초기 생성 ZIP은 별도 임시 폴더에 풀고 기존 저장소에 필요한 파일만 옮긴다. 기존 README, `.git`, 문서 및 사용자 작업을 덮어쓰지 않는다. Spring Initializr가 제공하는 실제 의존성 이름은 버전에 따라 다를 수 있다. Flyway의 PostgreSQL 지원 모듈, 테스트 의존성 및 Gradle 호환성은 생성된 빌드 파일에서 확인한다.

Docker Compose로 로컬 PostgreSQL을 구성하고 DB 접속 설정과 Flyway 초기 마이그레이션을 준비한다. DB 비밀번호는 로컬 환경 변수 등으로 관리하며 실제 비밀정보를 커밋하지 않는다. JPA 스키마 관리는 Flyway를 기준으로 하고 `ddl-auto=validate`를 적용한다. DB 없는 순수 Java 실험은 별도 단위 테스트로 실행할 수 있다.

설정 후 실행할 명령 예시:

```bash
docker compose up -d
./gradlew --version
./gradlew bootRun
```

별도 터미널에서 실제 구현한 API에 curl로 접근한다. Swagger UI는 호환되는 springdoc-openapi 의존성을 추가한 후 일반적으로 `http://localhost:8080/swagger-ui/index.html`에서 확인한다. OpenAPI JSON은 일반적으로 `/v3/api-docs`에서 제공된다. 경로는 실제 설정에 따라 달라질 수 있다.

```bash
./gradlew test
./gradlew build
```

Checkstyle과 Spotless 구성 후에는 해당 태스크(`checkstyleMain`, `checkstyleTest`, `spotlessCheck`, `spotlessApply` 등)를 검증한다. 초기 실행, DB 연결, 마이그레이션, 테스트 및 빌드가 확인되면 Git에 커밋한다. 이 문서는 실행 명령 예시이며 서버 코드나 설정 파일을 생성하지 않는다.

## 5. 요청을 보내고 결과를 확인하는 방법

별도의 웹 화면을 모든 실험에 만들지 않는다. 목적에 맞는 도구로 동일한 서버 API를 호출한다.

| 목적 | 도구 | 확인할 결과 |
| --- | --- | --- |
| API 명세 및 정상·오류 요청 | Swagger UI, curl | 상태 코드, JSON, 헤더 |
| 여러 API 호출 및 인증 | curl, Postman | 쿠키, 토큰, 요청 흐름 |
| 동시 요청 및 처리량 | k6, Java 동시성 테스트 | 성공·실패, TPS/RPS, p95/p99, 정합성 |
| 트랜잭션·N+1·Lock | JUnit, Testcontainers | 실제 DB 결과, SQL 수, 롤백, 대기 |
| 네트워크 장애 | Toxiproxy, WireMock, 제어된 서버 지연 | 요청 결과 불명, 재시도, 복구 |
| 사용자 행동 | `frontend-lab` | 중복 클릭, 응답 지연, 재요청, UI 상태 |

Swagger UI는 API 탐색 및 수동 검증 도구이지 부하 테스트 도구가 아니다. JUnit과 Testcontainers는 실행 중인 개발 서버 없이도 테스트 컨텍스트 및 임시 DB를 통해 검증할 수 있다. HTTP 요청의 성공 응답만으로 DB 정합성을 판단하지 않는다.

## 6. frontend-lab 연동

- 기본 개발 서버: `frontend-lab`은 `localhost:3000`, `backend-lab`은 `localhost:8080`을 사용한다(포트 변경 가능).
- 독립 프론트엔드 실험은 기존 Next.js Route Handler 또는 모킹 환경을 유지한다.
- 실제 백엔드가 필요한 실험에서만 Next.js rewrite/프록시를 사용하거나 브라우저에서 직접 호출하도록 로컬 CORS를 명시적으로 설정한다. 서버 전용 URL과 브라우저 공개 설정을 구분한다.
- 인증 실험에서는 Cookie, credentials, SameSite, CSRF, Origin을 실제 요청 환경에 맞춰 검증한다. 전체 Origin 허용으로 우회하지 않는다.
- 백엔드 API는 프론트엔드가 실행되지 않아도 독립적으로 호출·테스트할 수 있어야 한다.

예: 프론트의 주문 버튼에서 요청을 보내고 서버의 멱등성을 확인한다. 부하 테스트에서는 프론트 화면을 거치지 않고 같은 API를 k6로 호출한다. 실험의 상세 절차는 [실험 가이드](docs/experiment-guide.md)를 참고한다.

## 7. 학습 문서

- [학습 로드맵](docs/learning-roadmap.md) — 전체 학습 범위와 우선순위
- [학습 및 실험 목록](docs/experiment-catalog.md) — 주제별 문제 상황, 비교 대상 및 검증 항목
- [실험 가이드](docs/experiment-guide.md) — 구현, 요청 전송, 측정, 테스트 및 기록 규칙

실험별로 문제, 가설, 실행 방법, 실제 결과, 해결 방법, 장단점 및 한계를 기록한다. 변경 이력은 Git으로 관리한다. 별도 CHANGELOG는 만들지 않는다.
