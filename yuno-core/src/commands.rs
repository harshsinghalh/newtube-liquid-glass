//! Small on-device text intent classifier. Nearest examples over weighted word and character
//! n-gram features. Abstain on ambiguity, and parse numeric arguments separately with bounds.
use std::collections::HashMap;
use std::sync::OnceLock;

const EXAMPLES:&[(&str,&str)]=&[
    ("play","play|resume|continue|start playing|play the video|resume playback|keep playing"),
    ("pause","pause|pause playback|pause the video|stop playing|stop the video|hold on"),
    ("next","next|next video|play the next video|skip this video"),
    ("previous","previous|previous video|go to the previous video|last video"),
    ("forward:10000","skip ahead|forward|fast forward|go forward|jump ahead"),
    ("back:10000","rewind|go back|back|jump back|skip back"),
    ("cc","subtitles on|show subtitles|turn on subtitles|enable captions|turn captions on|turn on captions|captions on|show captions|enable subtitles"),
    ("no_cc","subtitles off|hide subtitles|turn off subtitles|disable captions|turn captions off|turn off captions|captions off|hide captions|disable subtitles"),
    ("louder","louder|volume up|increase volume|turn it up|raise the volume|make it louder"),
    ("quieter","quieter|volume down|decrease volume|turn it down|lower the volume|make it quieter"),
    ("mute","mute|mute audio|mute sound|mute the video|silence"),
    ("unmute","unmute|restore sound|unmute audio|unmute the video"),
    ("speed:1","normal speed|reset speed|regular speed"),
    ("speed:2","double speed|twice as fast|double playback speed"),
    ("speed:0.5","half speed|slow motion"),
    ("speed","speed|playback speed|change speed"),
    ("quality","quality|change video quality|resolution|video quality"),
    ("audio","audio tracks|change language|audio language|change audio|dubbed audio"),
    ("eq","equalizer|sound settings|open equalizer|audio effects"),
    ("skip","skip sponsor|skip the sponsor|skip ad|skip ads|skip sponsorship|skip segment"),
    ("chapters","chapters|open chapters|show chapters|chapter list"),
    ("pip","picture in picture|mini window|pip"),
    ("fullscreen","full screen|fullscreen|go fullscreen"),
];
type Features = HashMap<String, f32>;
fn features(s: &str) -> Features {
    let mut v = Features::new();
    for word in s.split_whitespace() {
        v.insert(word.to_owned(), 2.8);
        for tri in format!("^{word}$").as_bytes().windows(3) {
            v.insert(format!("#{}", String::from_utf8_lossy(tri)), 1.);
        }
    }
    let norm = v.values().map(|x| x * x).sum::<f32>().sqrt().max(1.);
    v.values_mut().for_each(|x| *x /= norm);
    v
}
type Model = Vec<(&'static str, Vec<Features>)>;
fn model() -> &'static Model {
    static DATA: OnceLock<Model> = OnceLock::new();
    DATA.get_or_init(|| {
        EXAMPLES
            .iter()
            .map(|(k, v)| (*k, v.split('|').map(features).collect()))
            .collect()
    })
}
pub fn classify(input: &str) -> Option<String> {
    if input.is_empty() || input.len() > 160 || !input.is_ascii() {
        return None;
    }
    let s = input
        .trim()
        .trim_end_matches(['.', '!', '?'])
        .to_ascii_lowercase();
    let words = s
        .split_whitespace()
        .filter(|w| !matches!(*w, "please" | "can" | "could" | "you" | "yuno"))
        .collect::<Vec<_>>();
    if words.iter().any(|w| {
        matches!(
            *w,
            "no" | "not" | "never" | "don't" | "dont" | "and" | "or" | "except"
        )
    }) {
        return None;
    }
    let phrase = words.join(" ");
    if phrase.contains(|c: char| c.is_ascii_digit()) {
        for prefix in ["speed ", "set speed to ", "play at ", "speed to ", ""] {
            if let Some(n) = phrase.strip_prefix(prefix) {
                if prefix.is_empty() && !n.ends_with('x') {
                    continue;
                }
                if let Ok(rate) = n.trim_end_matches('x').trim().parse::<f32>() {
                    if (0.25..=2.).contains(&rate) {
                        return Some(format!("speed:{rate}"));
                    }
                }
            }
        }
        for (key, prefixes) in [
            (
                "forward",
                &[
                    "skip ",
                    "skip ahead ",
                    "forward ",
                    "go forward ",
                    "fast forward ",
                    "jump ahead ",
                ][..],
            ),
            (
                "back",
                &["go back ", "back ", "rewind ", "skip back ", "jump back "][..],
            ),
        ] {
            for prefix in prefixes {
                if let Some(n) = phrase.strip_prefix(prefix) {
                    let mut parts = n.split_whitespace();
                    let num = parts.next()?.trim_end_matches('s').parse::<u64>().ok();
                    let multiplier = match parts.next() {
                        Some("minutes" | "minute" | "min") => 60,
                        Some("seconds" | "second" | "sec") | None => 1,
                        _ => continue,
                    };
                    if parts.next().is_some() {
                        continue;
                    }
                    if let Some(amt) = num
                        .and_then(|n| n.checked_mul(multiplier))
                        .filter(|s| (1..=3600).contains(s))
                    {
                        return Some(format!("{key}:{}", amt * 1000));
                    }
                }
            }
        }
        return None;
    }
    if !phrase.chars().all(|c| c.is_ascii_alphabetic() || c == ' ') {
        return None;
    }
    let v = features(&phrase);
    let mut scores = model()
        .iter()
        .map(|(key, examples)| {
            let score = examples
                .iter()
                .map(|ex| {
                    ex.iter()
                        .map(|(w, x)| x * v.get(w).copied().unwrap_or(0.))
                        .sum::<f32>()
                })
                .fold(0., f32::max);
            (key, score)
        })
        .collect::<Vec<_>>();
    scores.sort_unstable_by(|a, b| b.1.total_cmp(&a.1));
    let (intent, top) = scores[0];
    (top >= 0.79 && top - scores[1].1 > 0.09).then(|| intent.to_string())
}

#[cfg(test)]
mod tests {
    use super::*;
    #[test]
    fn playback_commands() {
        for (q, a) in [
            ("Please pause!", "pause"),
            ("Turn on captions", "cc"),
            ("Could you turn off subtitles?", "no_cc"),
            ("go back 2 minutes", "back:120000"),
            ("skip ahead 30 seconds", "forward:30000"),
            ("2x", "speed:2"),
            ("speed 1.25", "speed:1.25"),
            ("skip sponsor", "skip"),
            ("raise the volume", "louder"),
            ("show chapters", "chapters"),
            ("play next video", "next"),
        ] {
            assert_eq!(classify(q).as_deref(), Some(a), "{q}");
        }
    }
    #[test]
    fn abstain() {
        for q in [
            "",
            "don't play",
            "play and pause",
            "send a text",
            "rewind 0",
            "forward 50000 minutes",
            "speed 3",
            "pause or resume",
            "reset my account",
        ] {
            assert_eq!(classify(q), None, "{q}");
        }
    }
}
