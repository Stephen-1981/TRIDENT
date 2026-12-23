package org.lionshare.trident.walletlab;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.AlgorithmParameters;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.PublicKey;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.security.interfaces.ECPublicKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.ECGenParameterSpec;
import java.security.spec.ECParameterSpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collection;
import java.util.Date;
import java.util.List;

/** Strict, bounded, offline verification of a disposable private-node enrollment file.
 * Never logs the raw envelope, token, or certificate; does not open connections.
 * Confirmation must compare against a fingerprint obtained separately from the
 * locally controlled host, not one read from the same file. */
final class PairingEnvelope {
    static final int MAX=32768;
    static final String HEADER="TRIDENT-REGTEST-PAIR-V1";
    static final long MAX_AGE_MS=24L*60*60*1000;
    final String host,first,recipient,fingerprint;
    final int port;
    final long expiresMs;
    private final byte[] signingKey,certificate,token;

    private PairingEnvelope(String host,int port,long expiresMs,String first,
        String recipient,String fingerprint,byte[] key,byte[] cert,byte[] token){
        this.host=host;this.port=port;this.expiresMs=expiresMs;this.first=first;
        this.recipient=recipient;this.fingerprint=fingerprint;
        signingKey=key.clone();certificate=cert.clone();this.token=token.clone();
    }
    byte[] signingKey(){return signingKey.clone();}
    byte[] certificate(){return certificate.clone();}
    byte[] token(){return token.clone();}
    void clearToken(){Arrays.fill(token,(byte)0);}
    private static void need(boolean value)throws IOException{
        if(!value)throw new IOException("Private test pairing rejected");
    }
    static String fingerprint(byte[] raw)throws Exception{
        need(raw!=null&&raw.length>0&&raw.length<=MAX);
        return hex(MessageDigest.getInstance("SHA-256").digest(raw));
    }
    private static String hex(byte[] raw){
        StringBuilder b=new StringBuilder(raw.length*2);
        for(byte x:raw)b.append(Character.forDigit((x>>>4)&15,16)).append(Character.forDigit(x&15,16));
        return b.toString();
    }
    private static byte[] unhex(String str)throws Exception{
        need(str.matches("[0-9a-f]{64}"));byte[] result=new byte[32];
        for(int i=0;i<result.length;i++)result[i]=(byte)((Character.digit(str.charAt(i*2),16)<<4)|Character.digit(str.charAt(i*2+1),16));
        return result;
    }
    private static byte[] base64(String str,int limit)throws Exception{
        need(str.length()>0&&str.length()<=4*((limit+2)/3));
        byte[] bytes=Base64.getDecoder().decode(str);
        need(bytes.length>0&&bytes.length<=limit&&Base64.getEncoder().encodeToString(bytes).equals(str));
        return bytes;
    }
    private static String field(String line,String name)throws Exception{
        need(line.startsWith(name+"=")&&line.length()>name.length()+1);
        return line.substring(name.length()+1);
    }
    static boolean privateHost(String host){
        if(host==null)return false;
        String[] parts=host.split("\\.",-1);if(parts.length!=4)return false;
        int[] octets=new int[4];
        for(int i=0;i<4;i++){
            if(!parts[i].matches("0|[1-9][0-9]{0,2}"))return false;
            octets[i]=Integer.parseInt(parts[i]);if(octets[i]>255)return false;
        }
        return host.equals("127.0.0.1")||octets[0]==10||
            (octets[0]==172&&octets[1]>=16&&octets[1]<=31)||
            (octets[0]==192&&octets[1]==168);
    }
    private static void validateKey(byte[] encoded)throws Exception{
        PublicKey key=KeyFactory.getInstance("EC").generatePublic(new X509EncodedKeySpec(encoded));
        need(key instanceof ECPublicKey&&Arrays.equals(encoded,key.getEncoded()));
        ECParameterSpec actual=((ECPublicKey)key).getParams();
        AlgorithmParameters p=AlgorithmParameters.getInstance("EC");
        p.init(new ECGenParameterSpec("secp256r1"));
        ECParameterSpec expected=p.getParameterSpec(ECParameterSpec.class);
        need(actual.getCurve().equals(expected.getCurve())&&actual.getGenerator().equals(expected.getGenerator())&&
            actual.getOrder().equals(expected.getOrder())&&actual.getCofactor()==expected.getCofactor());
    }
    private static void validateCertificate(byte[] raw,String host,long now,long expires)throws Exception{
        X509Certificate cert=(X509Certificate)CertificateFactory.getInstance("X.509").generateCertificate(new ByteArrayInputStream(raw));
        need(MessageDigest.isEqual(cert.getEncoded(),raw));cert.checkValidity(new Date(now));
        need(cert.getNotAfter().getTime()>=expires);
        need(cert.getSubjectX500Principal().equals(cert.getIssuerX500Principal()));
        cert.verify(cert.getPublicKey());
        PublicKey key=cert.getPublicKey();
        need(key instanceof RSAPublicKey&&((RSAPublicKey)key).getModulus().bitLength()>=2048);
        Collection<List<?>> sans=cert.getSubjectAlternativeNames();boolean matched=false;
        if(sans!=null)for(List<?> san:sans)if(san.size()==2&&Integer.valueOf(7).equals(san.get(0))&&host.equals(san.get(1)))matched=true;
        need(matched);
    }
    static PairingEnvelope confirm(byte[] raw,String independentFingerprint,long now)throws Exception{
        need(independentFingerprint!=null&&independentFingerprint.matches("[0-9a-f]{64}"));
        String digest=fingerprint(raw);
        need(MessageDigest.isEqual(unhex(digest),unhex(independentFingerprint)));
        return parse(raw,digest,now);
    }
    // Offline inspection for a display-only host/fingerprint preview. This
    // does not establish trust or permit a connection; confirm is separate.
    static String inspectHost(byte[] raw,long now)throws Exception{
        PairingEnvelope preview=parse(raw,fingerprint(raw),now);
        try{return preview.host;}finally{preview.clearToken();}
    }
    private static PairingEnvelope parse(byte[] raw,String digest,long now)throws Exception{
        for(byte b:raw)need(b==10||(b>=32&&b<=126));
        String[] lines=new String(raw,StandardCharsets.US_ASCII).split("\\n",-1);
        need(lines.length==10&&HEADER.equals(lines[0])&&lines[9].isEmpty());
        String host=field(lines[1],"host");need(privateHost(host));
        String port=field(lines[2],"port");need("19473".equals(port));
        String expiry=field(lines[3],"expiresMs");need(expiry.matches("[1-9][0-9]{12}"));
        long expires=Long.parseLong(expiry);need(now>0&&expires>now&&expires-now<=MAX_AGE_MS);
        String first=field(lines[4],"first");need(first.matches("[0-9a-f]{80}"));
        String recipient=field(lines[5],"recipient");
        // Native address validation remains mandatory before any send.
        need(recipient.matches("nolgar1[a-z0-9]{10,4089}"));
        byte[] key=base64(field(lines[6],"signingKey"),512);
        byte[] cert=base64(field(lines[7],"tlsCert"),16384);
        byte[] token=unhex(field(lines[8],"submitToken"));
        try{
            validateKey(key);validateCertificate(cert,host,now,expires);
            return new PairingEnvelope(host,19473,expires,first,recipient,digest,key,cert,token);
        }finally{Arrays.fill(token,(byte)0);}
    }
}
