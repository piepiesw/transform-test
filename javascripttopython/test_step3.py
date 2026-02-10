#!/usr/bin/env python3
"""Verification script for Step 3 - CRUD Routes"""
from app import app

print('Step 3 Verification: CRUD Routes')
print('=' * 50)

routes = {}
for rule in app.url_map.iter_rules():
    if '/api/todos' in str(rule):
        methods = list(rule.methods - {'HEAD', 'OPTIONS'})
        key = str(rule.rule)
        if key not in routes:
            routes[key] = []
        routes[key].extend(methods)

print('CRUD Endpoints:')
for path, methods in sorted(routes.items()):
    print(f'  {path}: {", ".join(sorted(methods))}')

expected = {
    '/api/todos': ['GET', 'POST'],
    '/api/todos/<id>': ['DELETE', 'PATCH']
}

print('\nValidation:')
all_good = True
for path, expected_methods in expected.items():
    actual_methods = sorted(routes.get(path, []))
    expected_sorted = sorted(expected_methods)
    if actual_methods == expected_sorted:
        print(f'  ✓ {path}: {", ".join(actual_methods)}')
    else:
        print(f'  ✗ {path}: Expected {expected_sorted}, got {actual_methods}')
        all_good = False

if all_good:
    print('\n✓ Step 3 verification: SUCCESS - All CRUD routes migrated correctly')
else:
    print('\n✗ Step 3 verification: FAILED')
    exit(1)
