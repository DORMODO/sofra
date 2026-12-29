// Stateless public sandbox. Cookies hold only the visitor's own untrusted sample data.
// No shared writes, accounts, or access to the Spring application's private endpoints.
function response(body,status=200,headers={}) {
  return Response.json(body,{status,headers:{"Cache-Control":"private, no-store",...headers}});
}
const missing=()=>response({detail:"Not found"},404);
const bad=()=>response({detail:"Invalid input"},400);
function distance(a,b) {
  const rad=Math.PI/180;
  const x=Math.sin((b.latitude-a.latitude)*rad/2)**2+
    Math.cos(a.latitude*rad)*Math.cos(b.latitude*rad)*Math.sin((b.longitude-a.longitude)*rad/2)**2;
  return 12742*Math.asin(Math.sqrt(Math.min(1,x)));
}
function valid(r) {
  return typeof r?.content==="string" && r.content.trim().length>0 && r.content.length<=240 &&
    Number.isInteger(r.rating) && r.rating>=1 && r.rating<=5;
}
function mine(cookie,id) {
  const prefix="sofra_"+id+"=";
  const part=cookie.split(/;\s*/).find(s=>s.startsWith(prefix));
  if (!part) return;
  try {
    const row=JSON.parse(decodeURIComponent(part.slice(prefix.length)));
    if(valid(row) && Number.isFinite(Date.parse(row.datePosted))) {
      return {id:"mine",content:row.content,rating:row.rating,datePosted:row.datePosted,
        writtenBy:{id:"mine",username:"You"}};
    }
  } catch {return;}
}
function listing(row,cookie) {
  const [id,name,cuisineType,streetName,latitude,longitude,...stars]=row;
  const reviews=stars.map((rating,i)=>({
    id:"sample-"+i,rating,datePosted:"2026-01-"+(10+i)+"T14:00:00Z",
    writtenBy:{id:"demo-"+i,username:["Nour","Omar","Maya"][i]},
    content:["We shared a few starters. Save room for the house dessert.",
      "Go early for a quiet table by the window.","The staff helped us choose dishes to share."][i]
  }));
  const personal=mine(cookie,id);
  if(personal) reviews.unshift(personal);
  return {id,name,cuisineType,address:{streetName,city:"Cairo",country:"Egypt"},
    geoLocation:{latitude,longitude},photos:[],operatingHours:{},ownerId:"demo",
    averageRating:reviews.reduce((sum,x)=>sum+x.rating,0)/reviews.length,totalReviews:reviews.length,reviews};
}
function page(rows,params) {
  const n=Number(params.get("page")??1), size=Number(params.get("size")??20);
  if(!Number.isInteger(n)||n<1||!Number.isInteger(size)||size<1||size>100||n*size>10000) return bad();
  const totalPages=Math.ceil(rows.length/size);
  return response({content:rows.slice((n-1)*size,n*size),first:n===1,last:n>=totalPages,totalPages,
    pageable:{pageNumber:n,size,totalPages,totalElements:rows.length}});
}
function search(rows,p) {
  const q=(p.get("q")||"").toLowerCase().trim(), min=Number(p.get("minRating")||0);
  const order=p.get("order")||"relevance";
  if(q.length>150||!(min>=0&&min<=5)||!["relevance","rating","nearest"].includes(order)) return bad();
  let result=rows.filter(r=>r.averageRating>=min && [r.name,r.cuisineType,r.address.streetName]
    .some(field=>field.toLowerCase().includes(q)));
  const keys=["latitude","longitude","radius"];
  if(order==="nearest"||keys.some(k=>p.has(k))){
    if(!keys.every(k=>p.get(k)?.trim())) return bad();
    const [latitude,longitude,radius]=keys.map(k=>Number(p.get(k)));
    if(!(Math.abs(latitude)<=90&&Math.abs(longitude)<=180&&radius>0&&radius<=20040)) return bad();
    const km=r=>distance({latitude,longitude},r.geoLocation);
    result=result.filter(r=>km(r)<=radius);
    if(order==="nearest") result.sort((a,b)=>km(a)-km(b));
  }
  if(order==="rating") result.sort((a,b)=>b.averageRating-a.averageRating);
  return page(result.map(({reviews,...r})=>r),p);
}
export async function api(request,catalog) {
  const url=new URL(request.url), p=url.searchParams;
  const match=url.pathname.match(/^\/api\/restaurants(?:\/([a-z-]+)(?:\/(reviews)(?:\/([a-z0-9-]+))?)?)?$/);
  if(!match) return missing();
  const [,id,reviews,reviewId]=match, method=request.method;
  const rows=catalog.map(r=>listing(r,request.headers.get("cookie")||""));
  if(!id) return method==="GET"?search(rows,p):missing();
  const item=rows.find(r=>r.id===id);
  if(!item) return missing();
  if(!reviews) return method==="GET"?response(item):missing();
  if(method==="GET"){
    if(reviewId) {
      const review=item.reviews.find(r=>r.id===reviewId);
      return review?response(review):missing();
    }
    const sort=p.get("sort")||"datePosted,desc";
    if(!/^(datePosted|rating),(asc|desc)$/.test(sort)) return bad();
    const key=r=>sort.startsWith("rating")?r.rating:Date.parse(r.datePosted);
    return page(item.reviews.sort((a,b)=>(key(a)-key(b))*(sort.endsWith("asc")?1:-1)),p);
  }
  if(request.headers.get("Origin")!==url.origin) return response({detail:"Same origin required"},403);
  const has=item.reviews.some(r=>r.id==="mine");
  const cookie=(value,age)=>({"Set-Cookie":"sofra_"+id+"="+value+"; Path=/api/restaurants; HttpOnly; Secure; SameSite=Lax; Max-Age="+age});
  if(reviewId==="mine"&&has&&method==="DELETE") return new Response(null,{status:204,headers:{...cookie("",0),"Cache-Control":"no-store"}});
  if(!((method==="POST"&&!reviewId)||(method==="PUT"&&reviewId==="mine"&&has))) return missing();
  if(!request.headers.get("Content-Type")?.startsWith("application/json") ||
     !request.body || Number(request.headers.get("Content-Length"))>4096) return bad();
  let data="";
  try {
    const decoder=new TextDecoder();
    for await (const chunk of request.body) {
      if(chunk.length>4096 || data.length>2048) return bad();
      data+=decoder.decode(chunk,{stream:true});
    }
    const body=JSON.parse(data+decoder.decode());
    if(!valid(body)) return bad();
    const review={rating:body.rating,content:body.content.trim(),datePosted:new Date().toISOString()};
    const value=encodeURIComponent(JSON.stringify(review));
    return response({...review,id:"mine",writtenBy:{id:"mine",username:"You"}},method==="POST"?201:200,cookie(value,86400));
  }catch {return bad();}
}
