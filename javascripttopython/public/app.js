document.addEventListener('DOMContentLoaded', () => {
  loadTodos();
  loadCalendar();
  document.getElementById('taskForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    await addTask();
  });
});

async function loadTodos() {
  const response = await fetch('/api/todos');
  const todos = await response.json();
  renderTodos(todos);
}

async function addTask() {
  const title = document.getElementById('title').value.trim();
  const duration = parseInt(document.getElementById('duration').value);
  const deadline = document.getElementById('deadline').value;
  const priority = document.getElementById('priority').value;

  if (!title) return showMsg('할 일을 입력해주세요', true);
  if (!deadline) return showMsg('마감일을 선택해주세요', true);
  if (new Date(deadline) < new Date(new Date().toLocaleDateString('en-CA', { timeZone: 'Asia/Seoul' }))) 
    return showMsg('마감일이 이미 지났습니다', true);

  const response = await fetch('/api/todos', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ title, duration, deadline, priority })
  });

  if (!response.ok) { const e = await response.json(); return showMsg(e.error || '추가 실패', true); }
  const newTodo = await response.json();
  document.getElementById('taskForm').reset();
  await loadTodos();
  await getTimeSuggestions(newTodo);
}

function showMsg(msg, isError) {
  const rec = document.getElementById('recommendations');
  rec.innerHTML = `<p class="${isError ? 'error' : 'loading'}">${msg}</p>`;
  rec.classList.remove('hidden');
  if (!isError) setTimeout(() => rec.classList.add('hidden'), 2000);
}

async function getTimeSuggestions(todo) {
  const rec = document.getElementById('recommendations');
  rec.innerHTML = '<p class="loading">🧠 AI가 최적의 시간을 분석 중...</p>';
  rec.classList.remove('hidden');

  try {
    const response = await fetch('/api/schedule/suggest', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ duration: todo.duration, priority: todo.priority, deadline: todo.deadline })
    });

    const data = await response.json();
    if (data.error) throw new Error(data.error);

    if (data.suggestions?.length > 0) {
      rec.innerHTML = `<h2>🧠 AI 추천 시간대 (${todo.title})</h2>` +
        data.suggestions.map((s, i) => {
          const start = new Date(s.start);
          const end = new Date(s.end);
          return `<div class="time-slot-card">
            <div><strong>옵션 ${i + 1}</strong><br>
              ${start.toLocaleString('ko-KR', { month: 'short', day: 'numeric', weekday: 'short', hour: '2-digit', minute: '2-digit' })}
              ~ ${end.toLocaleString('ko-KR', { hour: '2-digit', minute: '2-digit' })}
              ${s.reason ? `<br><small style="color:#999">${s.reason}</small>` : ''}
            </div>
            <button onclick="selectSlot('${todo.id}','${s.start}','${s.end}','${todo.title}')">선택</button>
          </div>`;
        }).join('') +
        `<button onclick="document.getElementById('recommendations').classList.add('hidden')" style="margin-top:10px;background:#ccc;color:#333;padding:8px 20px;border:none;border-radius:5px;cursor:pointer">닫기</button>`;
    } else {
      rec.innerHTML = '<p class="error">추천 가능한 시간대가 없습니다.</p>';
    }
  } catch (e) {
    rec.innerHTML = `<p class="error">오류: ${e.message}</p>`;
  }
}

async function selectSlot(todoId, start, end, title) {
  const rec = document.getElementById('recommendations');
  rec.innerHTML = '<p class="loading">📅 Outlook 캘린더에 등록 중...</p>';

  try {
    await fetch('/api/calendar/create', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ subject: title, start, end, body: `Slowpoke To-Do: ${title}` })
    });

    await fetch(`/api/todos/${todoId}`, {
      method: 'PATCH',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ status: 'scheduled', scheduledStart: start, scheduledEnd: end })
    });

    rec.innerHTML = `<p class="loading">✅ "${title}" 이(가) Outlook 캘린더에 등록되었습니다!</p>`;
    setTimeout(() => rec.classList.add('hidden'), 2000);
    await loadTodos();
  } catch (e) {
    rec.innerHTML = `<p class="error">❌ 등록 실패: ${e.message}</p>`;
  }
}

