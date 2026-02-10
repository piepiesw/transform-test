"""
Slowpoke Todo Application - Python Flask Migration
Migrated from Node.js/Express to Python/Flask
"""

import os
import json
import re
import asyncio
from datetime import datetime, timedelta
from zoneinfo import ZoneInfo
from flask import Flask, request, jsonify
import boto3
from botocore.exceptions import ClientError
from mcp import ClientSession, StdioServerParameters
from mcp.client.stdio import stdio_client

# Application configuration
PORT = 3000

# Initialize Flask app with static file serving
app = Flask(__name__, static_folder='public', static_url_path='')

# Todos file path
TODOS_FILE = os.path.join(os.path.dirname(__file__), 'todos.json')

# Initialize todos.json if it doesn't exist
if not os.path.exists(TODOS_FILE):
    with open(TODOS_FILE, 'w') as f:
        json.dump({'todos': []}, f, indent=2)


# Helper functions for file I/O operations
def read_todos():
    """Read todos from the JSON file"""
    with open(TODOS_FILE, 'r', encoding='utf-8') as f:
        data = json.load(f)
    return data


def write_todos(data):
    """Write todos to the JSON file"""
    with open(TODOS_FILE, 'w', encoding='utf-8') as f:
        json.dump(data, f, indent=2, ensure_ascii=False)


# AWS Bedrock Client
bedrock = boto3.client('bedrock-runtime', region_name='us-west-2')


def ask_bedrock(prompt):
    """
    Send a prompt to AWS Bedrock Claude model and return the response text.
    
    Args:
        prompt: The user prompt to send to the model
        
    Returns:
        str: The model's response text
    """
    try:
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
        
        # Parse the response body
        response_body = json.loads(response['body'].read())
        return response_body['content'][0]['text']
        
    except ClientError as e:
        print(f'Bedrock error: {e}')
        raise


# MCP Client for Outlook integration
mcp_client = None
mcp_exit_stack = None


async def get_outlook_client():
    """
    Get or initialize the Outlook MCP client connection.
    Uses stdio transport to connect to the aws-outlook-mcp server.
    
    Returns:
        ClientSession: The active MCP client session
    """
    global mcp_client, mcp_exit_stack
    
    if mcp_client:
        return mcp_client
    
    # Create server parameters
    server_params = StdioServerParameters(
        command='/Users/piepiesw/.toolbox/bin/aws-outlook-mcp',
        args=[]
    )
    
    # Connect using stdio_client context manager
    # We need to store the exit stack to maintain the connection
    from contextlib import AsyncExitStack
    mcp_exit_stack = AsyncExitStack()
    
    stdio_transport = await mcp_exit_stack.enter_async_context(
        stdio_client(server_params)
    )
    
    stdio, write = stdio_transport
    mcp_client = await mcp_exit_stack.enter_async_context(
        ClientSession(stdio, write)
    )
    
    await mcp_client.initialize()
    
    print('✅ Outlook MCP connected')
    return mcp_client


async def call_outlook(tool_name, args):
    """
    Call an Outlook MCP tool with the given arguments.
    
    Args:
        tool_name: Name of the MCP tool to call
        args: Dictionary of arguments for the tool
        
    Returns:
        Parsed JSON result or raw text response
    """
    client = await get_outlook_client()
    
    # Call the tool
    result = await client.call_tool(tool_name, arguments=args)
    
    # Extract text from result
    text = None
    if result.content and len(result.content) > 0:
        text = result.content[0].text
    
    if not text:
        return result
    
    # Try to parse as JSON
    try:
        return json.loads(text)
    except (json.JSONDecodeError, ValueError):
        return text


# Root route - serve index.html
@app.route('/')
def index():
    return app.send_static_file('index.html')


# --- CRUD APIs ---

@app.route('/api/todos', methods=['GET'])
def get_todos():
    """Get all todos"""
    data = read_todos()
    return jsonify(data['todos'])


