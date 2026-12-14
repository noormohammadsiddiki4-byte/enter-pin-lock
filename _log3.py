import re, json, urllib.request, zipfile, io, time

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
print('run', runs['run_number'], rid, runs['conclusion'])
jobs = api('/actions/runs/%d/jobs' % rid)['jobs']
for j in jobs:
    print('job', j['id'], j['name'], j['conclusion'])
    for s in j.get('steps', []):
        print('   ', s['number'], s['name'], s['conclusion'])
    jid = j['id']

# download the job log via the redirect
url = 'https://api.github.com/repos/%s/actions/jobs/%d/logs' % (REPO, jid)
class NoAuthRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        return urllib.request.Request(newurl, headers={'User-Agent': 'pico'})

opener = urllib.request.build_opener(NoAuthRedirect)
req = urllib.request.Request(url, headers={'Authorization': 'token ' + token, 'User-Agent': 'pico'})
try:
    data = opener.open(req, timeout=120).read()
    open('joblog.zip', 'wb').write(data)
    z = zipfile.ZipFile(io.BytesIO(data))
    txt = ''
    for n in z.namelist():
        txt += z.read(n).decode('utf-8', 'replace')
    open('joblog.txt', 'w').write(txt)
    print('log chars', len(txt))
    for l in txt.splitlines():
        if re.search(r'(?i)(error:|e: |FAILURE:|Execution failed|what went wrong|FAILED|> Task .*FAILED)', l):
            print(l[:300])
except Exception as e:
    print('log download failed:', e)
