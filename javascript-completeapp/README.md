# 🐚 야돈 할 일 관리 (Slowpoke To-Do)

야돈 테마의 AI 기반 스마트 할 일 관리 웹앱입니다.  
Outlook 캘린더를 분석하여 Amazon Bedrock(Claude 3.5 Sonnet)이 최적의 시간대를 추천합니다.

![Slowpoke](https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/79.png)

## 주요 기능

- 📝 할 일 CRUD (추가/완료/삭제)
- 🧠 AI 시간 추천 — Bedrock가 캘린더 분석 후 3개 시간대 제안 + 추천 이유
- 📅 Outlook 캘린더 연동 — 일정 조회 및 자동 이벤트 생성
- 🎨 야돈 테마 UI (핑크 + 베이지)

## 기술 스택

| 구분 | 기술 |
|------|------|
| Backend | Node.js, Express |
| Frontend | Vanilla JS, HTML, CSS |
| AI | Amazon Bedrock (Claude 3.5 Sonnet) |
| Calendar | Outlook MCP (aws-outlook-mcp) |
| Data | JSON 파일 (todos.json) |

## 시작하기

### 사전 요구사항

- Node.js 18+
- AWS 자격 증명 (Bedrock 접근 권한, us-west-2)
- `aws-outlook-mcp` 바이너리 설치

### 설치 및 실행

```bash
cd ~/Desktop/transform-test
npm install
node server.js
```

브라우저에서 http://localhost:3000 접속

## 프로젝트 구조

```
transform-test/
├── server.js          # Express 서버, MCP/Bedrock 연동
├── todos.json         # 할 일 데이터
├── package.json
├── README.md
└── public/
    ├── index.html     # 메인 페이지
    ├── style.css      # 야돈 테마 스타일
    └── app.js         # 클라이언트 로직
```

## API

| Method | Endpoint | 설명 |
|--------|----------|------|
| GET | /api/todos | 할 일 목록 |
| POST | /api/todos | 할 일 추가 |
| PATCH | /api/todos/:id | 할 일 수정 |
| DELETE | /api/todos/:id | 할 일 삭제 |
| GET | /api/calendar/events | Outlook 일정 조회 |
| POST | /api/calendar/create | Outlook 이벤트 생성 |
| POST | /api/schedule/suggest | AI 시간 추천 |
