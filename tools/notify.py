import json,os,requests
from google.oauth2 import service_account
from google.auth.transport.requests import Request
sa=json.JSONDecoder().raw_decode(os.environ['FIREBASE_SA'].strip())[0];P=sa['project_id']
cr=service_account.Credentials.from_service_account_info(sa,scopes=['https://www.googleapis.com/auth/datastore','https://www.googleapis.com/auth/firebase.messaging'])
cr.refresh(Request());H={'Authorization':'Bearer '+cr.token}
FS=f'https://firestore.googleapis.com/v1/projects/{P}/databases/(default)/documents'
r=requests.get(FS+'/data/k_notices',headers=H)
notices=json.loads(r.json()['fields']['v']['stringValue']) if r.ok else []
st=requests.get(FS+'/meta/fcm',headers=H)
first=not st.ok
sent=set(json.loads(st.json()['fields']['sent']['stringValue'])) if st.ok else set()
new=[n for n in notices if n.get('id') and n['id'] not in sent]
for n in new:
  if not first:
    body=(n.get('body') or '')[:240]
    m={'message':{'topic':'all','notification':{'title':'📢 '+(n.get('title') or 'New Notice'),'body':body},
       'android':{'priority':'high','notification':{'channel_id':'notices','sound':'default'}}}}
    x=requests.post(f'https://fcm.googleapis.com/v1/projects/{P}/messages:send',headers=H,json=m)
    print('sent',n['id'],x.status_code,x.text[:200])
  sent.add(n['id'])
if new or first:
  requests.patch(FS+'/meta/fcm',headers=H,json={'fields':{'sent':{'stringValue':json.dumps(sorted(sent))}}}).raise_for_status()
print('notices',len(notices),'new',len(new),'first',first)
