from datetime import datetime

now = datetime.now()
deadline_str = '2026-02-15T18:00:00+09:00'
deadline_date = datetime.fromisoformat(deadline_str.replace('Z', '+00:00'))
print('now:', now, '(timezone:', now.tzinfo, ')')
print('deadline:', deadline_date, '(timezone:', deadline_date.tzinfo, ')')
try:
    result = deadline_date < now
    print('Comparison succeeded:', result)
except Exception as e:
    print('Comparison failed:', e)
