// CI-only restoration. A mnemonic has no network bit: do NOT use this as an
// arbitrary real-wallet importer. Only fixture-bound disposable addresses.
#[unsafe(no_mangle)]
pub extern "system" fn Java_org_lionshare_trident_walletlab_WalletLab_nativeRestoreFixtureSeed<'local>(
    mut unowned:jni::EnvUnowned<'local>,_class:jni::objects::JClass<'local>,
    entered:jni::objects::JByteArray<'local>,expected:jni::objects::JByteArray<'local>,
    out:jni::objects::JByteArray<'local>
)->u8{
    use zeroize::Zeroizing;
    std::panic::set_hook(Box::new(|_|eprintln!("Native disposable restoration check failed")));
    unowned.with_env(|env|->jni::errors::Result<_>{
        if !cfg!(target_os="android")||entered.len(env)?==0||entered.len(env)?>256||expected.len(env)?>4096||out.len(env)?!=24{return Ok(0u8)}
        out.set_region(env,0,&[0i8;24])?;
        let mut input=Zeroizing::new(vec![0i8;entered.len(env)?]);entered.get_region(env,0,&mut input[..])?;
        let bytes=Zeroizing::new(input.iter().map(|&v|v as u8).collect::<Vec<_>>());
        let Ok(text)=std::str::from_utf8(&bytes) else{return Ok(0u8)};
        if text.split(' ').count()!=18||!text.split(' ').all(|w|!w.is_empty()&&w.bytes().all(|b|b.is_ascii_lowercase())){return Ok(0u8)}
        let Ok(mut material)=SecretKeyMaterial::from_phrase(text.split(' ')) else{return Ok(0u8)};
        // from_phrase reduces coefficients to field elements; reject noncanonical
        // aliases by an exact roundtrip before any seed is returned.
        let mut words=material.to_phrase();
        let canonical=Zeroizing::new(words.join(" "));words.zeroize();
        if canonical.as_bytes()!=text.as_bytes(){material.zeroize();return Ok(0u8)}
        let mut seed=Zeroizing::new([0i8;24]);
        for (i,coeff) in material.0.coefficients.iter().enumerate(){
            for (j,b) in coeff.value().to_le_bytes().iter().enumerate(){seed[8*i+j]=*b as i8;}
        }
        if *seed==[0;24]{material.zeroize();return Ok(0u8)}
        let entropy=WalletEntropy::new(material);material.zeroize();
        let addr=entropy.nth_receiving_address(0,KeyType::Generation);
        let mut expected_bytes=vec![0i8;expected.len(env)?];expected.get_region(env,0,&mut expected_bytes)?;
        let public=expected_bytes.iter().map(|&v|v as u8).collect::<Vec<_>>();
        let Ok(public)=std::str::from_utf8(&public) else{return Ok(0u8)};
        if !addr.to_display_bech32m(Network::RegTest).is_ok_and(|s|s==public)||
            ReceivingAddress::from_bech32m(public,Network::Main).is_ok(){return Ok(0u8)}
        out.set_region(env,0,&seed[..])?;
        Ok(1u8)
    }).resolve::<jni::errors::ThrowRuntimeExAndDefault>()
}
