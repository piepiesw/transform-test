#!/usr/bin/env python3
"""
Temporary test script to run app on port 3002
"""
import sys
import os

# Read app.py and replace PORT
with open('app.py', 'r') as f:
    code = f.read()

# Replace PORT = 3000 with PORT = 3002
code = code.replace('PORT = 3000', 'PORT = 3002')

# Execute the modified code
exec(code)
