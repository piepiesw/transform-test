import json
import os
import asyncio
from pathlib import Path
from datetime import datetime, timedelta
from flask import Flask, request, jsonify, send_from_directory
from flask_cors import CORS
import boto3
from mcp import ClientSession, StdioServerParameters
from mcp.client.stdio import stdio_client

app = Flask(__name__, static_folder='public')
CORS(app)

PORT = 3000
TODOS_FILE = Path(__file__).parent / 'todos.json'

# Initialize todos file
if not TODOS_FILE.exists():
    TODOS_FILE.write_text(json.dumps({'todos': []}, indent=2))

# Outlook MCP Client
mcp_session = None

async def get_outlook_client():
    """Initialize and return Outlook MCP client"""
    global mcp_session
    if mcp_session:
        return mcp_session
    
    server_params = StdioServerParameters(
        command='/Users/piepiesw/.toolbox/bin/aws-outlook-mcp',
        args=[]
    )
    
    stdio_transport = await stdio_client(server_params)
    stdio, write = stdio_transport
    
    async with ClientSession(stdio, write) as session:
        await session.initialize()
        mcp_session = session
        print('✅ Outlook MCP connected')
        return session

async def call_outlook(tool_name, args):
    """Call Outlook MCP tool"""
    session = await get_outlook_client()
    result = await session.call_tool(tool_name, arguments=args)
    
    if result.content and len(result.content) > 0:
        text = result.content[0].text
        try:
            return json.loads(text)
        except json.JSONDecodeError:
            return text
    return result

# Bedrock Client
bedrock = boto3.client('bedrock-runtime', region_name='us-west-2')

def ask_bedrock(prompt):
    """Call AWS Bedrock Claude model"""
    response = bedrock.invoke_model(
        modelId='anthropic.claude-3-5-sonnet-20241022-v2:0',
        contentType='application/json',
        accept='application/json',
        body=json.dumps({
            'anthropic_version': 'bedrock-2023-05-31',
            'max_tokens': 1024,
            'messages': [{'role': 'user', 'content': prompt}]
        })
    )
    
    response_body = json.loads(response['body'].read())
    return response_body['content'][0]['text']

# Serve static files
@app.route('/')
def index():
    return send_from_directory('public', 'index.html')

@app.route('/<path:path>')
def static_files(path):
    return send_from_directory('public', path)

# --- CRUD APIs ---
@app.route('/api/todos', methods=['GET'])
def get_todos():
    data = json.loads(TODOS_FILE.read_text())
    return jsonify(data['todos'])

@app.route('/api/todos', methods=['POST'])
def create_todo():
    data = request.json
    title = data.get('title', '').strip()
    duration = data.get('duration')
    deadline = data.get('deadline')
    priority = data.get('priority')
    
    if not title:
        return jsonify({'error': '할 일을 입력해주세요'}), 400
    if not deadline:
        return jsonify({'error': '마감일을 선택해주세요'}), 400
    
    todos_data = json.loads(TODOS_FILE.read_text())
    new_todo = {
        'id': str(int(datetime.now().timestamp() * 1000)),
        'title': title,
        'duration': duration,
        'deadline': deadline,
        'priority': priority,
        'status': 'pending',
        'createdAt': datetime.now().isoformat()
    }
    
    todos_data['todos'].append(new_todo)
    TODOS_FILE.write_text(json.dumps(todos_data, indent=2))
    return jsonify(new_todo)

@app.route('/api/todos/<todo_id>', methods=['DELETE'])
def delete_todo(todo_id):
    todos_data = json.loads(TODOS_FILE.read_text())
    todos_data['todos'] = [t for t in todos_data['todos'] if t['id'] != todo_id]
    TODOS_FILE.write_text(json.dumps(todos_data, indent=2))
    return jsonify({'success': True})

@app.route('/api/todos/<todo_id>', methods=['PATCH'])
def update_todo(todo_id):
    todos_data = json.loads(TODOS_FILE.read_text())
    todo = next((t for t in todos_data['todos'] if t['id'] == todo_id), None)
    
    if not todo:
        return jsonify({'error': 'Not found'}), 404
    
    todo.update(request.json)
    TODOS_FILE.write_text(json.dumps(todos_data, indent=2))
    return jsonify(todo)

# --- Calendar APIs ---
@app.route('/api/calendar/events', methods=['GET'])
def get_calendar_events():
    try:
        start = request.args.get('startDate', datetime.now().date().isoformat())
        end = request.args.get('endDate', (datetime.now() + timedelta(days=7)).date().isoformat())
        
        loop = asyncio.new_event_loop()
        asyncio.set_event_loop(loop)
        result = loop.run_until_complete(
            call_outlook('calendar_view', {'start_date': start, 'end_date': end})
        )
        loop.close()
        
        if isinstance(result, list):
            events = result
        elif isinstance(result, dict) and result.get('content'):
            events = json.loads(result['content'][0]['text'])
        else:
            events = []
        
        return jsonify(events)
    except Exception as e:
        return jsonify({'error': str(e)}), 500

