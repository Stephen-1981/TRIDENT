    // Validate the ACTUAL owner session's exact wallet projection + full blocks
    // before the final checkpoint publication. Mock regtest policy only.
    const anchors=height===2?[first,tip]:[first,tip2,tip];
    check((height===2||height===3)&&anchors.length===height&&anchors.every(x=>digest.test(x)));
    const stable=()=>{net();check(cli('a','tip-digest')===tip&&cli('b','tip-digest')===tip&&cli('a','block-height')==='Block height: '+height&&cli('b','block-height')==='Block height: '+height)};
    const getFull=async(port,id)=>{
      const req={jsonrpc:'2.0',id:75,method:'archival_getBlock',params:[id]};
      const reply=await fetch('http://127.0.0.1:'+port+'/',{method:'POST',headers:{'content-type':'application/json'},body:JSON.stringify(req),redirect:'error',signal:AbortSignal.timeout(30000)});
      check(reply.ok&&reply.body);const reader=reply.body.getReader(),chunks=[];let size=0;
      for(;;){const {done,value}=await reader.read();if(done)break;size+=value.length;check(size<=16*1024*1024);chunks.push(Buffer.from(value))}
      const bytes=Buffer.concat(chunks),e=JSON.parse(bytes.toString('utf8'));
      check(e.jsonrpc==='2.0'&&e.id===75&&!e.error&&e.result?.block&&e.result.block.proof!==null&&e.result.block.proof!==undefined);
      return bytes;
    };
    for(let h=1;h<=height;h++){
      stable();const one=await getFull(9797,anchors[h-1]),two=await getFull(9897,anchors[h-1]);
      check(one.equals(two));stable();
      fs.writeFileSync(path.join(destination,'host-full-'+height+'-'+h+'.json'),one,{mode:0o600,flag:'wx'});
      console.log('TRIDENT_OWNER_FULL_ARCHIVAL_BYTES_AGREE_'+height+'_HEIGHT_'+h);
    }
    const output=execFileSync(path.join(bin,'trident_owner_full_block_verify'),[destination,String(height),...anchors],{cwd:dir,env,stdio:['ignore','pipe','pipe'],encoding:'utf8',timeout:180000,maxBuffer:65536});
    const lines=output.trim().split(/\r?\n/);
    const required=[...anchors.map((_,i)=>'TRIDENT_OWNER_NATIVE_FULL_BLOCK_'+height+'_HEIGHT_'+(i+1)),'TRIDENT_OWNER_NATIVE_FULL_NEGATIVES_REJECTED_HEIGHT_'+height,'TRIDENT_OWNER_NATIVE_FULL_REGTEST_MOCK_OK_HEIGHT_'+height];
    for(const marker of required){check(lines.filter(x=>x===marker).length===1);console.log(marker)}
    stable();
    check(fs.readFileSync(path.join(destination,'blocks-'+height+'.json')).equals(raw));
    const validation={version:1,policy:'native-regtest-mock-v1',height,first,tip,walletBytes:raw.length,walletSha256:require('node:crypto').createHash('sha256').update(raw).digest('hex')};
    fs.writeFileSync(path.join(destination,'host-validation-'+height+'.tmp'),JSON.stringify(validation),{mode:0o600,flag:'wx'});
    fs.renameSync(path.join(destination,'host-validation-'+height+'.tmp'),path.join(destination,'host-validation-'+height+'.json'));
    console.log('TRIDENT_OWNER_HOST_VALIDATED_MOCK_REGTEST_HEIGHT_'+height);