@app.route('/api/todos', methods=['POST'])
def create_todo():
    """Create a new todo"""
    body = request.json or {}
    title = body.get('title', '')
    duration = body.get('duration')
    deadline = body.get('deadline')
    priority = body.get('priority')
    
    # Validation
    if not title or not title.strip():
        return jsonify({'error': '할 일을 입력해주세요'}), 400
    if not deadline:
        return jsonify({'error': '마감일을 선택해주세요'}), 400
    
    # Read existing data
    data = read_todos()
    
    # Create new todo
    new_todo = {
        'id': str(int(datetime.now().timestamp() * 1000)),
        'title': title.strip(),
        'duration': duration,
        'deadline': deadline,
        'priority': priority,
        'status': 'pending',
        'createdAt': datetime.now().isoformat()
    }
    
    # Add to data and save
    data['todos'].append(new_todo)
    write_todos(data)
    
    return jsonify(new_todo)


@app.route('/api/todos/<id>', methods=['DELETE'])
def delete_todo(id):
    """Delete a todo by id"""
    data = read_todos()
    data['todos'] = [t for t in data['todos'] if t['id'] != id]
    write_todos(data)
    return jsonify({'success': True})


@app.route('/api/todos/<id>', methods=['PATCH'])
def update_todo(id):
    """Update a todo by id"""
    data = read_todos()
    todo = None
    for t in data['todos']:
        if t['id'] == id:
            todo = t
            break
    
    if not todo:
        return jsonify({'error': 'Not found'}), 404
    
    # Update todo with request body
    body = request.json or {}
    todo.update(body)
    
    write_todos(data)
    return jsonify(todo)


# --- Calendar APIs ---

@app.route('/api/calendar/events', methods=['GET'])
def get_calendar_events():
    """
    Get calendar events from Outlook via MCP.
    Query parameters:
        - startDate: Start date (ISO format, defaults to today)
        - endDate: End date (ISO format, defaults to 7 days from now)
    """
    try:
        # Get query parameters with defaults
        start_date = request.args.get('startDate')
        end_date = request.args.get('endDate')
        
        # Default to today if not provided
        if not start_date:
            start_date = datetime.now().date().isoformat()
        
        # Default to 7 days from now if not provided
        if not end_date:
            end_date = (datetime.now() + timedelta(days=7)).date().isoformat()
        
        # Call MCP async function using asyncio.run()
        result = asyncio.run(call_outlook('calendar_view', {
            'start_date': start_date,
            'end_date': end_date
        }))
        
        # Parse result - handle different response formats
        events = []
        if isinstance(result, list):
            events = result
        elif isinstance(result, dict) and result.get('content'):
            # Handle case where result has content structure
            content = result.get('content', [])
            if content and len(content) > 0:
                text = content[0].get('text', '[]')
                events = json.loads(text)
        
        return jsonify(events)
        
    except Exception as e:
        print(f'Calendar events error: {e}')
        return jsonify({'error': str(e)}), 500


@app.route('/api/calendar/create', methods=['POST'])
def create_calendar_event():
    """
    Create a calendar meeting in Outlook via MCP.
    Request body:
        - subject: Meeting subject
        - start: Start time (ISO format)
        - end: End time (ISO format)
        - body: Meeting body/description (optional)
    """
    try:
        body = request.json or {}
        
        # Call MCP async function using asyncio.run()
        result = asyncio.run(call_outlook('calendar_meeting', {
            'operation': 'create',
            'subject': body.get('subject'),
            'start': body.get('start'),
            'end': body.get('end'),
            'body': body.get('body', ''),
            'categories': ['Timeboxing']
        }))
        
        return jsonify(result)
        
    except Exception as e:
        print(f'Calendar create error: {e}')
        return jsonify({'error': str(e)}), 500


# --- Bedrock-powered Time Suggestion API ---

