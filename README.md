# 📚 덕후감 - 독서의 즐거움을 공유하는 커뮤니티

![logo](./docs/logo.png)

> 이 저장소는 5인 팀 프로젝트 [원본 저장소](https://github.com/sb5-deokhugam-team8/deokhugam-backend)를 포크해 **팀장 박지성의 포트폴리오용으로 정리**한 것입니다. 원본의 코드와 기록은 그대로 두었습니다.
>
> 운영 기간: 2025.10 ~ 2025.11 · 현재 AWS 리소스를 정리해 서비스는 종료되었습니다. 동작은 아래 시연 영상과 로컬 실행으로 확인할 수 있습니다.

### 내 역할 (박지성 · 팀장)

- **시스템 아키텍처 설계**와 팀 협업 환경(이슈·PR 템플릿) 구성
- **도서·댓글 도메인** API 구현 (등록 · 수정 · 논리/물리 삭제 · 커서 기반 목록)
- **외부 API 연동**: Naver 책 검색 API로 ISBN 도서 정보 조회, OCR.space API로 책 사진에서 ISBN 인식
- **이미지 저장**: 도서 썸네일을 서버에서 S3에 저장하고 DB에는 URL만 저장, 개발 환경은 로컬 디스크로 분리

자세한 내용은 [팀원별 담당 기능](#박지성)에 있습니다.

### 시연 영상

https://github.com/user-attachments/assets/a84797e2-13ed-41fb-96e2-f9f9a5295367

### 관련 자료

> 배치 스케줄링 및 집계는 별도 저장소: [deokhugam-batch](https://github.com/sb5-deokhugam-team8/deokhugam-batch)
>

> 협업 문서: [Notion 팀 문서 바로가기](https://www.notion.so/5-8-2a0911ad8de0805d9c81fee4d4337223?pvs=21)
>

> 발표자료 PDF: [8팀_덕후감_발표자료.pdf](./docs/8팀_덕후감_발표자료.pdf)
>

---

# **🔍** 프로젝트 개요

덕후감(Deokhugam)은 **책 읽는 즐거움을 공유하고,** 인증/인가, 사용자/도서/리뷰/댓글/알림 등 **지식과 감상을 나누는 책 덕후들의 커뮤니티 플랫폼**입니다.

- **프로젝트 기간**: 2025.10.20 ~ 2025.11.07
- **목표**: 백엔드 서버와 배치 서버의 분리 구현을 통한 안전성 및 성능 확보
- **주요 특징:**
    - PostgreSQL + Spring Data JPA 기반 안정적 데이터 관리
    - Spring Batch를 이용한 대시보드 순위 관리
    - WebClient를 이용한 2개의 OpenAPI 연동
    - CI/CD를 이용한 자동 배포 구현
    - Docker 컨테이너 기반 멀티 서버 구성
    - AWS ECS, ECR, RDS, S3를 통한 클라우드 배포

---

# 👥 팀원 소개

| 팀장 | 팀원 | 팀원 | 팀원 | 팀원 |
| --- | --- | --- | --- | --- |
| <img src="https://avatars.githubusercontent.com/u/142771763?s=400&u=0d09371b5614ae44a221c553da1e66263ae1562d&v=4" width="120" /> | <img src="https://avatars.githubusercontent.com/u/104526249?v=4" width="120" /> | <img src="https://avatars.githubusercontent.com/u/112528806?v=4" width="120" /> | <img src="https://avatars.githubusercontent.com/u/217701870?v=4" width="120" /> | <img src="https://avatars.githubusercontent.com/u/96003021?v=4" width="120" /> |
| [**박지성**](https://github.com/jisung403) | [**정수진**](https://github.com/5ranke) | [**김지은**](https://github.com/j2eun0922) | [**차규환**](https://github.com/chagyuhwan) | [**변우혁**](https://github.com/woohyuk99) |

---

# 📌주요 기능

| 영역 | 기능 |
| --- | --- |
| 사용자 | 회원가입 · 로그인 · 수정 · 탈퇴 |
| 도서 | OCR ISBN · NAVER API 조회 · 등록/수정/삭제 · 목록/상세 |
| 리뷰 | 등록 · 수정 · 삭제 · 상세/목록 조회 |
| 댓글 | 등록 · 수정 · 삭제 · 상세/목록 조회 |
| 알림 | 등록 · 읽음 처리 · 전체 읽기 · 목록 조회 |
| 대시보드 | 인기 도서 · 인기 리뷰 · 파워 유저 순위 |

> API 문서(Swagger): 운영 서버는 종료되어, 아래 '로컬 실행 방법'대로 실행한 뒤 `http://localhost:8080/swagger-ui/index.html` 에서 확인할 수 있습니다.

---

# **🧩 팀원별 담당 기능**

### 박지성

- 시스템 아키텍처 설계
- 도서 썸네일 저장: 업로드된 이미지를 서버에서 S3에 저장하고 DB에는 이미지 URL만 저장. `FileStorage` 인터페이스로 운영(S3)과 개발(로컬 디스크) 저장소를 프로필별로 분리
- ISBN 도서 정보 조회: ISBN으로 Naver 책 검색 API(WebClient)를 호출해 제목·저자·출판사·출간일·소개와 표지 이미지를 받아옴 (도서 등록 시 입력값을 미리 채우는 용도)
- OCR ISBN 인식: 책 사진을 OCR.space API로 텍스트 변환한 뒤, 정규식으로 ISBN-13(없으면 ISBN-10)을 찾아 정규화해 반환. 인식에 쓴 사진은 저장하지 않음
- 도서 API: 등록 · 수정 · 논리/물리 삭제 · 상세 조회 · 커서 기반 목록 조회
- 댓글 API: 등록 · 수정 · 논리/물리 삭제 · 상세 조회 · 커서 기반 목록 조회, 댓글 작성 시 리뷰 작성자 알림 생성 호출

### 정수진

- 배포 아키텍처 설계
- GitHub Actions 통한 자동 배포(CI/CD) 파이프라인 구축
- Dockerfile을 각각 서버에 구현함으로써 각각의 애플리케이션 실행 환경 정의
- S3, RDS, ECR, ECS를 이용하여 배포 구현
- 리뷰 파트 구현

### 김지은

- 배치 서버 개발 리드
- 스케줄러, job을 이용하여 오전 9시에 점수 및 순위가 자동으로 계산되도록 구현
- 사용자 관리 및 대시보드 구현

### 차규환

- 배치 서버 개발
- 스케줄링 기반 알림 삭제 로직 구현
- 알림 파트 구현

### 변우혁

- 발표 자료 준비

---

# **⚙️ 기술 스택**

![stack](./docs/Stack.png)

---

# 🖥️ 시스템 아키텍처

![arcitact](./docs/Arcitact.png)

- 프론트엔드는 부트캠프에서 제공받은 빌드 결과물을 사용했고, 별도 서버 없이 백엔드 `static`에 포함해 Spring Boot가 함께 제공했습니다. 팀은 백엔드·배치 서버와 배포를 개발했습니다.
- 배포: GitHub Actions가 백엔드·배치 이미지를 각각 빌드해 ECR에 올리고, 하나의 ECS 클러스터 안 두 서비스(백엔드, 배치)를 새 이미지로 업데이트합니다.
- 도메인 없이 AWS 주소로 운영했고, 현재는 리소스를 정리해 서비스를 종료했습니다.

---

# 📚 ERD

![erd](./docs/ERD.png)

---

# **📁** 프로젝트 구조

### 백엔드 서버

```markdown
backend/                           # 덕후감 백엔드 루트 디렉토리
├── .github/                       # GitHub 설정 및 협업/배포 관련 구성
│   ├── ISSUE_TEMPLATE/            # 이슈 템플릿 (버그/기능요청 등)
│   ├── PULL_REQUEST_TEMPLATE/     # PR 템플릿
│   └── workflows/                 # GitHub Actions CI/CD 워크플로우 정의
├── Dockerfile                     # Docker 이미지 빌드 설정
├── config/                        # 스프링 및 전역 환경 설정
├── controller/                    # REST API 엔드포인트 (@RestController)
├── dto/                           # 계층 간 데이터 전달용 DTO 모듈
│   ├── book/                      # 도서 관련 DTO
│   │   └── naver/                 # 네이버 API 연동 DTO
│   ├── comment/                   # 댓글 DTO
│   ├── cursor/                    # 커서 기반 페이지네이션 DTO
│   ├── dashboard/                 # 대시보드/통계 DTO
│   ├── notification/              # 알림 DTO
│   ├── review/                    # 리뷰 DTO
│   └── user/                      # 사용자/인증 DTO
├── entity/                        # JPA 엔티티 모듈
│   └── base/                      # 공통 엔티티(BaseEntity)
├── exception/                     # 예외 및 에러 코드 관리
│   ├── book/                      # 도서 도메인 예외
│   └── user/                      # 사용자 도메인 예외
├── integration/                   # 외부 서비스 연동 API 모듈
│   ├── naver/                     # 네이버 도서 API 연동
│   └── ocr/                       # OCR(이미지 텍스트 변환) API 연동
├── mapper/                        # DTO ↔ Entity 변환 MapStruct 매퍼
├── repository/                    # JPA/QueryDSL 기반 Repository 인터페이스
│   └── query/                     # 페이지네이션 커스텀 쿼리(QueryDSL)
├── service/                       # 서비스 계층 (비즈니스 로직)
├── storage/                       # 스토리지 추상화 (파일/이미지 등)
│   └── impl/                      # AWS S3 등 실제 스토리지 구현체
├── support/                       # 공용 유틸/도우미/지원 클래스
└───────────resources/             # 스프링 리소스 폴더
            ├── application.yaml   # 공통 설정 파일 (프로필 분기 포함)
            ├── application-dev.yaml   # 개발 환경 설정
            └── application-prod.yaml  # 운영(프로덕션) 설정
```

---

# ▶️ 로컬 실행 방법

운영 서버는 종료되었으므로 로컬에서 `dev` 프로필로 실행합니다. `dev` 프로필은 썸네일을 S3가 아니라 로컬 디스크에 저장하므로 AWS 계정이 필요 없습니다.

### 사전 요구사항

- Java 17
- Docker (PostgreSQL 실행용)
- Naver 검색 API 키, OCR.space API 키 (도서 정보 조회·ISBN 인식 기능에 필요)

### 1. PostgreSQL 실행

```bash
docker run -d --name deokhugam-db -p 5432:5432 \
  -e POSTGRES_DB=deokhugam -e POSTGRES_USER=deokhugam -e POSTGRES_PASSWORD=deokhugam \
  postgres:16
```

테이블은 `dev` 프로필의 `ddl-auto: update` 설정으로 애플리케이션 시작 시 자동 생성됩니다.

### 2. 환경 변수 설정

| 변수 | 설명 |
| --- | --- |
| `DB_URL` | 예: `jdbc:postgresql://localhost:5432/deokhugam` |
| `DB_USERNAME`, `DB_PASSWORD` | 1번에서 정한 계정 |
| `NAVER_CLIENT_ID`, `NAVER_CLIENT_SECRET` | Naver 검색 API 키 |
| `OCR_SPACE_API_KEY` | OCR.space API 키 |
| `APP_UPLOAD_DIR` | (선택) 썸네일 저장 경로, 기본값 `~/deokhugam/uploads` |

키 변수를 아예 비워 두면 서버가 시작되지 않습니다. 실제 키가 없다면 임의의 값을 넣어 두세요. 서버는 실행되고 ISBN 조회·OCR 기능만 실패합니다. 실제 키 값은 저장소에 커밋하지 않습니다.

### 3. 애플리케이션 실행

```bash
./gradlew bootRun --args='--spring.profiles.active=dev'
```

Windows에서는 `./gradlew` 대신 `gradlew.bat`을 사용합니다.

### 4. 확인

| 주소 | 내용 |
| --- | --- |
| `http://localhost:8080` | 웹 화면 (프론트 빌드 결과가 `static`에 포함되어 있음) |
| `http://localhost:8080/swagger-ui/index.html` | API 문서 (Swagger UI) |

대시보드의 인기 도서·인기 리뷰·파워 유저 순위는 별도 [배치 서버](https://github.com/sb5-deokhugam-team8/deokhugam-batch)가 계산하므로, 백엔드만 실행하면 순위가 비어 있을 수 있습니다.

---

# 브랜치 전략

- feature/기능(기능 개발) → develop(병합) → main(배포)
- 초기 세팅을 위해 Entity, Docker 브랜치추가

---

# 협업 방식

- PR, Issue 템플릿을 만들어 공통적으로 사용함
- Projects를 통해 팀원들의 진행 사항 파악
- PR은 단순 오류가 아니면 다른 팀원 1명 이상의 코드리뷰를 받아 Merge
- 노션을 통한 문서화
- 디스코드를 이용한 매일 오전 / 오후 회의

---

# 커밋 컨벤션

| 커밋 유형 | 설명 | 예시 |
| --- | --- | --- |
| **feat** | 새로운 기능 추가 | `feat: 사용자 로그인 기능을 추가했습니다.` |
| **fix** | 버그 수정 | `fix: 암호 확인 오류를 수정했습니다.` |
| **docs** | 문서 수정 | `docs: 리드미 파일에서 설치관련 문서를 수정했습니다.` |
| **style** | 코드 스타일 수정 (기능 변화 없음) | `style: 코드 표준에 따라 코드를 스타일을 수정했습니다.` |
| **refactor** | 코드 리팩토링 (기능 변화 없음) | `refactor: Member Service에서 중복된 코드를 삭제했습니다.` |
| **test** | 테스트 코드 추가 또는 수정 | `test: 사용자 인증 단위 테스트를 추가했습니다.` |
| **chore** | 빌드 업무, 패키지 매니저 설정 등 기타 변경 | `chore: 배포용 빌드 스크립트를 업데이트했습니다.` |
| **perf** | 성능 개선 | `perf: 사용자 조회 쿼리 최적화를 통해 성능을 개선했습니다. 10s => 1s` |
| **ci** | CI 설정 파일 및 스크립트 수정 | `ci: Github Action 구성을 수정했습니다.` |
| **build** | 빌드 시스템 또는 외부 종속성 수정 | `build: JPA dependency를 추가했습니다.` |
| **revert** | 이전 커밋 되돌리기 | `revert: revert "feat: 사용자 로그인 기능을 추가했습니다."` |