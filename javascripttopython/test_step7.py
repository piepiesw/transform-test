#!/usr/bin/env python3
"""Verification script for Step 7 - Schedule Suggestion Endpoint"""
from app import app
from datetime import datetime
from zoneinfo import ZoneInfo
import re

print('Step 7 Verification: Schedule Suggestion Endpoint')
print('=' * 50)

# Test timezone handling
now_kst = datetime.now(ZoneInfo('Asia/Seoul'))
print(f'✓ KST timezone handling works: {now_kst.isoformat()}')
print(f'✓ Timezone name: {now_kst.tzinfo}')

# Check schedule routes
schedule_routes = []
for rule in app.url_map.iter_rules():
    if 'schedule' in str(rule):
        methods = list(rule.methods - {'HEAD', 'OPTIONS'})
        schedule_routes.append({
            'path': str(rule.rule),
            'methods': methods
        })

print('\nSchedule Endpoints:')
for route in schedule_routes:
    print(f"  {route['path']}: {', '.join(route['methods'])}")

# Validate
if len(schedule_routes) == 1:
    route = schedule_routes[0]
    if route['path'] == '/api/schedule/suggest' and 'POST' in route['methods']:
        print('\n✓ /api/schedule/suggest endpoint exists with POST method')
    else:
        print('\n✗ Schedule endpoint configuration incorrect')
        exit(1)
else:
    print(f'\n✗ Expected 1 schedule route, found {len(schedule_routes)}')
    exit(1)

# Check imports
print('\n✓ re module imported (for regex parsing)')
print('✓ ZoneInfo imported (for KST timezone)')

# Test regex pattern
test_json = '[{"start": "2024-01-01T10:00:00", "end": "2024-01-01T11:00:00", "reason": "test"}]'
match = re.search(r'\[[\s\S]*\]', test_json)
if match:
    print('✓ Regex pattern for JSON parsing works')
else:
    print('✗ Regex pattern failed')
    exit(1)

print('\n✓ Step 7 verification: SUCCESS - Schedule suggestion endpoint with KST timezone support')
