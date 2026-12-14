import re, json, urllib.request

cred = open('_cred.txt').read().strip()
m = re.match(r'https://([^:]+):([^@]+)@github\.com', cred)
token = m.group(2)
REPO = "AsifMahadi1/enter-pin-lock"
HDR = {'Authorization': 'token ' + token, 'User-Agent': 'pico'}

def api(p):
    req = urllib.request.Request('https://api.github.com/repos/' + REPO + p, headers=HDR)
    return json.load(urllib.request.urlopen(req, timeout=60))

# newest tags overall
tags = api('/tags?per_page=10')
print('tags:', [t['name'] for t in tags])

for t in tags:
    if t['name'].startswith('errlog-'):
        print('found', t['name'])
        r = api('/releases/tags/' + t['name'])
        a = r['assets'][0]
        req = urllib.request.Request(a['url'], headers={
            'Authorization': 'token ' + token, 'User-Agent': 'pico',
            'Accept': 'application/octet-stream'})
        data = urllib.request.urlopen(req, timeout=120).read()
        open('build.log', 'wb').write(data)
        print('log downloaded', len(data))
        break
