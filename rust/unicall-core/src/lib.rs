pub mod dialer;

use jni::objects::{JClass, JString};
use jni::sys::{jint, jlong, jstring};
use jni::JNIEnv;

#[no_mangle]
pub extern "system" fn Java_com_smarak_core_rust_UnicallNative_normalizePhone(
    mut env: JNIEnv,
    _class: JClass,
    raw: JString,
) -> jstring {
    let s: String = env.get_string(&raw).map(Into::into).unwrap_or_default();
    let out = dialer::normalize_phone(&s);
    env.new_string(out).expect("string alloc").into_raw()
}

#[no_mangle]
pub extern "system" fn Java_com_smarak_core_rust_UnicallNative_toT9Digits(
    mut env: JNIEnv,
    _class: JClass,
    name: JString,
) -> jstring {
    let s: String = env.get_string(&name).map(Into::into).unwrap_or_default();
    let out = dialer::name_to_t9(&s);
    env.new_string(out).expect("string alloc").into_raw()
}

#[no_mangle]
pub extern "system" fn Java_com_smarak_core_rust_UnicallNative_scoreContactMatch(
    mut env: JNIEnv,
    _class: JClass,
    name: JString,
    number: JString,
    query: JString,
) -> jint {
    let n: String = env.get_string(&name).map(Into::into).unwrap_or_default();
    let p: String = env.get_string(&number).map(Into::into).unwrap_or_default();
    let q: String = env.get_string(&query).map(Into::into).unwrap_or_default();
    dialer::score_contact_match(&n, &p, &q)
}

#[no_mangle]
pub extern "system" fn Java_com_smarak_core_rust_UnicallNative_formatPhoneDisplay(
    mut env: JNIEnv,
    _class: JClass,
    raw: JString,
) -> jstring {
    let s: String = env.get_string(&raw).map(Into::into).unwrap_or_default();
    let out = dialer::format_phone_display(&s);
    env.new_string(out).expect("string alloc").into_raw()
}

#[no_mangle]
pub extern "system" fn Java_com_smarak_core_rust_UnicallNative_formatCallDuration(
    env: JNIEnv,
    _class: JClass,
    seconds: jlong,
) -> jstring {
    let out = dialer::format_call_duration(seconds);
    env.new_string(out).expect("string alloc").into_raw()
}
