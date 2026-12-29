import test from "node:test";
import assert from "node:assert/strict";
import {readFileSync} from "node:fs";
import {api} from "./api.mjs";
const catalog=JSON.parse(readFileSync(new URL("./catalog.json",import.meta.url)));
const origin="https://example.org";
function run(path="",method="GET",cookie="",data) {
  return api(new Request(origin+"/api/restaurants"+path,{method,body:JSON.stringify(data),
    headers:{origin,cookie,"Content-Type":"application/json"}}),catalog);
}
test("rating and geospatial filters before paging",async()=>{
  const data=await (await run("?minRating=4.5&order=rating&size=1")).json();
  assert.equal(data.pageable.totalElements,3);
  assert.equal(data.content[0].name,"Nori Club");
  assert.equal((await run("?order=nearest")).status,400);
  const near=await (await run("?order=nearest&latitude=30.062&longitude=31.216&radius=1")).json();
  assert.equal(near.content.length,1);
  assert.equal(near.content[0].id,"baladi-house");
});
test("review lifecycle is isolated between visitors",async()=>{
  const base="/nori-club/reviews";
  const create=await run(base,"POST","",{rating:1,content:"Sample"});
  assert.equal(create.status,201);
  const cookie=create.headers.get("Set-Cookie").split(";")[0];
  assert.equal((await run(base+"/mine")).status,404);
  assert.equal((await (await run("/nori-club","GET",cookie)).json()).averageRating,4);
  assert.equal((await (await run("/nori-club")).json()).averageRating,5);
  assert.equal((await run(base+"/mine","PUT",cookie,{rating:6,content:"More"})).status,400);
  assert.equal((await run(base+"/mine","PUT",cookie,{rating:5,content:"More"})).status,200);
  assert.equal((await run(base+"/sample-1","DELETE",cookie)).status,404);
  assert.equal((await run(base+"/mine","DELETE",cookie)).status,204);
});
