package org.lionshare.trident.walletlab;

import android.content.Context;
import android.util.AtomicFile;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.security.KeyStore;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.security.cert.CertificateException;
import javax.net.ssl.*;
import java.util.Base64;
import java.util.Iterator;
import org.json.JSONObject;

/** CI-only paired checkpoint receiver. Only loopback, public block bytes and
 * disposable regtest; no remote signing, real funds, or consensus claim. */
final class SyncStore {
    static final String PAIR="ci-sync-pair.json", RECORD="ci-sync-record.json";
    private static final int LIMIT=4*((PairedCheckpoint.MAX+2)/3)+8192;
    private static void need(boolean ok)throws IOException{if(!ok)throw new IOException("Test sync unavailable");}
    private static byte[] limited(InputStream input,int limit)throws IOException{
        try(InputStream in=input;ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] buf=new byte[8192];int n;
            while((n=in.read(buf))!=-1){need(n<=limit-out.size());out.write(buf,0,n);}
            return out.toByteArray();
        }
    }
    private static JSONObject json(byte[] bytes)throws Exception{return new JSONObject(new String(bytes,StandardCharsets.UTF_8));}
    private static String str(JSONObject o,String k)throws Exception{Object v=o.get(k);need(v instanceof String);return (String)v;}
    private static long num(JSONObject o,String k)throws Exception{Object v=o.get(k);need(v instanceof Integer||v instanceof Long);return ((Number)v).longValue();}
    private static int small(JSONObject o,String k)throws Exception{long v=num(o,k);need(v>=0&&v<=1000000);return (int)v;}
    private static void fields(JSONObject o,String... names)throws Exception{
        need(o.length()==names.length);for(String name:names)need(o.has(name));
    }
    private static byte[] decode(String s,int max)throws Exception{
        need(!s.isEmpty()&&s.length()<=4*((max+2)/3));byte[] b=Base64.getDecoder().decode(s);
        need(b.length>0&&b.length<=max&&Base64.getEncoder().encodeToString(b).equals(s));return b;
    }
    private static String scan(byte[] seed,String address,String first,byte[] raw,PairedCheckpoint.Cursor prior,PairedCheckpoint.Cursor next)throws Exception{
        JSONObject cp=new JSONObject().put("network","regtest").put("address",address).put("first",first)
            .put("height",next.height).put("tip",next.tip);
        if(prior.height>0)cp.put("previous_height",prior.height).put("previous_tip",prior.tip);
        String result=WalletLab.nativeScanReceipt(seed,raw,cp.toString().getBytes(StandardCharsets.UTF_8));
        need(result!=null&&result.matches(next.height+"\\|[0-9]+\\.[0-9]{8}\\|[0-9]+"));
        return result;
    }
    static final class Snapshot {
        final String receipt,recipient,tip; final byte[] raw,checkpoint; private final String token; private final byte[] tlsPin;
        Snapshot(String receipt,String recipient,String tip,byte[] raw,byte[] checkpoint,String token,byte[] tlsPin){
            this.receipt=receipt;this.recipient=recipient;this.tip=tip;this.raw=raw;this.checkpoint=checkpoint;this.token=token;this.tlsPin=tlsPin.clone();
        }
    }
    static synchronized Snapshot refresh(Context context,byte[] seed,String address)throws Exception {
        File dir=context.getNoBackupFilesDir(),pairFile=new File(dir,PAIR),recordFile=new File(dir,RECORD);
        AtomicFile record=new AtomicFile(recordFile);
        boolean saved=recordFile.exists()||new File(recordFile.getPath()+".bak").exists();
        if(!pairFile.isFile()){need(!saved&&!new File(recordFile.getPath()+".new").exists());return null;}
        byte[] pairBytes=limited(new FileInputStream(pairFile),8192);JSONObject pairing=json(pairBytes);
        fields(pairing,"network","key","first","recipient","submitToken","tlsCert");
        byte[] tlsPin=decode(str(pairing,"tlsCert"),16384);
        String token=str(pairing,"submitToken");need(token.matches("[0-9a-f]{64}"));
        need("regtest".equals(str(pairing,"network")));
        String first=str(pairing,"first");need(first.matches("[0-9a-f]{80}"));
        String recipient=str(pairing,"recipient");need(recipient.startsWith("nolgar1")&&recipient.length()>16&&recipient.length()<=4096&&!recipient.equals(address));
        byte[] pin=decode(str(pairing,"key"),512);
        String pairingHash=Base64.getEncoder().encodeToString(MessageDigest.getInstance("SHA-256").digest(pairBytes));
        PairedCheckpoint.Cursor cursor=new PairedCheckpoint.Cursor(0,"");
        if(saved){
            JSONObject stored=json(limited(record.openRead(),LIMIT));
            fields(stored,"pair","height","tip","payload","receipt");
            need(pairingHash.equals(str(stored,"pair")));
            cursor=new PairedCheckpoint.Cursor(small(stored,"height"),str(stored,"tip"));
            need(cursor.height==2||cursor.height==3);
            byte[] raw=decode(str(stored,"payload"),PairedCheckpoint.MAX);
            // A restored cursor is bound to the same paired key/first block and
            // independently rescanned. Never report a restored balance as fresh.
            need(scan(seed,address,first,raw,new PairedCheckpoint.Cursor(0,""),cursor).equals(str(stored,"receipt")));
        }else need(!new File(recordFile.getPath()+".new").exists());
        PairedCheckpoint client=new PairedCheckpoint(pin,cursor,System::currentTimeMillis);
        PairedCheckpoint.Challenge challenge=client.challenge();
        byte[] body=new JSONObject().put("nonce",challenge.nonce).put("afterHeight",challenge.after.height).put("afterTip",challenge.after.tip)
            .toString().getBytes(StandardCharsets.UTF_8);
        HttpsURLConnection connection=secureConnection("/v1/checkpoint",tlsPin);
        JSONObject envelope;
        try{
            connection.setInstanceFollowRedirects(false);connection.setConnectTimeout(5000);connection.setReadTimeout(8000);
            connection.setUseCaches(false);connection.setRequestMethod("POST");connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type","application/json");connection.setFixedLengthStreamingMode(body.length);
            try(OutputStream out=connection.getOutputStream()){out.write(body);}
            need(connection.getResponseCode()==200&&"application/json".equals(connection.getHeaderField("Content-Type")));
            envelope=json(limited(connection.getInputStream(),LIMIT));
        }finally{connection.disconnect();}
        fields(envelope,"meta","signature","payload");
        JSONObject m=envelope.getJSONObject("meta");
        fields(m,"version","network","nonce","height","tip","afterHeight","afterTip","issuedMs","expiresMs","payloadSha256");
        PairedCheckpoint.Meta meta=new PairedCheckpoint.Meta(small(m,"version"),str(m,"network"),str(m,"nonce"),small(m,"height"),
            str(m,"tip"),small(m,"afterHeight"),str(m,"afterTip"),num(m,"issuedMs"),num(m,"expiresMs"),str(m,"payloadSha256"));
        final Snapshot[] result={null};
        client.accept(meta,str(envelope,"signature"),str(envelope,"payload"),(raw,prior,next)->{
            need(next.height==2||next.height==3);
            String receipt=scan(seed,address,first,raw,prior,next);
            // CI regression: correct authenticated payload and next tip, but a
            // forged previous anchor must fail the native scan independently.
            if(prior.height>0){
                String bogus=prior.tip.startsWith("0")?"1"+prior.tip.substring(1):"0"+prior.tip.substring(1);
                boolean rejected=false;
                try{scan(seed,address,first,raw,new PairedCheckpoint.Cursor(prior.height,bogus),next);}catch(IOException expected){rejected=true;}
                need(rejected);
            }
            byte[] checkpoint=new JSONObject().put("network","regtest").put("address",address).put("first",first)
                .put("height",next.height).put("tip",next.tip).put("recipient",recipient).toString().getBytes(StandardCharsets.UTF_8);
            File pending=new File(dir,"ci-public-send.json");
            if(pending.exists()&&next.height==3){
                need("3|0.00000000|0".equals(receipt));
                byte[] tx=limited(new FileInputStream(pending),PairedCheckpoint.MAX);
                need(WalletLab.nativeVerifyTestSendInclusion(raw,checkpoint,tx));
            }
            byte[] savedBytes=new JSONObject().put("pair",pairingHash).put("height",next.height).put("tip",next.tip)
                .put("payload",Base64.getEncoder().encodeToString(raw)).put("receipt",receipt).toString().getBytes(StandardCharsets.UTF_8);
            need(savedBytes.length<=LIMIT);
            FileOutputStream out=record.startWrite();
            try{out.write(savedBytes);record.finishWrite(out);}
            catch(Exception e){record.failWrite(out);throw e;}
            need(MessageDigest.isEqual(savedBytes,limited(record.openRead(),LIMIT)));
            result[0]=new Snapshot(receipt,recipient,next.tip,raw,checkpoint,token,tlsPin);
        });
        return result[0];
    }

    // Test-only, independently provisioned DER leaf pin. Do not use global
    // trust settings, trust-all managers, TOFU, or hostname bypasses. The
    // delegate validates the certificate, and the exact leaf is checked before
    // any application bytes (including the private submission token) are sent.
    private static HttpsURLConnection secureConnection(String route,byte[] pin)throws Exception{
        need("/v1/checkpoint".equals(route)||"/v1/test-submit".equals(route));
        X509Certificate certificate=(X509Certificate)CertificateFactory.getInstance("X.509")
            .generateCertificate(new ByteArrayInputStream(pin));
        need(MessageDigest.isEqual(pin,certificate.getEncoded()));
        certificate.checkValidity();
        KeyStore store=KeyStore.getInstance(KeyStore.getDefaultType());store.load(null);
        store.setCertificateEntry("paired-test-gateway",certificate);
        TrustManagerFactory factory=TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());factory.init(store);
        X509TrustManager delegate=null;
        for(TrustManager manager:factory.getTrustManagers())if(manager instanceof X509TrustManager){delegate=(X509TrustManager)manager;break;}
        need(delegate!=null);
        final X509TrustManager trusted=delegate;
        X509TrustManager exact=new X509TrustManager(){
            public X509Certificate[] getAcceptedIssuers(){return trusted.getAcceptedIssuers();}
            public void checkClientTrusted(X509Certificate[] chain,String auth)throws CertificateException{throw new CertificateException("Client certificate not supported");}
            public void checkServerTrusted(X509Certificate[] chain,String auth)throws CertificateException{
                trusted.checkServerTrusted(chain,auth);
                if(chain==null||chain.length!=1||!MessageDigest.isEqual(pin,chain[0].getEncoded()))throw new CertificateException("Paired test gateway certificate mismatch");
                chain[0].checkValidity();
            }
        };
        SSLContext ssl=SSLContext.getInstance("TLS");ssl.init(null,new TrustManager[]{exact},new java.security.SecureRandom());
        HttpsURLConnection connection=(HttpsURLConnection)new URL("https://127.0.0.1:19473"+route).openConnection(Proxy.NO_PROXY);
        connection.setSSLSocketFactory(ssl.getSocketFactory());
        connection.setRequestProperty("Connection","close");
        // Android's default HTTPS hostname verifier remains enabled (IP SAN).
        return connection;
    }

    static final String ATTEMPT="ci-submit-attempt.sha256", PLAN="ci-pending-plan.json";
    static String hash(byte[] raw)throws Exception{
        byte[] digest=MessageDigest.getInstance("SHA-256").digest(raw);
        StringBuilder s=new StringBuilder(64);for(byte b:digest)s.append(Character.forDigit((b>>>4)&15,16)).append(Character.forDigit(b&15,16));return s.toString();
    }
    static void rememberPlan(Context context,Snapshot snap,byte[] raw)throws Exception{
        File file=new File(context.getNoBackupFilesDir(),PLAN);
        byte[] plan=new JSONObject().put("tip",snap.tip).put("recipient",snap.recipient).put("sha256",hash(raw)).toString().getBytes(StandardCharsets.UTF_8);
        Files.write(file.toPath(),plan,java.nio.file.StandardOpenOption.CREATE_NEW,
            java.nio.file.StandardOpenOption.WRITE,java.nio.file.StandardOpenOption.SYNC);
    }
    static boolean validPendingPlan(Context context,Snapshot snap,File pending)throws Exception{
        if(snap==null||!"2|0.10000000|1".equals(snap.receipt)||!pending.isFile())return false;
        File dir=context.getNoBackupFilesDir(),planFile=new File(dir,PLAN);
        if(!planFile.isFile()||new File(dir,ATTEMPT).exists())return false;
        JSONObject plan=json(limited(new FileInputStream(planFile),8192));fields(plan,"tip","recipient","sha256");
        return snap.tip.equals(str(plan,"tip"))&&snap.recipient.equals(str(plan,"recipient"))&&
            hash(limited(new FileInputStream(pending),PairedCheckpoint.MAX)).equals(str(plan,"sha256"));
    }
    // Explicit user submission only; durable single-attempt marker is written
    // before HTTP. An ambiguous response never enables a second mutation.
    static void submit(Context context,Snapshot snap,File pending)throws Exception{
        need(snap!=null&&"2|0.10000000|1".equals(snap.receipt));
        File dir=context.getNoBackupFilesDir(),planFile=new File(dir,PLAN),attempt=new File(dir,ATTEMPT);
        need(pending.isFile()&&!attempt.exists()&&planFile.isFile());
        byte[] raw=limited(new FileInputStream(pending),PairedCheckpoint.MAX);
        String digest=hash(raw);
        JSONObject plan=json(limited(new FileInputStream(planFile),8192));
        fields(plan,"tip","recipient","sha256");
        need(snap.tip.equals(str(plan,"tip"))&&snap.recipient.equals(str(plan,"recipient"))&&digest.equals(str(plan,"sha256")));
        Files.write(attempt.toPath(),digest.getBytes(StandardCharsets.US_ASCII),
            java.nio.file.StandardOpenOption.CREATE_NEW,java.nio.file.StandardOpenOption.WRITE,java.nio.file.StandardOpenOption.SYNC);
        HttpsURLConnection connection=secureConnection("/v1/test-submit",snap.tlsPin);
        try{
            connection.setInstanceFollowRedirects(false);connection.setConnectTimeout(5000);connection.setReadTimeout(8000);
            connection.setUseCaches(false);connection.setRequestMethod("POST");connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type","application/json");
            connection.setRequestProperty("Authorization","Bearer "+snap.token);
            connection.setFixedLengthStreamingMode(raw.length);
            try(OutputStream out=connection.getOutputStream()){out.write(raw);}
            need(connection.getResponseCode()==200&&"application/json".equals(connection.getHeaderField("Content-Type")));
            JSONObject ack=json(limited(connection.getInputStream(),1024));
            fields(ack,"status","sha256");
            need("queued".equals(str(ack,"status"))&&digest.equals(str(ack,"sha256")));
        }finally{connection.disconnect();}
    }

}
