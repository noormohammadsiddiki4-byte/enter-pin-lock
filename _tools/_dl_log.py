import re, json, urllib.request

cred = open('_cred.txt').read().strip()
m = re.match(r'https://([^:]+):([^@]+)@github\.com', cred)
token = m.group(2)
REPO = "AsifMahadi1/enter-pin-lock"
HDR = {'Authorization': 'token ' + token, 'User-Agent': 'pico'}

def api(p):
    req = urllib.request.Request('https://api.github.com/repos/' + REPO + p, headers=HDR)
    return json.load(urllib.request.urlopen(req, timeout=60))

rels = api('/releases?per_page=10')
for r in rels:
    if r['tag_name'].startswith('log-'):
        aid = r['assets'][0]['id']
        print('release', r['tag_name'], 'asset id', aid)
        url = 'https://api.github.com/repos/%s/releases/assets/%d' % (REPO, aid)
        opener = urllib.request.build_opener(urllib.request.HTTPRedirectHandler)
        req = urllib.request.Request(url, headers={
            'Authorization': 'token ' + token, 'User-Agent': 'pico',
            'Accept': 'application/octet-stream'})
        data = opener.open(req, timeout=120).read()
        open('build.log', 'wb').write(data)
        print('downloaded', len(data), 'bytes')
        break
