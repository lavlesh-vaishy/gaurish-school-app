const C="gaurish-v19",F=["./","index.html","manifest.json","logo.png","icon-192.png","icon-512.png"];
self.addEventListener("install",e=>{e.waitUntil(caches.open(C).then(c=>c.addAll(F)));self.skipWaiting()});
self.addEventListener("activate",e=>{e.waitUntil(caches.keys().then(k=>Promise.all(k.filter(x=>x!=C).map(x=>caches.delete(x)))));self.clients.claim()});
self.addEventListener("fetch",e=>{const u=e.request.url;if(e.request.method!="GET")return;
 const own=u.startsWith(self.location.origin),sdk=u.startsWith("https://www.gstatic.com/firebasejs/");if(!own&&!sdk)return;if(/\/videos\//.test(u)||e.request.headers.has("range"))return;
 e.respondWith(caches.open(C).then(c=>c.match(e.request,{ignoreSearch:own}).then(hit=>{
  const net=fetch(e.request).then(r=>{if(r&&(r.ok||r.type=="opaque"))c.put(e.request,r.clone());return r}).catch(()=>hit);
  if(hit){e.waitUntil(net);return hit}return net})))});
