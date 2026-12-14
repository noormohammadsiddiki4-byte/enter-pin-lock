import re, json, urllib.request

cred = open('_cred.txt').read().strip()
m = re.match(r'https://([^:]+):([^@]+)@github\.com', cred)
token = m.group(2)
REPO = "AsifMahadi1/enter-pin-lock"
HDR = {'Authorization': 'token ' + token, 'User-Agent': 'pico'}

def api(p):
    req = urllib.request.Request('https://api.github.com/repos/' + REPO + p, headers=HDR)
    return json.load(urllib.request.urlopen(req, timeout=60))

r = api('/releases/tags/build-616')
a = [x for x in r['assets'] if x['name'].endswith('.apk')][0]
print('asset', a['name'], a['size'])
req = urllib.request.Request(a['url'], headers={
    'Authorization': 'token ' + token, 'User-Agent': 'pico',
    'Accept': 'application/octet-stream'})
data = urllib.request.urlopen(req, timeout=180).read()
open('HUSH-v8.apk', 'wb').write(data)
print('downloaded', len(data), 'bytes')
