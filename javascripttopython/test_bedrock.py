#!/usr/bin/env python3
"""Test Bedrock integration directly"""
import sys
import os

# Add parent directory to path
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from app import ask_bedrock

try:
    print("Testing Bedrock integration...")
    prompt = "Hello, please respond with just the word 'working' if you can read this."
    response = ask_bedrock(prompt)
    print(f"✅ Bedrock Response: {response[:100]}")
    print("✅ Bedrock integration is working correctly")
except Exception as e:
    print(f"❌ Bedrock Error: {e}")
    import traceback
    traceback.print_exc()
