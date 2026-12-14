import re, json, urllib.request

cred = open('_cred.txt').read().strip()
m = re.match(r'https://([^:]+):([^@]+)@github\.com', cred)
token = m.group(2)
REPO = "AsifMahadi1/enter-pin-lock"
HDR = {'Authorization': 'token ' + token, 'User-Agent': 'pico', 'Content-Type': 'application/json'}

def api(path, method='GET', body=None):
    data = json.dumps(body).encode() if body is not None else None
    req = urllib.request.Request('https://api.github.com/repos/' + REPO + path,
                                 data=data, method=method, headers=HDR)
    try:
        r = urllib.request.urlopen(req, timeout=60)
        return r.status, json.load(r)
    except Exception as e:
        try:
            return e.code, json.load(e)
        except Exception:
            return getattr(e, 'code', '?'), str(e)

# list the offending folder on GitHub
st, rb = api('/contents/app/src/main/res/drawable')
print('status', st)
if st == 200:
    for f in rb:
        print(' ', f['name'], f['sha'][:8])
        if f['name'].endswith('.bak') or f['name'] == 'ic_launcher.xml':
            st2, rb2 = api('/contents/' + urllib.request.quote(f['path']), 'DELETE',
                           {'message': 'remove stray/old resource', 'sha': f['sha']})
            print('  DELETE ->', st2, rb2.get('commit', {}).get('sha', rb2) if isinstance(rb2, dict) else rb2)
