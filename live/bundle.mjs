import {readFileSync,writeFileSync,readdirSync} from "node:fs";
import {join,extname} from "node:path";
const dir=readFileSync("live/.output","utf8");
const payload={};
const types={".css":"text/css",".js":"text/javascript",".html":"text/html",".txt":"text/plain",".svg":"image/svg+xml",".png":"image/png"};
for(const file of readdirSync(dir,{recursive:true})){
  const ext=extname(file);
  if(!types[ext]) continue;
  const data=readFileSync(join(dir,file),ext===".png"?"base64":"utf8");
  payload["/"+file]=[types[ext],data];
}
if(!payload["/index.html"]||!payload["/restaurants/nori-club/review.html"]) throw Error("Incomplete export");
const handler = {
  async fetch(request) {
    const path=new URL(request.url).pathname.replace(/%5B/gi,"[").replace(/%5D/gi,"]");
    if(path.startsWith("/api/")) return api(request,catalog);
    if(!["GET","HEAD"].includes(request.method)) return missing();
    const key=path==="/" ? "/index.html" : path.replace(/\/$/,"");
    const file=assets[key]||assets[key+".html"];
    if(!file) return new Response("Not found",{status:404});
    const [type,content]=file;
    const bytes=type==="image/png"?Uint8Array.from(atob(content),s=>s.charCodeAt(0)):content;
    return new Response(request.method==="HEAD"?null:bytes,{headers:{
      "Content-Type":type+(type.startsWith("text/")?"; charset=utf-8":""),
      "X-Content-Type-Options":"nosniff","Referrer-Policy":"no-referrer",
      "Cache-Control":path.startsWith("/_next/static/")?"public,max-age=31536000,immutable":"no-cache"
    }});
  }
};
writeFileSync(process.argv[2]||"live/worker.mjs",[
  readFileSync("live/api.mjs","utf8").replace("export async function api","async function api"),
  "const catalog="+readFileSync("live/catalog.json","utf8")+";",
  "const assets="+JSON.stringify(payload)+";",
  "export default {"+handler.fetch.toString()+"};"
].join("\n"));
