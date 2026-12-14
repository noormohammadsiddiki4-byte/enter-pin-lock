import re, json, urllib.request

cred = open('_cred.txt').read().strip()
m = re.match(r'https://([^:]+):([^@]+)@github\.com', cred)
token = m.group(2)
REPO = "AsifMahadi1/enter-pin-lock"
BASE = "https://api.github.com/repos/" + REPO
HDR = {'Authorization': 'token ' + token, 'User-Agent': 'pico'}

def api(path):
    req = urllib.request.Request(BASE + path, headers=HDR)
    r = urllib.request.urlopen(req, timeout=60)
    return json.load(r)

rels = api('/releases?per_page=1')
rel = rels[0]
asset = rel['assets'][0]
print("release:", rel['tag_name'], "| asset:", asset['name'], asset['size'])
req = urllib.request.Request(asset['url'], headers={
    'Authorization': 'token ' + token, 'User-Agent': 'pico',
    'Accept': 'application/octet-stream'})
r = urllib.request.urlopen(req, timeout=180)
data = r.read()
open('ENTER-PIN.apk', 'wb').write(data)
print("downloaded:", len(data), "bytes")
