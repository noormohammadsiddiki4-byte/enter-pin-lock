import re, json, urllib.request

cred = open('_cred.txt').read().strip()
m = re.match(r'https://([^:]+):([^@]+)@github\.com', cred)
token = m.group(2)
HDR = {'Authorization': 'token ' + token, 'User-Agent': 'pico'}

def api(p):
    req = urllib.request.Request('https://api.github.com/repos/AsifMahadi1/enter-pin-lock' + p, headers=HDR)
    return json.load(urllib.request.urlopen(req, timeout=60))

r = api('/actions/runs?per_page=1')['workflow_runs'][0]
print('run', r['run_number'], r['id'])
jobs = api('/actions/runs/%d/jobs' % r['id'])['jobs']
print('jobs:', len(jobs))
for j in jobs:
    print(' job:', j['name'], j['conclusion'])
    for s in j['steps']:
        print('   step:', s['number'], s['name'], '->', s['conclusion'])
