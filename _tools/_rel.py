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
        print('RELEASE:', r['tag_name'])
        for a in r['assets']:
            print('  asset:', a['name'], a['browser_download_url'])
        break
else:
    print('no log release yet')