@app.route('/api/calendar/create', methods=['POST'])
def create_calendar_event():
    try:
        data = request.json
        loop = asyncio.new_event_loop()
        asyncio.set_event_loop(loop)
        result = loop.run_until_complete(
            call_outlook('calendar_meeting', {
                'operation': 'create',
                'subject': data['subject'],
                'start': data['start'],
                'end': data['end'],
                'body': data.get('body', ''),
                'categories': ['Timeboxing']
            })
        )
        loop.close()
        return jsonify(result)
    except Exception as e:
        return jsonify({'error': str(e)}), 500

# --- Bedrock-powered Time Suggestion API ---
@app.route('/api/schedule/suggest', methods=['POST'])
def suggest_schedule():
    try:
        data = request.json
        duration = data['duration']
        priority = data['priority']
        deadline = data['deadline']
        
        now = datetime.now()
        deadline_date = datetime.fromisoformat(deadline.replace('Z', '+00:00'))
        
        if deadline_date < now:
            return jsonify({'error': 'Deadline is in the past'}), 400
        
        # Fetch calendar events
        loop = asyncio.new_event_loop()
        asyncio.set_event_loop(loop)
        events = loop.run_until_complete(
            call_outlook('calendar_view', {
                'start_date': now.date().isoformat(),
                'end_date': deadline_date.date().isoformat()
            })
        )
        loop.close()
        
        # Summarize events for the prompt
        busy_events = [
            {
                'subject': e['subject'],
                'start': e['start'],
                'end': e['end']
            }
            for e in (events if isinstance(events, list) else [])
            if not e.get('isCanceled') and e.get('status') in ['Busy', 'OOF']
        ]
        
        priority_labels = {
            'urgent': '긴급',
            'high': '높음',
            'normal': '보통',
            'low': '낮음'
        }
        
        busy_events_text = '\n'.join(
            f"- {e['subject']}: {e['start']} ~ {e['end']}" for e in busy_events
        )
        
        prompt = f"""당신은 스마트 일정 관리 에이전트입니다. 사용자의 캘린더를 분석하고 최적의 시간대를 추천해주세요.

현재 시각 (KST): {now.strftime('%Y-%m-%d %H:%M:%S')} ({now.isoformat()})
중요: 반드시 현재 시각 이후의 시간만 추천하세요. 현재 시각 이전의 시간은 절대 추천하지 마세요.

## 할 일 정보
- 소요시간: {duration}분
- 우선순위: {priority_labels[priority]}
- 마감일: {deadline}

## 현재 캘린더 (Busy 일정)
{busy_events_text}

## 규칙
- 업무시간: 09:00~18:00 (주말 제외)
- 기존 Busy 일정과 겹치지 않아야 함
- 점심시간(11:30~13:00) 직후는 피하는 것이 좋음
- 긴급/높음 우선순위는 가능한 빠른 시간 추천
- 보통/낮음 우선순위는 집중하기 좋은 오전 시간대 추천

## 응답 형식
반드시 아래 JSON 형식으로만 응답하세요. 다른 텍스트 없이 JSON만 출력하세요.
[
  {{"start": "ISO시간", "end": "ISO시간", "reason": "추천 이유 (한국어, 20자 이내)"}},
  {{"start": "ISO시간", "end": "ISO시간", "reason": "추천 이유"}},
  {{"start": "ISO시간", "end": "ISO시간", "reason": "추천 이유"}}
]

시간대는 +09:00 (KST) 기준으로 작성하세요. 정확히 3개를 추천하세요."""
        
        print('🧠 Bedrock에 시간 추천 요청 중...')
        response = ask_bedrock(prompt)
        print('🧠 Bedrock 응답:', response)
        
        # Parse JSON from response
        import re
        json_match = re.search(r'\[[\s\S]*\]', response)
        if not json_match:
            raise ValueError('Bedrock response parsing failed')
        
        suggestions = json.loads(json_match.group(0))
        return jsonify({'suggestions': suggestions})
    
    except Exception as e:
        print('Suggest error:', str(e))
        return jsonify({'error': str(e)}), 500

if __name__ == '__main__':
    print(f'Slowpoke server running at http://localhost:{PORT}')
    
    # Try to initialize Outlook client
    try:
        loop = asyncio.new_event_loop()
        asyncio.set_event_loop(loop)
        loop.run_until_complete(get_outlook_client())
        loop.close()
    except Exception as e:
        print(f'⚠️ Outlook MCP connection failed: {str(e)}')
    
    app.run(host='0.0.0.0', port=PORT, debug=True)