function renderTodos(todos) {
  const taskList = document.getElementById('taskList');
  if (todos.length === 0) {
    taskList.innerHTML = '<p class="loading">할 일이 없습니다</p>';
    return;
  }

  taskList.innerHTML = todos.map(todo => `
    <div class="task-item">
      <div class="task-info">
        <div class="task-title">${todo.title}</div>
        <div class="task-meta">
          <span class="priority-${todo.priority}">${getPriorityLabel(todo.priority)}</span> | 
          ${todo.duration}분 | 마감: ${new Date(todo.deadline).toLocaleString('ko-KR')} |
          ${getStatusLabel(todo.status)}
          ${todo.scheduledStart ? `<br>📅 ${new Date(todo.scheduledStart).toLocaleString('ko-KR')}` : ''}
        </div>
      </div>
      <div class="task-actions">
        ${todo.status === 'pending' ? `<button class="complete-btn" onclick="findTime('${todo.id}')">⏰</button>` : ''}
        <button class="complete-btn" onclick="completeTask('${todo.id}')">✓</button>
        <button class="delete-btn" onclick="deleteTask('${todo.id}')">✕</button>
      </div>
    </div>
  `).join('');
}

async function findTime(id) {
  const todos = await (await fetch('/api/todos')).json();
  const todo = todos.find(t => t.id === id);
  if (todo) await getTimeSuggestions(todo);
}

function setDeadline(days) {
  const d = new Date();
  d.setDate(d.getDate() + days);
  document.getElementById('deadline').value = d.toISOString().split('T')[0];
}

async function loadCalendar() {
  const view = document.getElementById('calendarView');
  view.innerHTML = '<p class="loading">캘린더 불러오는 중...</p>';

  try {
    const today = new Date(new Date().toLocaleString('en-US', { timeZone: 'Asia/Seoul' }));
    const start = today.toISOString().split('T')[0];
    const endD = new Date(today); endD.setDate(endD.getDate() + 7);
    const end = endD.toISOString().split('T')[0];
    const response = await fetch(`/api/calendar/events?startDate=${start}&endDate=${end}`);
    const events = await response.json();

    if (events.error) throw new Error(events.error);

    const filtered = (Array.isArray(events) ? events : [])
      .filter(e => !e.isCanceled && e.status === 'Busy');

    const grouped = {};
    filtered.forEach(e => {
      const day = new Date(e.start).toLocaleDateString('ko-KR', { month: 'short', day: 'numeric', weekday: 'short' });
      if (!grouped[day]) grouped[day] = [];
      grouped[day].push(e);
    });

    if (Object.keys(grouped).length === 0) {
      view.innerHTML = '<p class="loading">이번 주 일정이 없습니다</p>';
      return;
    }

    view.innerHTML = Object.entries(grouped).map(([day, evts]) =>
      `<div class="calendar-day">
        <div class="calendar-day-header">${day}</div>
        ${evts.map(e => {
          const s = new Date(e.start);
          const en = new Date(e.end);
          const fmt = d => d.toLocaleTimeString('ko-KR', { hour: '2-digit', minute: '2-digit' });
          return `<div class="calendar-event">
            <span class="time">${fmt(s)}-${fmt(en)}</span>
            <span>${e.subject}</span>
          </div>`;
        }).join('')}
      </div>`
    ).join('');
  } catch (e) {
    view.innerHTML = `<p class="error">캘린더 로드 실패: ${e.message}</p>`;
  }
}

function getPriorityLabel(p) {
  return { urgent: '🔴 긴급', high: '🟠 높음', normal: '🔵 보통', low: '⚪ 낮음' }[p] || p;
}

function getStatusLabel(s) {
  return { pending: '⏳ 대기중', scheduled: '📅 예약됨', completed: '✅ 완료' }[s] || s;
}

async function deleteTask(id) {
  if (!confirm('삭제하시겠습니까?')) return;
  await fetch(`/api/todos/${id}`, { method: 'DELETE' });
  await loadTodos();
}

async function completeTask(id) {
  await fetch(`/api/todos/${id}`, {
    method: 'PATCH',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ status: 'completed' })
  });
  await loadTodos();
}
