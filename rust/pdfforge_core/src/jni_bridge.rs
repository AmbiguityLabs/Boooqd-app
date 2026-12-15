use crate::model::CompressionConfig;
use crate::pdf::triage;
use crate::pipeline;
use jni::objects::{GlobalRef, JClass, JObject, JString, JValue};
use jni::sys::jstring;
use jni::{JNIEnv, JavaVM};
use serde::Serialize;
use std::path::Path;
use std::sync::Arc;

#[derive(Serialize)]
struct FfiEnvelope<T: Serialize> {
    ok: bool,
    #[serde(skip_serializing_if = "Option::is_none")]
    data: Option<T>,
    #[serde(skip_serializing_if = "Option::is_none")]
    error: Option<String>,
}

fn to_envelope_json<T: Serialize>(res: Result<T, String>) -> String {
    let env = match res {
        Ok(data) => FfiEnvelope {
            ok: true,
            data: Some(data),
            error: None,
        },
        Err(err) => FfiEnvelope {
            ok: false,
            data: None,
            error: Some(err),
        },
    };
    serde_json::to_string(&env)
        .unwrap_or_else(|_| r#"{"ok":false,"error":"JSON serialization failure"}"#.to_string())
}

fn return_jstring(env: &mut JNIEnv, text: &str) -> jstring {
    env.new_string(text)
        .map(|s| s.into_raw())
        .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_com_example_engine_rust_NativeRustPdfBridge_nativeEngineVersion(
    mut env: JNIEnv,
    _class: JClass,
) -> jstring {
    let info = format!("{}|{}", pipeline::ENGINE_NAME, pipeline::ENGINE_VERSION);
    return_jstring(&mut env, &info)
}

#[no_mangle]
pub extern "system" fn Java_com_example_engine_rust_NativeRustPdfBridge_nativeAnalyzePdf(
    mut env: JNIEnv,
    _class: JClass,
    input_path: JString,
    display_name: JString,
) -> jstring {
    let input_str: String = match env.get_string(&input_path) {
        Ok(s) => s.into(),
        Err(e) => {
            let err = to_envelope_json::<()>(Err(format!("Invalid inputPath JNI string: {}", e)));
            return return_jstring(&mut env, &err);
        }
    };
    let name_str: String = match env.get_string(&display_name) {
        Ok(s) => s.into(),
        Err(e) => {
            let err = to_envelope_json::<()>(Err(format!("Invalid displayName JNI string: {}", e)));
            return return_jstring(&mut env, &err);
        }
    };

    let result = triage::analyze_file(Path::new(&input_str), &name_str);
    let json = to_envelope_json(result);
    return_jstring(&mut env, &json)
}

struct JniProgressBridge {
    vm: JavaVM,
    callback_ref: GlobalRef,
}

impl JniProgressBridge {
    fn emit(&self, json: &str) {
        if let Ok(mut env) = self.vm.attach_current_thread() {
            if let Ok(j_str) = env.new_string(json) {
                let _ = env.call_method(
                    self.callback_ref.as_obj(),
                    "onProgressJson",
                    "(Ljava/lang/String;)V",
                    &[JValue::Object(&j_str)],
                );
                let _ = env.exception_clear();
            }
        }
    }
}

#[no_mangle]
pub extern "system" fn Java_com_example_engine_rust_NativeRustPdfBridge_nativeCompressPdf(
    mut env: JNIEnv,
    _class: JClass,
    input_path: JString,
    display_name: JString,
    output_path: JString,
    config_json: JString,
    progress_callback: JObject,
) -> jstring {
    let input_str: String = match env.get_string(&input_path) {
        Ok(s) => s.into(),
        Err(e) => {
            let err = to_envelope_json::<()>(Err(format!("Invalid inputPath: {}", e)));
            return return_jstring(&mut env, &err);
        }
    };
    let name_str: String = match env.get_string(&display_name) {
        Ok(s) => s.into(),
        Err(e) => {
            let err = to_envelope_json::<()>(Err(format!("Invalid displayName: {}", e)));
            return return_jstring(&mut env, &err);
        }
    };
    let output_str: String = match env.get_string(&output_path) {
        Ok(s) => s.into(),
        Err(e) => {
            let err = to_envelope_json::<()>(Err(format!("Invalid outputPath: {}", e)));
            return return_jstring(&mut env, &err);
        }
    };
    let cfg_str: String = match env.get_string(&config_json) {
        Ok(s) => s.into(),
        Err(e) => {
            let err = to_envelope_json::<()>(Err(format!("Invalid configJson: {}", e)));
            return return_jstring(&mut env, &err);
        }
    };

    let config: CompressionConfig = match serde_json::from_str(&cfg_str) {
        Ok(c) => c,
        Err(e) => {
            let err = to_envelope_json::<()>(Err(format!("Failed to parse CompressionConfig JSON: {}", e)));
            return return_jstring(&mut env, &err);
        }
    };

    let bridge: Option<Arc<JniProgressBridge>> = if !progress_callback.is_null() {
        match (env.get_java_vm(), env.new_global_ref(&progress_callback)) {
            (Ok(vm), Ok(callback_ref)) => Some(Arc::new(JniProgressBridge { vm, callback_ref })),
            _ => None,
        }
    } else {
        None
    };

    let result = pipeline::compress_pdf(
        Path::new(&input_str),
        &name_str,
        Path::new(&output_str),
        &config,
        move |prog| {
            if let Some(ref b) = bridge {
                if let Ok(json) = serde_json::to_string(&prog) {
                    b.emit(&json);
                }
            }
        },
    );

    let json = to_envelope_json(result);
    return_jstring(&mut env, &json)
}
