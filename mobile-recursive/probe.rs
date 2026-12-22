    // The recursive program's witness is only public proofs; never export
    // the original wallet witness or allocate an unmeasured proving trace.
    fn recursive_probe(pc:ProofCollection,consensus:ConsensusRuleSet){
        use neptune_consensus::transaction::validity::single_proof::SingleProofWitness;
        use tasm_lib::triton_vm::vm::VMState;
        const CYCLE_CAP:u32=4_000_000;
        let started=std::time::Instant::now();
        let witness=SingleProofWitness::from_collection(pc);
        let claim=witness.claim(consensus);
        let program=witness.program(consensus);
        assert_eq!(claim.program_digest,program.hash());
        let available=available_kib();
        println!("TRIDENT_RECURSIVE_VM_PRE_MEMORY={available}");
        if available<MIN_AVAILABLE_KIB{
            println!("TRIDENT_RECURSIVE_VM_MEMORY_BOUND");
            return
        }
        let mut state=VMState::new(program.clone(),witness.standard_input(),witness.nondeterminism(consensus));
        while !state.halting&&state.cycle_count<CYCLE_CAP {
            state.step().expect("recursive public verifier execution");
        }
        let cycles=state.cycle_count;
        println!("TRIDENT_RECURSIVE_VM_CYCLES={cycles}");
        println!("TRIDENT_RECURSIVE_VM_PROCESSOR_PADDED_LOWER_BOUND={}",cycles.next_power_of_two());
        println!("TRIDENT_RECURSIVE_VM_ELAPSED_MS={}",started.elapsed().as_millis());
        println!("TRIDENT_RECURSIVE_VM_PEAK_KIB={}",peak_kib());
        if !state.halting{
            println!("TRIDENT_RECURSIVE_VM_CYCLE_BOUND");
            return
        }
        assert_eq!(state.public_output,claim.output);
        assert!(state.public_input.is_empty());
        drop(state);
        // The actual recursive program must reject a different kernel digest.
        let mut altered=claim.input.clone();altered[0]+=BFieldElement::new(1);
        let mut negative=VMState::new(program,altered.into(),witness.nondeterminism(consensus));
        let mut rejected=false;
        while !negative.halting&&negative.cycle_count<CYCLE_CAP {
            if negative.step().is_err(){rejected=true;break}
        }
        assert!(rejected);
        println!("TRIDENT_RECURSIVE_VM_HALTED_AND_WRONG_KERNEL_REJECTED");
        // No real recursive STARK is claimed: only the VM execution and
        // cycle-derived processor lower bound were measured.
    }