@app.route('/api/schedule/suggest', methods=['POST'])
def suggest_schedule():
    """
    Generate intelligent time slot recommendations using Bedrock AI.
    Analyzes calendar availability and priority to suggest optimal times.
    
    Request body:
        - duration: Task duration in minutes
        - priority: Task priority (urgent/high/normal/low)
        - deadline: Task deadline (ISO format)
        
    Returns:
        JSON with suggestions array containing start, end, and reason for each time slot
    """
    try:
        body = request.json or {}
        duration = body.get('duration')
        priority = body.get('priority')
        deadline = body.get('deadline')
        
        # Validate inputs
        now = datetime.now(ZoneInfo('Asia/Seoul'))
        deadline_date = datetime.fromisoformat(deadline.replace('Z', '+00:00')) if deadline else None
        
        if not deadline_date:
            return jsonify({'error': 'Deadline is required'}), 400
            
        if deadline_date < now:
            return jsonify({'error': 'Deadline is in the past'}), 400
        
        # Fetch calendar events between now and deadline
        events = asyncio.run(call_outlook('calendar_view', {
            'start_date': now.date().isoformat(),
            'end_date': deadline_date.date().isoformat()
        }))
        
        # Filter and summarize busy events
        events_list = events if isinstance(events, list) else []
        busy_events = []
        
        for e in events_list:
            is_canceled = e.get('isCanceled', False)
            status = e.get('status', '')
            if not is_canceled and (status == 'Busy' or status == 'OOF'):
                busy_events.append({
                    'subject': e.get('subject', ''),
                    'start': e.get('start', ''),
                    'end': e.get('end', '')
                })
        
        # Priority labels in Korean
        priority_labels = {
            'urgent': '긴급',
            'high': '높음',
            'normal': '보통',
            'low': '낮음'
        }
        
        # Get current time in KST timezone
        now_kst = datetime.now(ZoneInfo('Asia/Seoul'))
        
        # Build the prompt for Bedrock
        busy_events_text = '\n'.join([
            f"- {e['subject']}: {e['start']} ~ {e['end']}"
            for e in busy_events
        ])
        
        if not busy_events_text:
            busy_events_text = "(일정 없음)"
        
        prompt = f"""당신은 스마트 일정 관리 에이전트입니다. 사용자의 캘린더를 분석하고 최적의 시간대를 추천해주세요.

현재 시각 (KST): {now_kst.strftime('%Y-%m-%d %H:%M:%S')} ({now.isoformat()})
중요: 반드시 현재 시각 이후의 시간만 추천하세요. 현재 시각 이전의 시간은 절대 추천하지 마세요.

## 할 일 정보
- 소요시간: {duration}분
- 우선순위: {priority_labels.get(priority, priority)}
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
        
        # Call Bedrock AI
        print('🧠 Bedrock에 시간 추천 요청 중...')
        response = ask_bedrock(prompt)
        print(f'🧠 Bedrock 응답: {response}')
        
        # Parse JSON from response using regex
        json_match = re.search(r'\[[\s\S]*\]', response)
        if not json_match:
            raise ValueError('Bedrock response parsing failed - no JSON array found')
        
        suggestions = json.loads(json_match.group(0))
        
        return jsonify({'suggestions': suggestions})
        
    except Exception as e:
        import traceback
        error_msg = str(e) if str(e) else repr(e)
        print(f'Suggest error: {error_msg}')
        print(f'Traceback: {traceback.format_exc()}')
        return jsonify({'error': error_msg}), 500


if __name__ == '__main__':
    print(f'Slowpoke server running at http://localhost:{PORT}')
    
    # Note: MCP client initialization is deferred to first request
    # because it requires async context and Flask startup is synchronous.
    # The get_outlook_client() function will be called when calendar/schedule
    # endpoints are accessed, establishing the connection lazily.
    
    try:
        # Optionally attempt to verify MCP is available (without actually connecting)
        # This is informational only - actual connection happens on first use
        print('MCP client will be initialized on first calendar/schedule request')
    except Exception as e:
        print(f'⚠️ Note: {e}')
    
    app.run(host='0.0.0.0', port=PORT, debug=True)
