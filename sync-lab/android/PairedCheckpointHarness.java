package org.lionshare.trident.walletlab;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Arrays;

/** Test bridge only. The Node reference signer interoperates with JCA. */
public final class PairedCheckpointHarness {
    public static void main(String[] args) throws Exception {
        BufferedReader in=new BufferedReader(new InputStreamReader(System.in,StandardCharsets.US_ASCII));
        String phase=args[0];
        if(!phase.matches("valid|wrongKey|tamper|expired|replay|rollback|fork|commitFail|mainnet|wrongNonce|badBase64"))throw new AssertionError();
        int h="rollback".equals(phase)||"fork".equals(phase)?3:0;
        String tip=h==0?"":"c".repeat(80);
        PairedCheckpoint client=new PairedCheckpoint(Base64.getDecoder().decode(in.readLine()),
            new PairedCheckpoint.Cursor(h,tip),()->1000000L);
        PairedCheckpoint.Challenge c=client.challenge();
        System.out.println(c.nonce+" "+c.after.height+" "+(c.after.tip.isEmpty()?"-":c.after.tip)); System.out.flush();
        PairedCheckpoint.Meta m=new PairedCheckpoint.Meta(Integer.parseInt(in.readLine()),in.readLine(),in.readLine(),
            Integer.parseInt(in.readLine()),in.readLine(),Integer.parseInt(in.readLine()),in.readLine(),
            Long.parseLong(in.readLine()),Long.parseLong(in.readLine()),in.readLine());
        String sig=in.readLine(),payload=in.readLine();
        int[] calls={0};
        PairedCheckpoint.ValidateAndCommit validator=(bytes,prior,next)->{
            calls[0]++;
            if("commitFail".equals(phase))throw new IOException("test durable commit failure");
            if(!Arrays.equals(bytes,"test public blocks".getBytes(StandardCharsets.US_ASCII))||prior.height!=h||next.height!=2)throw new AssertionError("validator arguments");
        };
        boolean accepted=false;
        try{client.accept(m,sig,payload,validator);accepted=true;}catch(Exception expected){}
        boolean valid="valid".equals(phase)||"replay".equals(phase);
        if(valid!=accepted||client.cursor().height!=(valid?2:h)||calls[0]!=(valid||"commitFail".equals(phase)?1:0))throw new AssertionError("first result");
        if(valid||"commitFail".equals(phase)){
            boolean replayAccepted=false;
            try{client.accept(m,sig,payload,validator);replayAccepted=true;}catch(Exception expected){}
            if(replayAccepted||calls[0]!=1)throw new AssertionError("challenge reuse");
        }
        System.out.println("PASS "+phase);
    }
}
