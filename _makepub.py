import re, json, urllib.request

cred = open('_cred.txt').read().strip()
m = re.match(r'https://([^:]+):([^@]+)@github\.com', cred)
token = m.group(2)
REPO = "AsifMahadi1/enter-pin-lock"
HDR = {'Authorization': 'token ' + token, 'User-Agent': 'pico', 'Accept': 'application/vnd.github+json'}

def api(p, method='GET', body=None):
    data = json.dumps(body).encode() if body is not None else None
    req = urllib.request.Request('https://api.github.com/repos/' + REPO + p,
                                 data=data, method=method, headers=HDR)
    try:
        r = urllib.request.urlopen(req, timeout=60)
        return r.status, json.load(r)
    except Exception as e:
        try:
            return e.code, json.load(e)
        except Exception:
            return getattr(e, 'code', '?'), str(e)

st, r = api('', 'PATCH', {'private': False})
print('status', st)
print('private now:', r.get('private') if isinstance(r, dict) else r)
print('visibility:', r.get('visibility') if isinstance(r, dict) else '')
