import re, json, urllib.request, sys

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
print('run', rid, runs['conclusion'])
jobs = api('/actions/runs/%d/jobs' % rid)['jobs']
for j in jobs:
    print('JOB:', j['name'], j['conclusion'])
    for s in j['steps']:
        if s['conclusion'] not in ('success', 'skipped', None):
            print('  STEP FAIL:', s['name'], '|', s['conclusion'])
