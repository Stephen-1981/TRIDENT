#!/usr/bin/env python3
"""Apply only after generated owner-pilot / wallet-beta source output."""
from pathlib import Path
root=Path(__file__).resolve().parents[2]
mobile=root/"mobile-native"
def change(name,pairs):
    p=mobile/name;s=p.read_text()
    for old,new in pairs:
        if s.count(old)!=1:raise RuntimeError(f"unexpected {name}: {old[:80]}")
        s=s.replace(old,new)
    p.write_text(s)
assert (mobile/"PairingEnvelope.java").read_bytes()==(root/"sync-lab/enrollment/PairingEnvelope.java").read_bytes()
assert (mobile/"SyncStore.java").read_bytes()==(root/"sync-lab/enrollment-device/SyncStore.java").read_bytes()
change("PairingEnvelope.java",[["    static final long MAX_AGE_MS=24L*60*60*1000;\n    final String host,first,recipient,fingerprint;\n","    static final long MAX_AGE_MS=24L*60*60*1000;\n    static final class Expired extends IOException { Expired(){super(\"Private test pairing expired\");} }\n    static void requireActiveAt(long expires,long now)throws Expired{\n        if(now<=0||now>=expires)throw new Expired();\n    }\n    void requireActiveAt(long now)throws Expired { requireActiveAt(expiresMs,now); }\n    final String host,first,recipient,fingerprint;\n"]])
change("SyncStore.java",[["    static final class Snapshot {\n        final String receipt,recipient,tip,host; final byte[] raw,checkpoint; private final String token; private final byte[] tlsPin;\n        Snapshot(String receipt,String recipient,String tip,byte[] raw,byte[] checkpoint,String token,byte[] tlsPin,String host){\n            this.receipt=receipt;this.recipient=recipient;this.tip=tip;this.raw=raw;this.checkpoint=checkpoint;this.token=token;this.tlsPin=tlsPin.clone();this.host=host;\n        }\n","    static final class Snapshot {\n        final String receipt,recipient,tip,host; final byte[] raw,checkpoint; private final String token; private final byte[] tlsPin; private final long expiresMs;\n        Snapshot(String receipt,String recipient,String tip,byte[] raw,byte[] checkpoint,String token,byte[] tlsPin,String host,long expiresMs){\n            this.receipt=receipt;this.recipient=recipient;this.tip=tip;this.raw=raw;this.checkpoint=checkpoint;this.token=token;this.tlsPin=tlsPin.clone();this.host=host;this.expiresMs=expiresMs;\n        }\n"],["    static synchronized Snapshot refresh(Context context,byte[] seed,String address)throws Exception {\n        File dir=context.getNoBackupFilesDir(),recordFile=new File(dir,RECORD);\n","    static synchronized Snapshot refresh(Context context,byte[] seed,String address)throws Exception {\n        return refresh(context,seed,address,System::currentTimeMillis);\n    }\n    // Deterministic disposable instrumentation calls this same implementation.\n    static synchronized Snapshot refresh(Context context,byte[] seed,String address,java.util.function.LongSupplier clock)throws Exception {\n        File dir=context.getNoBackupFilesDir(),recordFile=new File(dir,RECORD);\n"],["        if(pairing==null){need(!saved&&!new File(recordFile.getPath()+\".new\").exists());return null;}\n        byte[] tlsPin=pairing.certificate(),pin=pairing.signingKey(),tokenBytes=pairing.token();\n","        if(pairing==null){need(!saved&&!new File(recordFile.getPath()+\".new\").exists());return null;}\n        try{pairing.requireActiveAt(clock.getAsLong());}catch(PairingEnvelope.Expired expired){pairing.clearToken();throw expired;}\n        long expiresMs=pairing.expiresMs;\n        byte[] tlsPin=pairing.certificate(),pin=pairing.signingKey(),tokenBytes=pairing.token();\n"],["        }else need(!new File(recordFile.getPath()+\".new\").exists());\n        PairedCheckpoint client=new PairedCheckpoint(pin,cursor,System::currentTimeMillis);\n        PairedCheckpoint.Challenge challenge=client.challenge();\n","        }else need(!new File(recordFile.getPath()+\".new\").exists());\n        PairedCheckpoint client=new PairedCheckpoint(pin,cursor,clock);\n        PairedCheckpoint.Challenge challenge=client.challenge();\n"],["            .toString().getBytes(StandardCharsets.UTF_8);\n        HttpsURLConnection connection=secureConnection(host,\"/v1/checkpoint\",tlsPin);\n","            .toString().getBytes(StandardCharsets.UTF_8);\n        PairingEnvelope.requireActiveAt(expiresMs,clock.getAsLong());\n        HttpsURLConnection connection=secureConnection(host,\"/v1/checkpoint\",tlsPin);\n"],["            connection.setRequestProperty(\"Content-Type\",\"application/json\");connection.setFixedLengthStreamingMode(body.length);\n            try(OutputStream out=connection.getOutputStream()){out.write(body);}\n","            connection.setRequestProperty(\"Content-Type\",\"application/json\");connection.setFixedLengthStreamingMode(body.length);\n            PairingEnvelope.requireActiveAt(expiresMs,clock.getAsLong());\n            try(OutputStream out=connection.getOutputStream()){out.write(body);}\n"],["        }finally{connection.disconnect();}\n        fields(envelope,\"meta\",\"signature\",\"payload\");\n","        }finally{connection.disconnect();}\n        PairingEnvelope.requireActiveAt(expiresMs,clock.getAsLong());\n        fields(envelope,\"meta\",\"signature\",\"payload\");\n"],["            need(savedBytes.length<=LIMIT);\n            FileOutputStream out=record.startWrite();\n","            need(savedBytes.length<=LIMIT);\n            PairingEnvelope.requireActiveAt(expiresMs,clock.getAsLong());\n            FileOutputStream out=record.startWrite();\n"],["            need(MessageDigest.isEqual(savedBytes,limited(record.openRead(),LIMIT)));\n            result[0]=new Snapshot(receipt,recipient,next.tip,raw,checkpoint,token,tlsPin,host);\n        });\n        return result[0];\n","            need(MessageDigest.isEqual(savedBytes,limited(record.openRead(),LIMIT)));\n            result[0]=new Snapshot(receipt,recipient,next.tip,raw,checkpoint,token,tlsPin,host,expiresMs);\n        });\n        PairingEnvelope.requireActiveAt(expiresMs,clock.getAsLong());\n        return result[0];\n"],["    static void rememberPlan(Context context,Snapshot snap,byte[] raw)throws Exception{\n        File file=new File(context.getNoBackupFilesDir(),PLAN);\n","    static void rememberPlan(Context context,Snapshot snap,byte[] raw)throws Exception{\n        PairingEnvelope.requireActiveAt(snap.expiresMs,System.currentTimeMillis());\n        File file=new File(context.getNoBackupFilesDir(),PLAN);\n"],["        if(!planFile.isFile()||new File(dir,ATTEMPT).exists())return false;\n        JSONObject plan=json(limited(new FileInputStream(planFile),8192));fields(plan,\"tip\",\"recipient\",\"sha256\");\n","        if(!planFile.isFile()||new File(dir,ATTEMPT).exists())return false;\n        PairingEnvelope.requireActiveAt(snap.expiresMs,System.currentTimeMillis());\n        JSONObject plan=json(limited(new FileInputStream(planFile),8192));fields(plan,\"tip\",\"recipient\",\"sha256\");\n"],["    static void submit(Context context,Snapshot snap,File pending)throws Exception{\n        need(snap!=null&&\"2|0.10000000|1\".equals(snap.receipt));\n        File dir=context.getNoBackupFilesDir(),planFile=new File(dir,PLAN),attempt=new File(dir,ATTEMPT);\n","    static void submit(Context context,Snapshot snap,File pending)throws Exception{\n        submit(context,snap,pending,System::currentTimeMillis);\n    }\n    static void submit(Context context,Snapshot snap,File pending,java.util.function.LongSupplier clock)throws Exception{\n        need(snap!=null&&\"2|0.10000000|1\".equals(snap.receipt));\n        PairingEnvelope.requireActiveAt(snap.expiresMs,clock.getAsLong());\n        File dir=context.getNoBackupFilesDir(),planFile=new File(dir,PLAN),attempt=new File(dir,ATTEMPT);\n"],["        need(snap.tip.equals(str(plan,\"tip\"))&&snap.recipient.equals(str(plan,\"recipient\"))&&digest.equals(str(plan,\"sha256\")));\n        Files.write(attempt.toPath(),digest.getBytes(StandardCharsets.US_ASCII),\n","        need(snap.tip.equals(str(plan,\"tip\"))&&snap.recipient.equals(str(plan,\"recipient\"))&&digest.equals(str(plan,\"sha256\")));\n        PairingEnvelope.requireActiveAt(snap.expiresMs,clock.getAsLong());\n        Files.write(attempt.toPath(),digest.getBytes(StandardCharsets.US_ASCII),\n"],["            java.nio.file.StandardOpenOption.CREATE_NEW,java.nio.file.StandardOpenOption.WRITE,java.nio.file.StandardOpenOption.SYNC);\n        HttpsURLConnection connection=secureConnection(snap.host,\"/v1/test-submit\",snap.tlsPin);\n","            java.nio.file.StandardOpenOption.CREATE_NEW,java.nio.file.StandardOpenOption.WRITE,java.nio.file.StandardOpenOption.SYNC);\n        PairingEnvelope.requireActiveAt(snap.expiresMs,clock.getAsLong());\n        HttpsURLConnection connection=secureConnection(snap.host,\"/v1/test-submit\",snap.tlsPin);\n"],["            connection.setFixedLengthStreamingMode(raw.length);\n            try(OutputStream out=connection.getOutputStream()){out.write(raw);}\n","            connection.setFixedLengthStreamingMode(raw.length);\n            PairingEnvelope.requireActiveAt(snap.expiresMs,clock.getAsLong());\n            try(OutputStream out=connection.getOutputStream()){out.write(raw);}\n"]])
# Treat expiry as a distinct UI state; retain authenticated vault, address,
# prior cursor and immutable pairing. An expired send cannot be prepared or queued.
change("LabVault.java",[
    ('catch(Exception|LinkageError ignored){receipt="";}\n                // Confirm the exact pending transaction, not merely a zero balance.\n                if(pending.exists()',
     'catch(PairingEnvelope.Expired expired){if(submit||reviewedRecipient!=null)throw expired;receipt="expired";}\n                catch(Exception|LinkageError ignored){receipt="";}\n                // Confirm the exact pending transaction, not merely a zero balance.\n                if(pending.exists()')
])
change("WalletLab.java",[
    ('                    if(!verifiedReceipt.isEmpty()){',
     '                    if("expired".equals(verifiedReceipt)){\n                        receiptValue.setText("— NPT · pairing expired; no fresh balance");\n                        sendPlan.setText("Private test pairing expired · no send");\n                        sendStatus.setText("Private test session expired · wallet retained");\n                    }else if(!verifiedReceipt.isEmpty()){'),
    ('            boolean prepared=false;\n            try{LabVault.prepareTestSend(this,recipient,tip);prepared=true;}catch(Exception|LinkageError ignored){}\n            final boolean ok=prepared;',
     '            boolean prepared=false,expired=false;\n            try{LabVault.prepareTestSend(this,recipient,tip);prepared=true;}catch(PairingEnvelope.Expired e){expired=true;}catch(Exception|LinkageError ignored){}\n            final boolean ok=prepared,pairExpired=expired;'),
    ('                sendStatus.setText(ok?"Test transaction prepared · awaiting isolated node confirmation":"Test send unavailable · reopen to review");',
     '                sendStatus.setText(pairExpired?"Private test pairing expired · no send":ok?"Test transaction prepared · awaiting isolated node confirmation":"Test send unavailable · reopen to review");\n                if(pairExpired){receiptValue.setText("— NPT · pairing expired; no fresh balance");sendPlan.setText("Private test pairing expired · no send");}'),
    ('            boolean queued=false;\n            try{LabVault.submitTestSend(this);queued=true;}catch(Exception|LinkageError ignored){}\n            final boolean accepted=queued;',
     '            boolean queued=false,expired=false;\n            try{LabVault.submitTestSend(this);queued=true;}catch(PairingEnvelope.Expired e){expired=true;}catch(Exception|LinkageError ignored){}\n            final boolean accepted=queued,pairExpired=expired;'),
    ('                sendStatus.setText(accepted?"Test transaction queued · awaiting isolated node confirmation":',
     '                if(pairExpired){receiptValue.setText("— NPT · pairing expired; no fresh balance");sendPlan.setText("Private test pairing expired · no send");}\n                sendStatus.setText(pairExpired?"Private test pairing expired · check prior attempt state":accepted?"Test transaction queued · awaiting isolated node confirmation":')
])

