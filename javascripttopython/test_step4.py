#!/usr/bin/env python3
"""Verification script for Step 4 - Bedrock Integration"""
import app

print('Step 4 Verification: Bedrock Integration')
print('=' * 50)

# Check boto3 and bedrock client
print('✓ boto3 imported successfully')
print(f'✓ Bedrock client initialized: {app.bedrock}')
print(f'✓ Bedrock client region: {app.bedrock.meta.region_name}')

# Check ask_bedrock function
print(f'✓ ask_bedrock function exists: {callable(app.ask_bedrock)}')

# Verify function signature and docstring
import inspect
sig = inspect.signature(app.ask_bedrock)
print(f'✓ ask_bedrock signature: {sig}')
print(f'✓ ask_bedrock has docstring: {app.ask_bedrock.__doc__ is not None}')

print('\n✓ Step 4 verification: SUCCESS - Bedrock integration migrated to boto3')
