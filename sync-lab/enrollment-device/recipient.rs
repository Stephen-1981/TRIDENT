#[unsafe(no_mangle)]
pub extern "system" fn Java_org_lionshare_trident_walletlab_WalletLab_nativeValidateTestRecipient<'local>(
    mut unowned:jni::EnvUnowned<'local>,_class:jni::objects::JClass<'local>,recipient:jni::objects::JByteArray<'local>
)->u8{
    unowned.with_env(|env|->jni::errors::Result<_>{
        if !cfg!(target_os="android")||recipient.len(env)?>4096{return Ok(0u8)}
        let mut bytes=vec![0i8;recipient.len(env)?];recipient.get_region(env,0,&mut bytes)?;
        let raw=bytes.iter().map(|&x|x as u8).collect::<Vec<_>>();
        let Ok(text)=std::str::from_utf8(&raw) else{return Ok(0u8)};
        let Ok(address)=ReceivingAddress::from_bech32m(text,Network::RegTest) else{return Ok(0u8)};
        Ok(u8::from(address.to_display_bech32m(Network::RegTest).is_ok_and(|s|s==text)
            &&ReceivingAddress::from_bech32m(text,Network::Main).is_err()))
    }).resolve::<jni::errors::ThrowRuntimeExAndDefault>()
}
