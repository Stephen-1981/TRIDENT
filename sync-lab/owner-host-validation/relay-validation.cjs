function requireHostValidation(h,c,bytes){
 const v=JSON.parse(read('host-validation-'+h+'.json',8192));
 need(Object.keys(v).sort().join(',')==='first,height,policy,tip,version,walletBytes,walletSha256');
 need(v.version===1&&v.policy==='native-regtest-mock-v1'&&v.height===h&&v.first===c.first&&v.tip===c.tip&&v.walletBytes===bytes.length);
 need(typeof v.walletSha256==='string'&&/^[0-9a-f]{64}$/.test(v.walletSha256)&&crypto.createHash('sha256').update(bytes).digest('hex')===v.walletSha256);
}
