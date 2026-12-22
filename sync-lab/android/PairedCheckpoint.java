package org.lionshare.trident.walletlab;

import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.interfaces.ECPublicKey;
import java.security.spec.*;
import java.util.Base64;
import java.util.function.LongSupplier;

/** Regtest-only response verifier. No network or wallet secrets. Android API 26+.
 * A pinned pair key and an independently validated checkpoint are mandatory.
 * Not a consensus client. Caller must persist the accepted cursor atomically. */
final class PairedCheckpoint {
    static final int MAX = 16 * 1024 * 1024;
    static final long TTL=30000;
    static final class Cursor {
        final int height; final String tip;
        Cursor(int height,String tip) {
            require(anchor(height,tip)); this.height=height;this.tip=tip;
        }
    }
    static final class Challenge {
        final String nonce; final Cursor after; final long created;
        Challenge(String nonce,Cursor after,long created){this.nonce=nonce;this.after=after;this.created=created;}
    }
    static final class Meta {
        final int version,height,afterHeight;
        final String network,nonce,tip,afterTip,payloadSha256;
        final long issuedMs,expiresMs;
        Meta(int version,String network,String nonce,int height,String tip,int afterHeight,String afterTip,long issuedMs,long expiresMs,String payloadSha256){
            this.version=version;this.network=network;this.nonce=nonce;this.height=height;this.tip=tip;
            this.afterHeight=afterHeight;this.afterTip=afterTip;this.issuedMs=issuedMs;this.expiresMs=expiresMs;this.payloadSha256=payloadSha256;
        }
        byte[] transcript(){
            require(version==1 && "regtest".equals(network)&&hex(nonce,64)&&height>0&&anchor(height,tip)&&
                anchor(afterHeight,afterTip)&&height>=afterHeight&&issuedMs>=0&&issuedMs<=Long.MAX_VALUE-TTL&&expiresMs==issuedMs+TTL&&hex(payloadSha256,64));
            return ("TRIDENT-REGTEST-SYNC-V1\n"+version+"\n"+network+"\n"+nonce+"\n"+height+"\n"+tip+"\n"+afterHeight+"\n"+afterTip+"\n"+issuedMs+"\n"+expiresMs+"\n"+payloadSha256+"\n").getBytes(StandardCharsets.US_ASCII);
        }
    }
    interface ValidateAndCommit {
        // Validate canonical native block hashes, prior anchor and wallet scan,
        // then atomically persist cursor and corresponding verified balance.
        // Failure must throw; caller never advances its cursor on failure.
        void validateAndCommit(byte[] raw,Cursor prior,Cursor next) throws Exception;
    }
    private final ECPublicKey key; private final LongSupplier clock;
    private final SecureRandom random=new SecureRandom();
    private Cursor cursor; private Challenge outstanding;
    PairedCheckpoint(byte[] spki,Cursor saved,LongSupplier clock) throws GeneralSecurityException {
        require(spki!=null&&spki.length<=512&&saved!=null&&clock!=null);
        PublicKey parsed=KeyFactory.getInstance("EC").generatePublic(new X509EncodedKeySpec(spki));
        require(parsed instanceof ECPublicKey); key=(ECPublicKey)parsed;
        AlgorithmParameters params=AlgorithmParameters.getInstance("EC");
        params.init(new ECGenParameterSpec("secp256r1"));
        ECParameterSpec expected=params.getParameterSpec(ECParameterSpec.class), actual=key.getParams();
        require(expected.getCurve().equals(actual.getCurve())&&expected.getGenerator().equals(actual.getGenerator())&&
            expected.getOrder().equals(actual.getOrder())&&expected.getCofactor()==actual.getCofactor());
        cursor=saved;this.clock=clock;
    }
    synchronized Challenge challenge(){
        byte[] nonce=new byte[32];random.nextBytes(nonce);
        long now=clock.getAsLong();require(now>=0&&now<=Long.MAX_VALUE-TTL-5000);
        outstanding=new Challenge(hexOf(nonce),cursor,now);return outstanding;
    }
    synchronized Cursor accept(Meta m,String signature,String payload,ValidateAndCommit validator) throws Exception {
        Challenge c=outstanding;outstanding=null;require(c!=null&&m!=null&&validator!=null);
        long now=clock.getAsLong();require(now>=c.created&&now<=c.created+TTL);
        byte[] signed=m.transcript();
        require(c.nonce.equals(m.nonce)&&c.after.height==m.afterHeight&&c.after.tip.equals(m.afterTip)&&
            m.issuedMs>=c.created-5000&&m.issuedMs<=now+5000&&now<=m.expiresMs&&
            (m.height!=cursor.height||m.tip.equals(cursor.tip)));
        byte[] sig=decode(signature,80);
        Signature verifier=Signature.getInstance("SHA256withECDSA");
        verifier.initVerify(key);verifier.update(signed);require(verifier.verify(sig));
        byte[] raw=decode(payload,MAX);
        require(MessageDigest.isEqual(MessageDigest.getInstance("SHA-256").digest(raw),unhex(m.payloadSha256)));
        Cursor next=new Cursor(m.height,m.tip);
        validator.validateAndCommit(raw,cursor,next);
        cursor=next;return next;
    }
    synchronized Cursor cursor(){return cursor;}
    private static boolean anchor(int height,String tip){return height>=0&&height<=1000000&&(height==0?"".equals(tip):hex(tip,80));}
    private static boolean hex(String s,int n){return s!=null&&s.length()==n&&s.matches("[0-9a-f]+");}
    private static byte[] decode(String s,int max){
        require(s!=null&&!s.isEmpty()&&s.length()<=4*((max+2)/3));
        byte[] result=Base64.getDecoder().decode(s);
        require(result.length>0&&result.length<=max&&Base64.getEncoder().encodeToString(result).equals(s));
        return result;
    }
    private static byte[] unhex(String s){byte[] b=new byte[s.length()/2];for(int i=0;i<b.length;i++)b[i]=(byte)Integer.parseInt(s.substring(2*i,2*i+2),16);return b;}
    private static String hexOf(byte[] b){StringBuilder r=new StringBuilder(b.length*2);for(byte n:b)r.append(Character.forDigit((n>>>4)&15,16)).append(Character.forDigit(n&15,16));return r.toString();}
    private static void require(boolean v){if(!v)throw new IllegalArgumentException("Invalid regtest checkpoint");}
}
