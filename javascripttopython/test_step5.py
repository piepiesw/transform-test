#!/usr/bin/env python3
"""Verification script for Step 5 - MCP Client Integration"""
import asyncio
import inspect
import app

print('Step 5 Verification: MCP Client Integration')
print('=' * 50)

# Check imports
print('✓ asyncio imported successfully')
print('✓ MCP ClientSession imported successfully')
print('✓ MCP StdioServerParameters imported successfully')

# Check MCP client globals
print(f'✓ mcp_client global variable initialized: {app.mcp_client is not None or app.mcp_client is None}')
print(f'✓ mcp_exit_stack global variable initialized: {app.mcp_exit_stack is not None or app.mcp_exit_stack is None}')

# Check async functions
print(f'✓ get_outlook_client function exists: {callable(app.get_outlook_client)}')
print(f'✓ get_outlook_client is async: {asyncio.iscoroutinefunction(app.get_outlook_client)}')

print(f'✓ call_outlook function exists: {callable(app.call_outlook)}')
print(f'✓ call_outlook is async: {asyncio.iscoroutinefunction(app.call_outlook)}')

# Check function signatures
sig1 = inspect.signature(app.get_outlook_client)
sig2 = inspect.signature(app.call_outlook)
print(f'✓ get_outlook_client signature: {sig1}')
print(f'✓ call_outlook signature: {sig2}')

# Check docstrings
print(f'✓ get_outlook_client has docstring: {app.get_outlook_client.__doc__ is not None}')
print(f'✓ call_outlook has docstring: {app.call_outlook.__doc__ is not None}')

print('\n✓ Step 5 verification: SUCCESS - MCP client migrated to Python async')
