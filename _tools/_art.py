import re, json, urllib.request, zipfile, io

cred = open('_cred.txt').read().strip()
m = re.match(r'https://([^:]+):([^@]+)@github\.com', cred)
token = m.group(2)
REPO = "AsifMahadi1/enter-pin-lock"
HDR = {'Authorization': 'token ' + token, 'User-Agent': 'pico'}

def api(p):
    req = urllib.request.Request('https://api.github.com/repos/' + REPO + p, headers=HDR)
    return json.load(urllib.request.urlopen(req, timeout=60))

runs = api('/actions/runs?per_page=1')['workflow_runs'][0]
rid = runs['id']
arts = api('/actions/runs/%d/artifacts' % rid)['artifacts']
for a in arts:
    print('ART:', a['name'], a['id'], a['size_in_bytes'])
    if a['name'] == 'build-log':
        url = a['archive_download_url']
        opener = urllib.request.build_opener(urllib.request.HTTPRedirectHandler)
        req = urllib.request.Request(url, headers=HDR)
        data = opener.open(req, timeout=120).read()
        z = zipfile.ZipFile(io.BytesIO(data))
        for n in z.namelist():
            txt = z.read(n).decode('utf-8', 'replace')
            print('=== ', n, ' ===')
            for l in txt.splitlines():
                if re.search(r'(?i)(error|e: |FAILURE|failed|what went wrong|> Task)', l):
                    print(l[:300])
