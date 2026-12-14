import re, json, urllib.request, time

cred = open('_cred.txt').read().strip()
m = re.match(r'https://([^:]+):([^@]+)@github\.com', cred)
token = m.group(2)
REPO = "AsifMahadi1/enter-pin-lock"
BASE = "https://api.github.com/repos/" + REPO
HDR = {'Authorization': 'token ' + token, 'User-Agent': 'pico'}

def api(path):
    req = urllib.request.Request(BASE + path, headers=HDR)
    try:
        r = urllib.request.urlopen(req, timeout=60)
        return r.status, json.load(r)
    except Exception as e:
        try:
            return e.code, json.load(e)
        except Exception:
            return getattr(e, 'code', '?'), str(e)

for attempt in range(30):
    s, runs = api('/actions/runs?per_page=5')
    if s == 200 and runs.get('workflow_runs'):
        for run in runs['workflow_runs']:
            print("RUN:", run['status'], "|", run['conclusion'], "|", run['html_url'])
        break
    else:
        print("waiting...", s, runs if s != 200 else "no runs")
    time.sleep(15)
