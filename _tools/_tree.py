import re, json, urllib.request

cred = open('_cred.txt').read().strip()
m = re.match(r'https://([^:]+):([^@]+)@github\.com', cred)
token = m.group(2)
REPO = "AsifMahadi1/enter-pin-lock"
HDR = {'Authorization': 'token ' + token, 'User-Agent': 'pico'}

def api(path):
    req = urllib.request.Request('https://api.github.com/repos/' + REPO + path, headers=HDR)
    return json.load(urllib.request.urlopen(req, timeout=60))

def walk(path):
    st = api('/contents/' + urllib.request.quote(path))
    for f in st:
        if f['type'] == 'dir':
            walk(f['path'])
        else:
            print(f['path'])

walk('app/src/main/res')
