import re, json, urllib.request, base64

cred = open('_cred.txt').read().strip()
m = re.match(r'https://([^:]+):([^@]+)@github\.com', cred)
token = m.group(2)
REPO = "AsifMahadi1/enter-pin-lock"
HDR = {'Authorization': 'token ' + token, 'User-Agent': 'pico'}

def api(p):
    req = urllib.request.Request('https://api.github.com/repos/' + REPO + p, headers=HDR)
    return json.load(urllib.request.urlopen(req, timeout=60))

r = api('/contents/app/src/main/java/com/noor/wallelock/AppLockService.kt')
data = base64.b64decode(r['content'])
open('remote_AppLockService.kt', 'wb').write(data)
print('remote size', len(data))
print('--- first 20 lines ---')
print('\n'.join(data.decode().splitlines()[:20]))
