const express = require('express');
const fs = require('fs');
const path = require('path');
const { Client } = require('@modelcontextprotocol/sdk/client/index.js');
const { StdioClientTransport } = require('@modelcontextprotocol/sdk/client/stdio.js');
const { BedrockRuntimeClient, InvokeModelCommand } = require('@aws-sdk/client-bedrock-runtime');

const app = express();
const PORT = 3000;

app.use(express.json());
app.use(express.static('public'));

const TODOS_FILE = path.join(__dirname, 'todos.json');

if (!fs.existsSync(TODOS_FILE)) {
  fs.writeFileSync(TODOS_FILE, JSON.stringify({ todos: [] }, null, 2));
}

// Outlook MCP Client
let mcpClient = null;

async function getOutlookClient() {
  if (mcpClient) return mcpClient;
  const transport = new StdioClientTransport({
    command: '/Users/piepiesw/.toolbox/bin/aws-outlook-mcp',
    args: []
  });
  mcpClient = new Client({ name: 'slowpoke-todo', version: '1.0.0' }, { capabilities: {} });
  await mcpClient.connect(transport);
  console.log('✅ Outlook MCP connected');
  return mcpClient;
}

async function callOutlook(toolName, args) {
  const client = await getOutlookClient();
  const result = await client.callTool({ name: toolName, arguments: args });
  const text = result.content?.[0]?.text;
  if (!text) return result;
  try { return JSON.parse(text); } catch { return text; }
}

// Bedrock Client
const bedrock = new BedrockRuntimeClient({ region: 'us-west-2' });

async function askBedrock(prompt) {
  const command = new InvokeModelCommand({
    modelId: 'anthropic.claude-3-5-sonnet-20241022-v2:0',
    contentType: 'application/json',
    accept: 'application/json',
    body: JSON.stringify({
      anthropic_version: 'bedrock-2023-05-31',
      max_tokens: 1024,
      messages: [{ role: 'user', content: prompt }]
    })
  });
  const response = await bedrock.send(command);
  const body = JSON.parse(new TextDecoder().decode(response.body));
  return body.content[0].text;
}

// --- CRUD APIs ---
app.get('/api/todos', (req, res) => {
  const data = JSON.parse(fs.readFileSync(TODOS_FILE, 'utf8'));
  res.json(data.todos);
});

app.post('/api/todos', (req, res) => {
  const { title, duration, deadline, priority } = req.body;
  if (!title?.trim()) return res.status(400).json({ error: '할 일을 입력해주세요' });
  if (!deadline) return res.status(400).json({ error: '마감일을 선택해주세요' });
  const data = JSON.parse(fs.readFileSync(TODOS_FILE, 'utf8'));
  const newTodo = { id: Date.now().toString(), title: title.trim(), duration, deadline, priority, status: 'pending', createdAt: new Date().toISOString() };
  data.todos.push(newTodo);
  fs.writeFileSync(TODOS_FILE, JSON.stringify(data, null, 2));
  res.json(newTodo);
});

app.delete('/api/todos/:id', (req, res) => {
  const data = JSON.parse(fs.readFileSync(TODOS_FILE, 'utf8'));
  data.todos = data.todos.filter(t => t.id !== req.params.id);
  fs.writeFileSync(TODOS_FILE, JSON.stringify(data, null, 2));
  res.json({ success: true });
});

app.patch('/api/todos/:id', (req, res) => {
  const data = JSON.parse(fs.readFileSync(TODOS_FILE, 'utf8'));
  const todo = data.todos.find(t => t.id === req.params.id);
  if (!todo) return res.status(404).json({ error: 'Not found' });
  Object.assign(todo, req.body);
  fs.writeFileSync(TODOS_FILE, JSON.stringify(data, null, 2));
  res.json(todo);
});

// --- Calendar APIs ---
app.get('/api/calendar/events', async (req, res) => {
  try {
    const start = req.query.startDate || new Date().toISOString().split('T')[0];
    const end = req.query.endDate || new Date(Date.now() + 7 * 86400000).toISOString().split('T')[0];
    const result = await callOutlook('calendar_view', { start_date: start, end_date: end });
    const events = Array.isArray(result) ? result :
      (result?.content?.[0]?.text ? JSON.parse(result.content[0].text) : []);
    res.json(events);
  } catch (e) {
    res.status(500).json({ error: e.message });
  }
});

