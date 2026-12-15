//! Panic-safe JNI bridge exposing `boooqd_core` v2.0 to `com.example.openshelf.core.BoooqdNativeCore`.

use std::panic::catch_unwind;
use std::path::Path;

use jni::objects::{JClass, JString};
use jni::sys::{jint, jstring};
use jni::JNIEnv;

use crate::catalog::{aggregate_authors_tsv, rank_catalog_tsv};
use crate::pdf_probe::{probe_and_hash_pdf_file, probe_pdf_file};
use crate::search::{query_global_index, rebuild_global_index};

const MAX_TSV_INPUT_BYTES: usize = 8 * 1024 * 1024; // 8 MB safety bound

fn to_jstring(env: &mut JNIEnv, s: &str) -> jstring {
    env.new_string(s)
        .map(|js| js.into_raw())
        .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_com_example_openshelf_core_BoooqdNativeCore_nativeEngineInfo(
    mut env: JNIEnv,
    _class: JClass,
) -> jstring {
    let out = catch_unwind(|| {
        format!(
            "boooqd-rust-core/2.0 ({}-{} • Arena+Bitset+FxHash+SinglePassSHA256)",
            std::env::consts::ARCH,
            std::env::consts::OS
        )
    })
    .unwrap_or_else(|_| "boooqd-rust-core/2.0".to_string());
    to_jstring(&mut env, &out)
}

#[no_mangle]
pub extern "system" fn Java_com_example_openshelf_core_BoooqdNativeCore_nativeRebuildSearchIndex(
    mut env: JNIEnv,
    _class: JClass,
    tsv_input: JString,
) -> jint {
    let raw: String = match env.get_string(&tsv_input) {
        Ok(s) => s.into(),
        Err(_) => return -1,
    };
    if raw.len() > MAX_TSV_INPUT_BYTES {
        return -2;
    }
    catch_unwind(|| rebuild_global_index(&raw) as jint).unwrap_or(-1)
}

#[no_mangle]
pub extern "system" fn Java_com_example_openshelf_core_BoooqdNativeCore_nativeSearchBooks(
    mut env: JNIEnv,
    _class: JClass,
    query: JString,
    limit: jint,
) -> jstring {
    let q: String = match env.get_string(&query) {
        Ok(s) => s.into(),
        Err(_) => return to_jstring(&mut env, ""),
    };
    let clamped_limit = limit.clamp(1, 100) as usize;
    let joined = catch_unwind(|| query_global_index(&q, clamped_limit).join("\n"))
        .unwrap_or_default();
    to_jstring(&mut env, &joined)
}

#[no_mangle]
pub extern "system" fn Java_com_example_openshelf_core_BoooqdNativeCore_nativeProbePdfFile(
    mut env: JNIEnv,
    _class: JClass,
    file_path: JString,
) -> jstring {
    let path_str: String = match env.get_string(&file_path) {
        Ok(s) => s.into(),
        Err(_) => return to_jstring(&mut env, "0|0|0|0|0|0|0"),
    };
    let wire = catch_unwind(|| {
        probe_pdf_file(Path::new(&path_str))
            .map(|r| r.to_wire_string())
            .unwrap_or_else(|_| "0|0|0|0|0|0|0".to_string())
    })
    .unwrap_or_else(|_| "0|0|0|0|0|0|0".to_string());
    to_jstring(&mut env, &wire)
}

#[no_mangle]
pub extern "system" fn Java_com_example_openshelf_core_BoooqdNativeCore_nativeProbeAndHashPdfFile(
    mut env: JNIEnv,
    _class: JClass,
    file_path: JString,
) -> jstring {
    let path_str: String = match env.get_string(&file_path) {
        Ok(s) => s.into(),
        Err(_) => return to_jstring(&mut env, "0|0|0|0|0|0|0||"),
    };
    let wire = catch_unwind(|| {
        probe_and_hash_pdf_file(Path::new(&path_str))
            .map(|r| r.to_full_wire_string())
            .unwrap_or_else(|_| "0|0|0|0|0|0|0||".to_string())
    })
    .unwrap_or_else(|_| "0|0|0|0|0|0|0||".to_string());
    to_jstring(&mut env, &wire)
}

#[no_mangle]
pub extern "system" fn Java_com_example_openshelf_core_BoooqdNativeCore_nativeRankCatalog(
    mut env: JNIEnv,
    _class: JClass,
    tsv_input: JString,
) -> jstring {
    let raw: String = match env.get_string(&tsv_input) {
        Ok(s) => s.into(),
        Err(_) => return to_jstring(&mut env, ""),
    };
    if raw.len() > MAX_TSV_INPUT_BYTES {
        return to_jstring(&mut env, "");
    }
    let joined = catch_unwind(|| rank_catalog_tsv(&raw).join("\n")).unwrap_or_default();
    to_jstring(&mut env, &joined)
}

#[no_mangle]
pub extern "system" fn Java_com_example_openshelf_core_BoooqdNativeCore_nativeAggregateAuthors(
    mut env: JNIEnv,
    _class: JClass,
    tsv_input: JString,
) -> jstring {
    let raw: String = match env.get_string(&tsv_input) {
        Ok(s) => s.into(),
        Err(_) => return to_jstring(&mut env, ""),
    };
    if raw.len() > MAX_TSV_INPUT_BYTES {
        return to_jstring(&mut env, "");
    }
    let out = catch_unwind(|| aggregate_authors_tsv(&raw)).unwrap_or_default();
    to_jstring(&mut env, &out)
}
