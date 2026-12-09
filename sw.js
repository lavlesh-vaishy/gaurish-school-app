const C="gaurish-v28",F=["./","index.html","manifest.json","logo.png","icon-192.png","icon-512.png","sign.png","qrcode.js","seal.png","jsqr.js"];
self.addEventListener("install",e=>{e.waitUntil(caches.open(C).then(c=>c.addAll(F)));self.skipWaiting()});
self.addEventListener("activate",e=>{e.waitUntil(caches.keys().then(k=>Promise.all(k.filter(x=>x!=C).map(x=>caches.delete(x)))));self.clients.claim()});
self.addEventListener("fetch",e=>{const u=e.request.url;if(e.request.method!="GET")return;
 const own=u.startsWith(self.location.origin),sdk=u.startsWith("https://www.gstatic.com/firebasejs/");if(!own&&!sdk)return;
 const fresh=own&&(e.request.mode=="navigate"||/\/(index\.html)?(\?.*)?$/.test(u)||u.includes("gallery.json")||u.endsWith("sw.js"));
 e.respondWith(caches.open(C).then(c=>{
  const net=fetch(e.request).then(r=>{if(r&&(r.ok||r.type=="opaque")&&!r.redirected)c.put(e.request,r.clone());return r});
  if(fresh)return net.catch(()=>c.match(e.request,{ignoreSearch:true}).then(h=>h||c.match("index.html")));
  return c.match(e.request,{ignoreSearch:own}).then(hit=>hit||net)}))});
