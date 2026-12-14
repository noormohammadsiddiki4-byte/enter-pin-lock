import re, json, urllib.request

cred = open('_cred.txt').read().strip()
m = re.match(r'https://([^:]+):([^@]+)@github\.com', cred)
token = m.group(2)
HDR = {'Authorization': 'token ' + token, 'User-Agent': 'pico', 'Accept': 'application/vnd.github+json'}

def api(p):
    req = urllib.request.Request('https://api.github.com/repos/AsifMahadi1/enter-pin-lock' + p, headers=HDR)
    return json.load(urllib.request.urlopen(req, timeout=30))

u = api('')
print('login OK, private:', u['private'], 'visibility:', u['visibility'])
