// Export the public demo in a clean build tree. No .env files or account routes.
import {cpSync, readFileSync, writeFileSync, mkdtempSync, symlinkSync, renameSync} from "node:fs";
import {resolve,join} from "node:path";
import {execFileSync} from "node:child_process";
const src=resolve("frontend"), dir=mkdtempSync(resolve("live/.build-"));
const catalog=JSON.parse(readFileSync("live/catalog.json","utf8"));
for(const path of ["app/layout.tsx","app/page.tsx","app/restaurants/[id]","components","domain","hooks","lib","providers","services","styles","package.json","postcss.config.mjs","tailwind.config.ts","tsconfig.json"]) {
  cpSync(join(src,path),join(dir,path),{recursive:true});
}
symlinkSync(join(src,"node_modules"),join(dir,"node_modules"),"dir");
for(const sub of ["","/review"]){
  const base=join(dir,"app/restaurants/[id]"+sub);
  renameSync(join(base,"page.tsx"),join(base,"client.tsx"));
  writeFileSync(join(base,"page.tsx"),`
    import {Suspense} from "react";
    import Client from "./client";
    export function generateStaticParams(){return ${JSON.stringify(catalog.map(([id])=>({id})))}}
    export default function Page({params}:{params:{id:string}}){
      return <Suspense fallback={<p>Loading…</p>}><Client params={params}/></Suspense>
    }`);
}
writeFileSync(join(dir,"next.config.mjs"),`export default {
  output:"export", images:{unoptimized:true}, eslint:{ignoreDuringBuilds:true},
  experimental:{cpus:1,webpackBuildWorker:true}
}`);
execFileSync(process.execPath,[join(src,"node_modules/next/dist/bin/next"),"build"],{
  cwd:dir,stdio:"inherit",env:{...process.env,NEXT_TELEMETRY_DISABLED:"1",NEXT_PUBLIC_SOFRA_DEMO:"true",
    NEXT_PUBLIC_API_URL:"/api",NEXT_PUBLIC_KEYCLOAK_URL:"",NEXT_PUBLIC_KEYCLOAK_REALM:"demo",
    NEXT_PUBLIC_KEYCLOAK_CLIENT_ID:"preview",NEXT_PUBLIC_BASE_URL:"/"}
});
writeFileSync("live/.output",join(dir,"out"));
