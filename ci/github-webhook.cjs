const http=require('node:http'),crypto=require('node:crypto')
const secret=process.env.TP32_HOOK
if(!secret)throw Error('missing secret')
http.createServer((req,res)=>{
 const deny=code=>{res.writeHead(code);res.end()}
 if(req.method!=='POST'||req.url!=='/github-webhook/')return deny(404)
 let data=[],size=0
 req.on('data',chunk=>{size+=chunk.length;if(size<=25000000)data.push(chunk)})
 req.on('end',()=>{
 if(size>25000000)return deny(413)
 const body=Buffer.concat(data)
 try {
 const repo = JSON.parse(body).repository?.full_name
 if (repo === 'AminecheK11/TP30-Pipeline-CICD-Jenkins-GitHub-Docker-ngrok') {
   const previous = http.request({hostname:'127.0.0.1',port:18085,path:req.url,method:'POST',headers:req.headers},r=>{r.resume();deny(r.statusCode)})
   previous.on('error',()=>deny(502));previous.end(body);return
 }
 } catch {return deny(400)}
 const signature=Buffer.from(req.headers['x-hub-signature-256']||'')
 const expected=Buffer.from('sha256='+crypto.createHmac('sha256',secret).update(body).digest('hex'))
 if(signature.length!==expected.length||!crypto.timingSafeEqual(signature,expected))return deny(403)
 let payload
 try{payload=JSON.parse(body)}catch{return deny(400)}
 const event=req.headers['x-github-event']
 if(!['ping','push'].includes(event)||payload.repository?.full_name!=='AminecheK11/TP32-Pipeline-CICD-Microservices-Jenkins-SonarQube-DockerCompose-ngrok')return deny(403)
 const headers={'content-type':'application/json','content-length':body.length,'x-github-event':event,'x-github-delivery':req.headers['x-github-delivery'],'user-agent':req.headers['user-agent']}
 const upstream=http.request({hostname:'127.0.0.1',port:8080,path:req.url,method:'POST',headers},r=>{
 console.log(new Date().toISOString(),event,headers['x-github-delivery'],payload.after,r.statusCode)
 r.resume();deny(r.statusCode)
 })
 upstream.on('error',()=>deny(502));upstream.end(body)
 })
}).listen(18086,'127.0.0.1')

