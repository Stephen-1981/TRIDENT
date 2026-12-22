// Full proof collection benchmark for one disposable regtest transaction.
// Every claim is constructed by pinned upstream APIs; no witness export,
// remote prover, public transaction export or chain broadcast.
mod full_proof {
    use super::{ConsensusRuleSet, Network, ProofCollection, Proof, Transaction, TransactionProof};
    use neptune_consensus::proof_abstractions::SecretWitness;
    use neptune_consensus::transaction::primitive_witness::PrimitiveWitness;
    use neptune_consensus::transaction::validity::{
        removal_records_integrity::RemovalRecordsIntegrityWitness,
        collect_lock_scripts::CollectLockScriptsWitness,
        kernel_to_outputs::KernelToOutputsWitness,
        collect_type_scripts::CollectTypeScriptsWitness,
    };
    use tasm_lib::triton_vm::{self, prelude::{Claim,Program,NonDeterminism,BFieldElement}, stark::Stark, vm::VM};
    const TRACE_CAP: usize = 32768;
    const MIN_AVAILABLE_KIB:u64=1_500_000;
    fn peak_kib()->u64 {
        std::fs::read_to_string("/proc/self/status").ok()
            .and_then(|s|s.lines().find_map(|l|l.strip_prefix("VmHWM:").and_then(|v|v.split_whitespace().next()).and_then(|v|v.parse::<u64>().ok())))
            .unwrap_or(0)
    }
    fn available_kib()->u64 {
        std::fs::read_to_string("/proc/meminfo").ok()
            .and_then(|s|s.lines().find_map(|l|l.strip_prefix("MemAvailable:").and_then(|v|v.split_whitespace().next()).and_then(|v|v.parse::<u64>().ok())))
            .unwrap_or(0)
    }
    fn one(label:&str,program:Program,claim:Claim,nd:NonDeterminism)->Option<Proof>{
        assert_eq!(claim.program_digest,program.hash());
        assert!(!claim.input.is_empty());
        println!("TRIDENT_FULL_PROOF_COMPONENT_START={label}");
        let started=std::time::Instant::now();
        let (trace,_)=VM::trace_execution(program,(&claim.input).into(),nd).expect("local transaction trace");
        let height=trace.padded_height();
        println!("TRIDENT_FULL_PROOF_COMPONENT_HEIGHT={label}:{height}");
        if height>TRACE_CAP{
            println!("TRIDENT_FULL_PROOF_TRACE_CAP_REACHED={label}:{height}");
            return None
        }
        let available=available_kib();
        println!("TRIDENT_FULL_PROOF_PRE_PROVE_MEMORY={label}:{available}:{}",peak_kib());
        if available<MIN_AVAILABLE_KIB{
            println!("TRIDENT_FULL_PROOF_MEMORY_CAP_REACHED={label}:{available}");
            return None
        }
        let proof=Stark::default().prove(&claim,&trace).expect("local genuine STARK");
        drop(trace);
        assert!(triton_vm::verify(Stark::default(),&claim,&proof));
        let mut wrong=claim.clone();wrong.input[0]+=BFieldElement::new(1);
        assert!(!triton_vm::verify(Stark::default(),&wrong,&proof));
        let standard=Proof::from(proof);
        assert!(standard.is_standard()&&!standard.is_mock());
        println!("TRIDENT_FULL_PROOF_COMPONENT_VERIFIED={label}:{}:{}:{}",started.elapsed().as_millis(),standard.0.len(),peak_kib());
        Some(standard)
    }
    fn from_witness(label:&str,claim:Claim,secret:impl SecretWitness)->Option<Proof>{
        let program=secret.program();
        let nd=secret.nondeterminism();
        assert_eq!(secret.standard_input().individual_tokens,claim.input);
        assert_eq!(secret.output(),claim.output);
        one(label,program,claim,nd)
    }
    pub async fn run(witness:&PrimitiveWitness,consensus:ConsensusRuleSet){
        let started=std::time::Instant::now();
        // Metadata only: initialize with INVALID mocks so an omitted replacement
        // can never pass. All slots must be overwritten with standard STARKs.
        let mut pc=ProofCollection::produce_mock(witness,false);
        let required=pc.num_proofs();
        assert!(required>=6&&required<=8);
        println!("TRIDENT_FULL_PROOF_REQUIRED_COMPONENTS={required}");
        macro_rules! prove_or_stop {
            ($expr:expr)=>{match $expr{Some(p)=>p,None=>{
                println!("TRIDENT_ANDROID_FULL_PROOF_RESOURCE_BOUND");
                return
            }}};
        }
        pc.removal_records_integrity=prove_or_stop!(from_witness("removal",pc.removal_records_integrity_claim(consensus),
            RemovalRecordsIntegrityWitness::from(witness)));
        pc.collect_lock_scripts=prove_or_stop!(from_witness("collect_locks",pc.collect_lock_scripts_claim(consensus),
            CollectLockScriptsWitness::from(witness)));
        pc.kernel_to_outputs=prove_or_stop!(from_witness("outputs",pc.kernel_to_outputs_claim(consensus),
            KernelToOutputsWitness::from(witness)));
        pc.collect_type_scripts=prove_or_stop!(from_witness("collect_types",pc.collect_type_scripts_claim(consensus),
            CollectTypeScriptsWitness::from(witness)));
        let locks=pc.lock_script_claims(consensus);
        assert_eq!(locks.len(),witness.lock_scripts_and_witnesses.len());
        for (i,(claim,script)) in locks.into_iter().zip(&witness.lock_scripts_and_witnesses).enumerate(){
            pc.lock_scripts_halt[i]=prove_or_stop!(one("lock",script.program.clone(),claim,script.nondeterminism()));
        }
        let types=pc.type_script_claims(consensus);
        assert_eq!(types.len(),witness.type_scripts_and_witnesses.len());
        for (i,(claim,script)) in types.into_iter().zip(&witness.type_scripts_and_witnesses).enumerate(){
            pc.type_scripts_halt[i]=prove_or_stop!(one("type",script.program.clone(),claim,script.nondeterminism()));
        }
        assert_eq!(pc.num_proofs(),required);
        assert!([&pc.removal_records_integrity,&pc.collect_lock_scripts,&pc.kernel_to_outputs,&pc.collect_type_scripts]
            .into_iter().chain(pc.lock_scripts_halt.iter()).chain(pc.type_scripts_halt.iter()).all(|p|p.is_standard()));
        // Testnet enum selects the actual verifier, NOT a live network. Regtest
        // itself deliberately accepts only mock proofs. No node or RPC is used.
        let strict=Network::Testnet(0);
        assert!(!strict.use_mock_proof());
        let tx=Transaction{kernel:witness.kernel.clone(),proof:TransactionProof::ProofCollection(pc.clone())};
        assert!(tx.is_valid(strict,consensus).await);
        let mut omitted=pc.clone();omitted.lock_scripts_halt.clear();
        let bad=Transaction{kernel:witness.kernel.clone(),proof:TransactionProof::ProofCollection(omitted)};
        assert!(!bad.is_valid(strict,consensus).await);
        let mut mixed=pc;mixed.collect_lock_scripts=Proof::valid_mock();
        let bad=Transaction{kernel:witness.kernel.clone(),proof:TransactionProof::ProofCollection(mixed)};
        assert!(!bad.is_valid(strict,consensus).await);
        println!("TRIDENT_ANDROID_GENUINE_FULL_COLLECTION_VERIFIED");
        println!("TRIDENT_ANDROID_FULL_COLLECTION_ELAPSED_MS={}",started.elapsed().as_millis());
        println!("TRIDENT_ANDROID_FULL_COLLECTION_PEAK_KIB={}",peak_kib());
    }
}
