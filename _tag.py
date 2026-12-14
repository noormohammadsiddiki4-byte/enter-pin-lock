import re, json, urllib.request

cred = open('_cred.txt').read().strip()
m = re.match(r'https://([^:]+):([^@]+)@github\.com', cred)
token = m.group(2)
REPO = "AsifMahadi1/enter-pin-lock"
HDR = {'Authorization': 'token ' + token, 'User-Agent': 'pico'}

def api(p):
    req = urllib.request.Request('https://api.github.com/repos/' + REPO + p, headers=HDR)
    return json.load(urllib.request.urlopen(req, timeout=60))

for tag in ['build-616', 'build-615', 'build-614', 'build-613']:
    try:
        r = api('/releases/tags/' + tag)
        print(tag, '->', [(a['name'], a['size']) for a in r['assets']])
    except Exception as e:
        print(tag, '-> ERR', e)
