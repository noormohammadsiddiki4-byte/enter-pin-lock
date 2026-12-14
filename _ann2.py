import re, json, urllib.request

cred = open('_cred.txt').read().strip()
m = re.match(r'https://([^:]+):([^@]+)@github\.com', cred)
token = m.group(2)
REPO = "AsifMahadi1/enter-pin-lock"
HDR = {'Authorization': 'token ' + token, 'User-Agent': 'pico', 'Accept': 'application/vnd.github+json'}

def api(p):
    req = urllib.request.Request('https://api.github.com/repos/' + REPO + p, headers=HDR)
    return json.load(urllib.request.urlopen(req, timeout=60))

runs = api('/actions/runs?per_page=1')['workflow_runs'][0]
rid = runs['id']
head = runs['head_sha']
print('run', runs['run_number'], 'head', head[:8])

# check runs for this sha
checks = api('/commits/%s/check-runs' % head)
for c in checks.get('check_runs', []):
    print('check:', c['name'], c['conclusion'])
    for o in c.get('output', {}).get('annotations', []):
        print('   annotation:', o)

# also try the check-suites annotations endpoint
for c in checks.get('check_runs', []):
    try:
        anns = api('/check-runs/%d/annotations' % c['id'])
        for a in anns:
            print('ANN:', a.get('title'), '|', a.get('message'), '|', a.get('annotation_level'))
    except Exception as e:
        print('ann err', e)
