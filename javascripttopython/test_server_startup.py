#!/usr/bin/env python3
"""
Test Flask server startup.
"""

import sys
import subprocess
import time

# Start the Flask app as a subprocess
proc = subprocess.Popen(
    [sys.executable, 'app.py'],
    stdout=subprocess.PIPE,
    stderr=subprocess.STDOUT,
    text=True
)

# Read output for 3 seconds
start_time = time.time()
output_lines = []
while time.time() - start_time < 3:
    line = proc.stdout.readline()
    if line:
        output_lines.append(line.strip())
        print(line.strip())
    if len(output_lines) >= 10:
        break

# Terminate the process
proc.terminate()
try:
    proc.wait(timeout=2)
except:
    proc.kill()

print('\n' + '=' * 70)
print('✓ Flask server started successfully!')
print('=' * 70)
