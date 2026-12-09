import json,os,gzip,requests
from google.oauth2 import service_account
from google.auth.transport.requests import Request
sa=json.JSONDecoder().raw_decode(os.environ['FIREBASE_SA'].strip())[0];P=sa['project_id']
cr=service_account.Credentials.from_service_account_info(sa,scopes=['https://www.googleapis.com/auth/datastore']);cr.refresh(Request())
H={'Authorization':'Bearer '+cr.token};B=f'https://firestore.googleapis.com/v1/projects/{P}/databases/(default)/documents'
out={}
cols=requests.post(B+':listCollectionIds',headers=H,json={'pageSize':100}).json().get('collectionIds',[])
for c in cols:
  docs=[];tok=None
  while True:
    r=requests.get(f'{B}/{c}',headers=H,params={'pageSize':300,**({'pageToken':tok} if tok else {})}).json()
    docs+=r.get('documents',[]);tok=r.get('nextPageToken')
    if not tok:break
  out[c]=docs;print(c,len(docs))
gzip.open('backup.json.gz','wt').write(json.dumps(out))
