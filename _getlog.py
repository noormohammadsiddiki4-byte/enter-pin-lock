import re, json, urllib.request, base64

cred = open('_cred.txt').read().strip()
m = re.match(r'https://([^:]+):([^@]+)@github\.com', cred)
token = m.group(2)
REPO = "AsifMahadi1/enter-pin-lock"
HDR = {'Authorization': 'token ' + token, 'User-Agent': 'pico'}

def api(p):
    req = urllib.request.Request('https://api.github.com/repos/' + REPO + p, headers=HDR)
    return json.load(urllib.request.urlopen(req, timeout=60))

commits = api('/commits?per_page=5')
for c in commits:
    print(c['sha'][:8], c['commit']['message'].splitlines()[0])

try:
    r = api('/contents/build.log?ref=' + commits[0]['sha'])
    data = base64.b64decode(r['content'])
    open('build.log', 'wb').write(data)
    print('fetched build.log from', commits[0]['sha'][:8], 'size', len(data))
except Exception as e:
    print('no build.log at HEAD:', e)
