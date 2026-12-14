import re, json, urllib.request, zipfile, io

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
print('run', runs['run_number'], rid)
jobs = api('/actions/runs/%d/jobs' % rid)['jobs']
jid = jobs[0]['id']
for s in jobs[0].get('steps', []):
    print('  step', s['number'], s['name'], s['conclusion'])

url = 'https://api.github.com/repos/%s/actions/jobs/%d/logs' % (REPO, jid)
# follow redirect WITHOUT the auth header (signed URL)
class NoAuthRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        return urllib.request.Request(newurl, headers={'User-Agent': 'pico'})

opener = urllib.request.build_opener(NoAuthRedirect)
req = urllib.request.Request(url, headers={'Authorization': 'token ' + token, 'User-Agent': 'pico'})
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
        print(l[:350])
