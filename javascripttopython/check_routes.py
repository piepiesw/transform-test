from app import app

print("All routes with /api/todos:")
for rule in app.url_map.iter_rules():
    if '/api/todos' in str(rule.rule):
        methods = sorted(rule.methods - {'HEAD', 'OPTIONS'})
        print(f"  {rule.rule} : {methods}")