# Instrument actual authenticated enrollment at deterministic time=expiry.
# The source certificate remains valid; no device clock adjustment, no network
# requests, and no real keys or token values are exported or inserted.
change("WalletLabInstrumentation.java",[
    ('result.putString("enrollment_state","TRIDENT_ANDROID_EXPLICIT_PAIRING_CONFIRMED");',
     'result.putString("enrollment_state","TRIDENT_ANDROID_EXPLICIT_PAIRING_CONFIRMED");\n                assertExpiredPairingBlocked(lab,pending,cursor,result);')
])
p=mobile/"WalletLabInstrumentation.java"
s=p.read_text()
assert s.rstrip().endswith("}")
p.write_text(s.rstrip()[:-1]+"""
    private void assertExpiredPairingBlocked(Activity lab,File pending,File cursor,Bundle result)throws Exception{
        File dir=lab.getNoBackupFilesDir();
        File pairingRecord=new File(dir,EnrollmentStore.FILE);
        File attempt=new File(dir,SyncStore.ATTEMPT);
        File plan=new File(dir,SyncStore.PLAN);
        require(!pending.exists()&&!cursor.exists()&&!attempt.exists()&&!plan.exists(),"unexpected pre-expiry state");
        byte[] priorPairing=Files.readAllBytes(pairingRecord.toPath());
        PairingEnvelope pair=EnrollmentStore.open(lab);
        require(pair!=null,"authenticated pairing missing");
        try{
            long expiry=pair.expiresMs;
            java.security.cert.X509Certificate certificate=(java.security.cert.X509Certificate)
                java.security.cert.CertificateFactory.getInstance("X.509").generateCertificate(
                    new java.io.ByteArrayInputStream(pair.certificate()));
            certificate.checkValidity(new java.util.Date(expiry));
            require(certificate.getNotAfter().getTime()>expiry,"certificate should outlive pairing");
            pair.requireActiveAt(expiry-1);
            boolean expired=false;
            try{SyncStore.refresh(lab,null,null,()->expiry);}catch(PairingEnvelope.Expired expected){expired=true;}
            require(expired,"expired refresh reached non-expiry path");
            SyncStore.Snapshot dummy=new SyncStore.Snapshot("2|0.10000000|1",pair.recipient,"",new byte[0],
                new byte[0],"",pair.certificate(),pair.host,expiry);
            expired=false;
            try{SyncStore.submit(lab,dummy,pending,()->expiry);}catch(PairingEnvelope.Expired expected){expired=true;}
            require(expired,"expired submit reached non-expiry path");
            require(!pending.exists()&&!cursor.exists()&&!attempt.exists()&&!plan.exists(),"expired operation mutated state");
            require(Arrays.equals(priorPairing,Files.readAllBytes(pairingRecord.toPath())),"expiry changed encrypted pairing");
            require(EnrollmentStore.locked(lab),"expiry unlocked re-enrollment");
            result.putString("expiry_state","TRIDENT_ANDROID_EXPIRED_PAIRING_NETWORK_BLOCKED");
        }finally{pair.clearToken();}
    }
}
""")
print("TRIDENT_COMPOSABLE_PAIRING_EXPIRY_GENERATED")
