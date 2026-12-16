//! Yuno's platform-independent playback policy. No account cookies cross the JNI boundary.
mod commands;
mod services;

use jni::{
    objects::{JClass, JString},
    sys::{jlong, jstring},
    JNIEnv,
};

fn request(operation: &str, input: &str) -> Option<String> {
    match operation {
        "sponsor-url" => services::url(input),
        "sponsor-segments" => services::segments(input),
        "storyboard" => services::storyboard(input),
        "audio" => services::audio(input),
        "downloads" => services::downloads(input),
        "command" => commands::classify(input),
        _ => None,
    }
}

#[no_mangle]
pub extern "system" fn Java_com_yuno_core_YunoCore_request(
    mut env: JNIEnv,
    _: JClass,
    operation: JString,
    input: JString,
) -> jstring {
    std::panic::catch_unwind(std::panic::AssertUnwindSafe(|| {
        let op: String = env.get_string(&operation).ok()?.into();
        let data: String = env.get_string(&input).ok()?.into();
        env.new_string(request(&op, &data)?)
            .ok()
            .map(|s| s.into_raw())
    }))
    .ok()
    .flatten()
    .unwrap_or(std::ptr::null_mut())
}

fn seek(position: i64, delta: i64, duration: i64) -> i64 {
    if duration <= 0 {
        return -1;
    }
    position.saturating_add(delta).clamp(0, duration)
}

#[no_mangle]
pub extern "system" fn Java_com_yuno_core_YunoCore_seek(
    _: JNIEnv,
    _: JClass,
    pos: jlong,
    delta: jlong,
    duration: jlong,
) -> jlong {
    seek(pos, delta, duration)
}

#[test]
fn bounded_seek() {
    assert_eq!(seek(2000, -10000, 90000), 0);
    assert_eq!(seek(89000, 10000, 90000), 90000);
    assert_eq!(seek(1, i64::MAX, 90000), 90000);
    assert_eq!(seek(10000, 5000, -1), -1);
}

// Delivery plan shared by playback and the next-video prebuilder.
fn delivery(f: i32) -> i32 {
    let has = |bit| f & (1i32 << bit) != 0;
    let live = has(0);
    if live && (has(1) || has(2)) {
        return if has(1) && !(has(3) && has(2)) { 1 } else { 2 };
    }
    let legacy = has(4) && has(5);
    if !legacy && (!live || has(6)) {
        if has(7) {
            return if has(8) { 4 } else { 3 };
        }
        if has(9) {
            return 5;
        }
    }
    if has(10) && !legacy {
        6
    } else if has(5) {
        7
    } else {
        0
    }
}

#[no_mangle]
pub extern "system" fn Java_com_yuno_core_YunoCore_route(_: JNIEnv, _: JClass, flags: i32) -> i32 {
    delivery(flags)
}
#[test]
fn delivery_priorities() {
    for (flags, expected) in [
        (0, 0),
        (7, 1),
        (15, 2),
        (1 | 128, 0),
        (65 | 128, 3),
        (128 | 256, 4),
        (512 | 1024, 5),
        (1024 | 32, 6),
        (16 | 32 | 1024 | 128, 7),
    ] {
        assert_eq!(delivery(flags), expected);
    }
}
