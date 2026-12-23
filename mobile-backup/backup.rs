// Disposable test-wallet backup interface. No production phrases accepted.
// Phrase is displayed in the secure native Activity; only an explicit disposable-test copy goes to the OS clipboard. Never logged.
fn lab_material_from_bytes(raw:&[i8;24])->Option<SecretKeyMaterial>{
    use tasm_lib::triton_vm::prelude::{BFieldElement,XFieldElement};
    use zeroize::Zeroizing;
    let mut coefficients=Zeroizing::new([0u64;3]);
    for (i,word) in coefficients.iter_mut().enumerate(){
        let mut bytes=Zeroizing::new([0u8;8]);
        for (n,b) in bytes.iter_mut().enumerate(){*b=raw[i*8+n] as u8;}
        *word=u64::from_le_bytes(*bytes);
    }
    if *coefficients==[0;3]||coefficients.iter().any(|&n|n>=0xffff_ffff_0000_0001){return None}
    Some(SecretKeyMaterial(XFieldElement::new((*coefficients).map(BFieldElement::new))))
}
#[unsafe(no_mangle)]
pub extern "system" fn Java_org_lionshare_trident_walletlab_WalletLab_nativeBackupPhrase<'local>(
    mut unowned:jni::EnvUnowned<'local>,_class:jni::objects::JClass<'local>,seed:jni::objects::JByteArray<'local>
)->jni::objects::JString<'local>{
    use jni::objects::JString;
    use zeroize::Zeroizing;
    std::panic::set_hook(Box::new(|_|eprintln!("Native disposable backup check failed")));
    unowned.with_env(|env| -> jni::errors::Result<_>{
        if !cfg!(target_os="android")||seed.len(env)?!=24{return JString::from_str(env,"")}
        let mut raw=Zeroizing::new([0i8;24]);seed.get_region(env,0,&mut raw[..])?;
        let Some(mut material)=lab_material_from_bytes(&raw) else{return JString::from_str(env,"")};
        let mut words=material.to_phrase();material.zeroize();
        if words.len()!=18{words.zeroize();return JString::from_str(env,"")}
        let phrase=Zeroizing::new(words.join(" "));words.zeroize();
        JString::from_str(env,phrase.as_str())
    }).resolve::<jni::errors::ThrowRuntimeExAndDefault>()
}
#[unsafe(no_mangle)]
pub extern "system" fn Java_org_lionshare_trident_walletlab_WalletLab_nativeVerifyBackupPhrase<'local>(
    mut unowned:jni::EnvUnowned<'local>,_class:jni::objects::JClass<'local>,seed:jni::objects::JByteArray<'local>,
    entered:jni::objects::JByteArray<'local>
)->u8{
    use zeroize::Zeroizing;
    std::panic::set_hook(Box::new(|_|eprintln!("Native disposable backup check failed")));
    unowned.with_env(|env| -> jni::errors::Result<_>{
        if !cfg!(target_os="android")||seed.len(env)?!=24||entered.len(env)?>256{return Ok(0u8)}
        let mut raw=Zeroizing::new([0i8;24]);seed.get_region(env,0,&mut raw[..])?;
        let Some(mut material)=lab_material_from_bytes(&raw) else{return Ok(0u8)};
        let mut expected_words=material.to_phrase();
        let expected=Zeroizing::new(expected_words.join(" "));expected_words.zeroize();
        let mut supplied=Zeroizing::new(vec![0i8;entered.len(env)?]);entered.get_region(env,0,&mut supplied[..])?;
        let supplied_bytes=Zeroizing::new(supplied.iter().map(|&b|b as u8).collect::<Vec<_>>());
        // Deliberately reject every phrase except this app's own generated test
        // wallet BEFORE parsing or deriving. No import of any real wallet.
        if supplied_bytes.as_slice()!=expected.as_bytes(){material.zeroize();return Ok(0u8)}
        let Ok(text)=std::str::from_utf8(&supplied_bytes) else{material.zeroize();return Ok(0u8)};
        let recovered=SecretKeyMaterial::from_phrase(text.split(' '));
        let Ok(mut recovered)=recovered else{material.zeroize();return Ok(0u8)};
        let exact=recovered==material;
        let original=WalletEntropy::new(material);material.zeroize();
        let restoration=WalletEntropy::new(recovered);recovered.zeroize();
        let first=original.nth_receiving_address(0,KeyType::Generation);
        let later=original.nth_receiving_address(7,KeyType::Generation);
        Ok(u8::from(exact&&first!=later&&first==restoration.nth_receiving_address(0,KeyType::Generation)&&
            later==restoration.nth_receiving_address(7,KeyType::Generation)))
    }).resolve::<jni::errors::ThrowRuntimeExAndDefault>()
}
