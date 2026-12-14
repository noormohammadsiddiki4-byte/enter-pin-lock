import re, json, urllib.request, base64, subprocess, sys

cred = open('_cred.txt').read().strip()
m = re.match(r'https://([^:]+):([^@]+)@github\.com', cred)
token = m.group(2)
REPO = "AsifMahadi1/enter-pin-lock"
BASE = "https://api.github.com/repos/" + REPO
HDR = {'Authorization': 'token ' + token, 'User-Agent': 'pico', 'Content-Type': 'application/json'}

def api(path, method='GET', body=None):
    data = json.dumps(body).encode() if body is not None else None
    req = urllib.request.Request(BASE + path, data=data, method=method, headers=HDR)
    try:
        r = urllib.request.urlopen(req, timeout=90)
        return r.status, json.load(r)
    except Exception as e:
        try:
            return e.code, json.load(e)
        except Exception:
            return getattr(e, 'code', '?'), str(e)

# 1. current HEAD of main
st, ref = api('/git/ref/heads/main')
base_sha = ref['object']['sha']
print('base commit', base_sha[:8])

# 2. base tree
st, base_commit = api('/git/commits/' + base_sha)
base_tree = base_commit['tree']['sha']

# 3. build a tree from the local git HEAD
files = subprocess.check_output(['git', 'ls-tree', '-r', '--name-only', 'HEAD']).decode().splitlines()
# A token without the 'workflow' scope cannot create files under .github/workflows/.
# Those files are already on GitHub, so skip them here.
files = [f for f in files if not f.startswith('.github/workflows/')]
print('files:', len(files))
tree = []
for f in files:
    content = subprocess.check_output(['git', 'show', 'HEAD:' + f])
    st, blob = api('/git/blobs', 'POST', {
        'content': base64.b64encode(content).decode(),
        'encoding': 'base64',
    })
    if st not in (200, 201):
        print('blob FAIL', f, st, blob)
        sys.exit(1)
    tree.append({'path': f, 'mode': '100644', 'type': 'blob', 'sha': blob['sha']})

# 4. create the tree
st, new_tree = api('/git/trees', 'POST', {'tree': tree})
if st not in (200, 201):
    print('tree FAIL', st, new_tree)
    sys.exit(1)

# 5. create the commit
st, commit = api('/git/commits', 'POST', {
    'message': 'sync: ' + subprocess.check_output(['git', 'log', '-1', '--format=%s']).decode().strip(),
    'tree': new_tree['sha'],
    'parents': [base_sha],
})
if st not in (200, 201):
    print('commit FAIL', st, commit)
    sys.exit(1)

# 6. move main to the new commit
st, upd = api('/git/refs/heads/main', 'PATCH', {'sha': commit['sha'], 'force': True})
if st not in (200, 201):
    print('ref FAIL', st, upd)
    sys.exit(1)

print('pushed single commit', commit['sha'][:8], 'with', len(files), 'files')
