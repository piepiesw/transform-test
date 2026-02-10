#!/usr/bin/env python3
"""Verification script for Step 8 - Application Startup and Logging"""
import os
import sys

print('Step 8 Verification: Application Startup and Logging')
print('=' * 50)

# Check app.py exists
if os.path.exists('app.py'):
    print('✓ app.py exists')
else:
    print('✗ app.py not found')
    sys.exit(1)

# Check required imports
required_imports = [
    'import os',
    'import json',
    'import re',
    'import asyncio',
    'from datetime import datetime, timedelta',
    'from zoneinfo import ZoneInfo',
    'from flask import Flask, request, jsonify',
    'import boto3',
    'from botocore.exceptions import ClientError',
    'from mcp import ClientSession, StdioServerParameters',
    'from mcp.client.stdio import stdio_client'
]

with open('app.py', 'r') as f:
    content = f.read()

print('\nRequired Imports:')
all_imports_found = True
for imp in required_imports:
    if imp in content:
        print(f'  ✓ {imp}')
    else:
        print(f'  ✗ {imp} NOT FOUND')
        all_imports_found = False

# Check startup block
print('\nStartup Block:')
if "if __name__ == '__main__':" in content:
    print("  ✓ Main block exists")
else:
    print("  ✗ Main block missing")
    all_imports_found = False

if 'app.run(host=' in content:
    print("  ✓ app.run() configured")
else:
    print("  ✗ app.run() missing")
    all_imports_found = False

if 'Slowpoke server running' in content:
    print("  ✓ Startup message present")
else:
    print("  ✗ Startup message missing")
    all_imports_found = False

# Check Node.js artifacts removed
print('\nNode.js Artifacts:')
if not os.path.exists('package.json'):
    print('  ✓ package.json removed')
else:
    print('  ✗ package.json still exists')
    all_imports_found = False

if not os.path.exists('package-lock.json'):
    print('  ✓ package-lock.json removed')
else:
    print('  ✗ package-lock.json still exists')
    all_imports_found = False

# Check requirements.txt exists
if os.path.exists('requirements.txt'):
    print('  ✓ requirements.txt exists')
else:
    print('  ✗ requirements.txt missing')
    all_imports_found = False

if all_imports_found:
    print('\n✓ Step 8 verification: SUCCESS - Application startup finalized')
else:
    print('\n✗ Step 8 verification: FAILED')
    sys.exit(1)
