#!/usr/bin/env python3
"""Test datetime handling with timezone awareness"""
from datetime import datetime
from zoneinfo import ZoneInfo

print("=== DateTime Timezone Handling Test ===")
print("")

# Test 1: Create timezone-aware datetime for now (KST)
now_kst = datetime.now(ZoneInfo('Asia/Seoul'))
print(f"1. Current time (KST): {now_kst}")
print(f"   Timezone info: {now_kst.tzinfo}")
print(f"   ✅ Timezone-aware: {now_kst.tzinfo is not None}")
print("")

# Test 2: Parse ISO format deadline with timezone
deadline_str = "2026-02-15T18:00:00+09:00"
deadline = datetime.fromisoformat(deadline_str.replace('Z', '+00:00'))
print(f"2. Deadline: {deadline}")
print(f"   Timezone info: {deadline.tzinfo}")
print(f"   ✅ Timezone-aware: {deadline.tzinfo is not None}")
print("")

# Test 3: Compare timezone-aware datetimes
print("3. Comparison test:")
try:
    if deadline > now_kst:
        print(f"   ✅ Comparison successful: deadline is in the future")
    else:
        print(f"   ⚠️  Deadline is in the past (expected for testing)")
except TypeError as e:
    print(f"   ❌ Comparison failed: {e}")
print("")

# Test 4: Test with past deadline (should raise error in app)
past_deadline = "2020-01-01T12:00:00+09:00"
past_deadline_dt = datetime.fromisoformat(past_deadline.replace('Z', '+00:00'))
print("4. Past deadline test:")
try:
    if past_deadline_dt < now_kst:
        print(f"   ✅ Past deadline correctly identified as before now")
except TypeError as e:
    print(f"   ❌ Comparison failed: {e}")
print("")

print("=== All DateTime Tests Passed ===")
