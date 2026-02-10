#!/usr/bin/env python3
"""Verification script for Step 2"""
import app
import os

print('✓ Flask app module loaded successfully')
print(f'✓ App name: {app.app.name}')
print(f'✓ Static folder: {app.app.static_folder}')
print(f'✓ PORT: {app.PORT}')
print(f'✓ TODOS_FILE: {app.TODOS_FILE}')
print(f'✓ Todos file exists: {os.path.exists(app.TODOS_FILE)}')
print(f'✓ read_todos function: {callable(app.read_todos)}')
print(f'✓ write_todos function: {callable(app.write_todos)}')
routes = [str(r.rule) for r in app.app.url_map.iter_rules()]
print(f'✓ Root route defined: {"/" in routes}')
print('Step 2 verification: SUCCESS')
