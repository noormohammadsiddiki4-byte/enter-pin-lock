import re, json, urllib.request

cred = open('_cred.txt').read().strip()
m = re.match(r'https://([^:]+):([^@]+)@github\.com', cred)
token = m.group(2)
REPO = "AsifMahadi1/enter-pin-lock"
HDR = {'Authorization': 'token ' + token, 'User-Agent': 'pico'}

def api(p):
    req = urllib.request.Request('https://api.github.com/repos/' + REPO + p, headers=HDR)
    return json.load(urllib.request.urlopen(req, timeout=60))

runs = api('/actions/runs?per_page=1')['workflow_runs'][0]
rid = runs['id']
head = runs['head_sha']
print('run', rid, 'sha', head[:8])
checks = api('/commits/%s/check-runs' % head)
for cr in checks.get('check_runs', []):
    print('CHECK:', cr['name'], cr['conclusion'])
    out = cr.get('output') or {}
    if out.get('title'):
        print('  title:', out['title'])
    if out.get('summary'):
        print('  summary:', out['summary'][:1500])
    for a in out.get('annotations', []) or []:
        print('  ANN:', a.get('path'), a.get('start_line'), a.get('message')[:300])
