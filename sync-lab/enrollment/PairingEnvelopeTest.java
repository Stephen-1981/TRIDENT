package org.lionshare.trident.walletlab;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

public final class PairingEnvelopeTest {
    private static int checks;
    private static void require(boolean ok){if(!ok)throw new AssertionError("Private enrollment assertion failed");checks++;}
    private interface Action {void run()throws Exception;}
    private static void reject(Action test)throws Exception{
        boolean failed=false;
        try{test.run();}catch(Exception expected){failed=true;}
        require(failed);
    }
    private static String read(Path dir,String name)throws Exception{return new String(Files.readAllBytes(dir.resolve(name)),StandardCharsets.US_ASCII);}
    private static byte[] bytes(String str){return str.getBytes(StandardCharsets.US_ASCII);}
    private static void modified(String input,long now)throws Exception{
        byte[] raw=bytes(input);reject(()->PairingEnvelope.confirm(raw,PairingEnvelope.fingerprint(raw),now));
    }
    public static void main(String[] args)throws Exception{
        Path dir=Path.of(args[0]);byte[] raw=Files.readAllBytes(dir.resolve("valid.pair"));
        String fingerprint=read(dir,"fingerprint"),input=new String(raw,StandardCharsets.US_ASCII);
        long now=Long.parseLong(read(dir,"now"));
        require(PairingEnvelope.fingerprint(raw).equals(fingerprint));
        require(PairingEnvelope.inspectHost(raw,now).equals("127.0.0.1"));
        PairingEnvelope ok=PairingEnvelope.confirm(raw,fingerprint,now);
        require(ok.host.equals("127.0.0.1")&&ok.port==19473&&ok.first.equals("a".repeat(80))&&ok.recipient.startsWith("nolgar1"));
        require(ok.fingerprint.equals(fingerprint)&&ok.expiresMs==now+3600000L&&ok.token().length==32);
        require(ok.signingKey().length>0&&ok.certificate().length>0);
        byte[] saved=ok.token();byte[] modified=ok.token();modified[0]^=1;
        require(Arrays.equals(saved,ok.token()));ok.clearToken();require(Arrays.equals(ok.token(),new byte[32]));
        Arrays.fill(saved,(byte)0);Arrays.fill(modified,(byte)0);
        // Different expected fingerprint, or tampering even if syntax unchanged.
        reject(()->PairingEnvelope.confirm(raw,"0".repeat(64),now));
        reject(()->PairingEnvelope.confirm(raw,null,now));
        reject(()->PairingEnvelope.confirm(bytes(input.replace("first="+"a".repeat(80),"first="+"b".repeat(80))),fingerprint,now));
        // Re-hash malformed inputs to test actual schema/key/certificate checks.
        modified(input.replace("TRIDENT-REGTEST-PAIR-V1","TRIDENT-MAINNET-PAIR-V1"),now);
        modified(input.replace("host=127.0.0.1","host=8.8.8.8"),now);
        modified(input.replace("host=127.0.0.1","host=127.0.0.01"),now);
        modified(input.replace("host=127.0.0.1","host=192.168.1.2"),now); // SAN mismatch
        modified(input.replace("port=19473","port=443"),now);
        modified(input.replace("port=19473","port=19473\nport=19473"),now);
        modified(input.replace("port=19473","other=19473"),now);
        modified(input.replace("first="+"a".repeat(80),"first=abc"),now);
        modified(input.replace("recipient=nolgar1","recipient=mainnet1"),now);
        modified(input.replaceFirst("signingKey=[^\n]+","signingKey="+java.util.regex.Matcher.quoteReplacement(read(dir,"wrong-key"))),now);
        modified(input.replaceFirst("tlsCert=[^\n]+","tlsCert="+java.util.regex.Matcher.quoteReplacement(read(dir,"wrong-cert"))),now);
        modified(input.replaceFirst("submitToken=[^\n]+","submitToken=abc"),now);
        modified(input.replace("expiresMs="+(now+3600000L),"expiresMs="+(now-1)),now);
        modified(input.replace("expiresMs="+(now+3600000L),"expiresMs="+(now+86400001L)),now);
        modified(input.replace("\n","\r\n"),now);
        modified(input+"\n",now);
        modified(input.substring(0,input.length()-1),now);
        reject(()->PairingEnvelope.confirm(new byte[PairingEnvelope.MAX+1],"0".repeat(64),now));
        reject(()->PairingEnvelope.confirm(raw,fingerprint,now+3600000L));
        require(PairingEnvelope.privateHost("10.4.0.2")&&PairingEnvelope.privateHost("172.31.3.1")&&PairingEnvelope.privateHost("192.168.42.1"));
        require(!PairingEnvelope.privateHost("127.0.0.2")&&!PairingEnvelope.privateHost("localhost")&&!PairingEnvelope.privateHost("1.1.1.1"));
        System.out.println("TRIDENT_PRIVATE_ENROLLMENT_CROSS_LANGUAGE_OK checks="+checks);
    }
}