app.post('/api/calendar/create', async (req, res) => {
  try {
    const result = await callOutlook('calendar_meeting', {
      operation: 'create',
      subject: req.body.subject,
      start: req.body.start,
      end: req.body.end,
      body: req.body.body || '',
      categories: ['Timeboxing']
    });
    res.json(result);
  } catch (e) {
    res.status(500).json({ error: e.message });
  }
});

// --- Bedrock-powered Time Suggestion API ---
app.post('/api/schedule/suggest', async (req, res) => {
  try {
    const { duration, priority, deadline } = req.body;
    const now = new Date();
    const deadlineDate = new Date(deadline);
    if (deadlineDate < now) return res.status(400).json({ error: 'Deadline is in the past' });

    // Fetch calendar events
    const events = await callOutlook('calendar_view', {
      start_date: now.toISOString().split('T')[0],
      end_date: deadlineDate.toISOString().split('T')[0]
    });

    // Summarize events for the prompt
    const busyEvents = (Array.isArray(events) ? events : [])
      .filter(e => !e.isCanceled && (e.status === 'Busy' || e.status === 'OOF'))
      .map(e => ({
        subject: e.subject,
        start: e.start,
        end: e.end
      }));

    const priorityLabels = { urgent: '긴급', high: '높음', normal: '보통', low: '낮음' };

    const prompt = `당신은 스마트 일정 관리 에이전트입니다. 사용자의 캘린더를 분석하고 최적의 시간대를 추천해주세요.

현재 시각 (KST): ${now.toLocaleString('ko-KR', { timeZone: 'Asia/Seoul' })} (${now.toISOString()})
중요: 반드시 현재 시각 이후의 시간만 추천하세요. 현재 시각 이전의 시간은 절대 추천하지 마세요.

## 할 일 정보
- 소요시간: ${duration}분
- 우선순위: ${priorityLabels[priority]}
- 마감일: ${deadline}

## 현재 캘린더 (Busy 일정)
${busyEvents.map(e => `- ${e.subject}: ${e.start} ~ ${e.end}`).join('\n')}

## 규칙
- 업무시간: 09:00~18:00 (주말 제외)
- 기존 Busy 일정과 겹치지 않아야 함
- 점심시간(11:30~13:00) 직후는 피하는 것이 좋음
- 긴급/높음 우선순위는 가능한 빠른 시간 추천
- 보통/낮음 우선순위는 집중하기 좋은 오전 시간대 추천

## 응답 형식
반드시 아래 JSON 형식으로만 응답하세요. 다른 텍스트 없이 JSON만 출력하세요.
[
  {"start": "ISO시간", "end": "ISO시간", "reason": "추천 이유 (한국어, 20자 이내)"},
  {"start": "ISO시간", "end": "ISO시간", "reason": "추천 이유"},
  {"start": "ISO시간", "end": "ISO시간", "reason": "추천 이유"}
]

시간대는 +09:00 (KST) 기준으로 작성하세요. 정확히 3개를 추천하세요.`;

    console.log('🧠 Bedrock에 시간 추천 요청 중...');
    const response = await askBedrock(prompt);
    console.log('🧠 Bedrock 응답:', response);

    // Parse JSON from response
    const jsonMatch = response.match(/\[[\s\S]*\]/);
    if (!jsonMatch) throw new Error('Bedrock response parsing failed');

    const suggestions = JSON.parse(jsonMatch[0]);
    res.json({ suggestions });
  } catch (e) {
    console.error('Suggest error:', e.message);
    res.status(500).json({ error: e.message });
  }
});

app.listen(PORT, async () => {
  console.log(`Slowpoke server running at http://localhost:${PORT}`);
  try {
    await getOutlookClient();
  } catch (e) {
    console.error('⚠️ Outlook MCP connection failed:', e.message);
  }
});
