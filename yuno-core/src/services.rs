use serde_json::Value;
use sha2::{Digest, Sha256};
use std::collections::BTreeMap;

const CATEGORIES: &[&str] = &[
    "sponsor",
    "intro",
    "outro",
    "selfpromo",
    "interaction",
    "preview",
    "music_offtopic",
    "filler",
    "poi_highlight",
];
fn valid_id(id: &str) -> bool {
    id.len() == 11
        && id
            .bytes()
            .all(|c| c.is_ascii_alphanumeric() || c == b'_' || c == b'-')
}

// Port of Yuno/SponsorBlock.kt. Only the 16-bit hash prefix leaves the device.
pub fn url(input: &str) -> Option<String> {
    let mut fields = input.lines();
    let id = fields.next()?;
    if !valid_id(id) {
        return None;
    }
    let host = if fields.next()? == "alt" {
        "api.sponsor.ajay.app"
    } else {
        "sponsor.ajay.app"
    };
    let categories = fields
        .filter(|c| CATEGORIES.contains(c))
        .map(|s| format!("%22{s}%22"))
        .collect::<Vec<_>>();
    if categories.is_empty() {
        return None;
    }
    let hash = Sha256::digest(id.as_bytes());
    Some(format!(
        "https://{host}/api/skipSegments/{:02x}{:02x}?categories=%5B{}%5D&actionType=skip",
        hash[0],
        hash[1],
        categories.join("%2C")
    ))
}
pub fn segments(input: &str) -> Option<String> {
    let (id, body) = input.split_once('\n')?;
    if !valid_id(id) || body.len() > 4194304 {
        return None;
    }
    let data: Value = serde_json::from_str(body).ok()?;
    let target = data.as_array()?.iter().find(|item| item["videoID"] == id)?;
    let mut rows: Vec<_> = target["segments"]
        .as_array()?
        .iter()
        .filter_map(|s| {
            if s["actionType"] != "skip" {
                return None;
            }
            let category = s["category"].as_str()?;
            let start = (s["segment"][0].as_f64()? * 1000.).round();
            let end = (s["segment"][1].as_f64()? * 1000.).round();
            if !CATEGORIES.contains(&category)
                || start < 0.
                || end - start < 1000.
                || end > i32::MAX as f64
            {
                return None;
            }
            Some((start as i64, end as i64, category))
        })
        .collect();
    rows.sort_unstable();
    rows.dedup();
    Some(
        rows.iter()
            .map(|(a, b, c)| format!("{a},{b},{c}"))
            .collect::<Vec<_>>()
            .join("\n"),
    )
}

// VOD sprite sheets. Keep $M for lazy expansion by the image loader; never expand a full timeline.
pub fn storyboard(spec: &str) -> Option<String> {
    if spec.len() > 65536 {
        return None;
    }
    let mut parts = spec.split('|');
    let base = parts.next()?.replace('\\', "");
    let host = base.strip_prefix("https://")?.split('/').next()?;
    if !(host.ends_with(".ytimg.com") || host.ends_with(".googleusercontent.com")) {
        return None;
    }
    parts
        .enumerate()
        .filter_map(|(i, level)| {
            let fields = level.split('#').collect::<Vec<_>>();
            if fields.len() != 8 {
                return None;
            }
            let v = fields[..6]
                .iter()
                .map(|s| s.parse::<u32>())
                .collect::<Result<Vec<_>, _>>()
                .ok()?;
            let (w, h, n, col, row, ms) = (v[0], v[1], v[2], v[3], v[4], v[5]);
            if n > i32::MAX as u32
                || v.contains(&0)
                || w > 480
                || h > 480
                || col > 32
                || row > 32
                || col * w * row * h > 4_194_304
                || ms > 3_600_000
            {
                return None;
            }
            let mut url = base.replace("$L", &i.to_string()).replace("$N", fields[6]);
            if !fields[7].is_empty() {
                url.push(if url.contains('?') { '&' } else { '?' });
                url.push_str("sigh=");
                url.push_str(fields[7]);
            }
            if url.contains(['\r', '\n']) {
                return None;
            }
            Some((w, format!("{w},{h},{n},{col},{row},{ms}\n{url}")))
        })
        .max_by_key(|v| v.0)
        .map(|v| v.1)
}

fn tag(text: &str) -> String {
    text.split([' ', '.', '('])
        .next()
        .unwrap_or("")
        .trim()
        .to_ascii_lowercase()
        .replace('_', "-")
}

// Preserve a user's exact variant, then locale, then primary language. Missing dubs fall back to the original.
pub fn audio(input: &str) -> Option<String> {
    let mut fields = input.lines();
    let preference = fields.next()?.to_ascii_lowercase();
    let wanted = tag(&preference);
    fields
        .enumerate()
        .filter_map(|(i, raw)| {
            let label = raw.to_ascii_lowercase();
            let key = tag(&label);
            let original = label.contains("(original)");
            let exact = label == preference && !wanted.is_empty();
            let language = !wanted.is_empty() && key.split('-').next() == wanted.split('-').next();
            if !original && !language {
                return None;
            }
            Some((
                (
                    exact,
                    key == wanted,
                    language,
                    original,
                    std::cmp::Reverse(i),
                ),
                i,
            ))
        })
        .max_by_key(|r| r.0)
        .map(|r| r.1.to_string())
}

// A single batch across JNI for all renditions. Highest bitrate per height in descending order.
pub fn downloads(input: &str) -> Option<String> {
    let mut lines = input.lines();
    let adaptive = match lines.next()? {
        "adaptive" => true,
        "progressive" => false,
        _ => return None,
    };
    let mut rungs: BTreeMap<u32, (u64, usize)> = BTreeMap::new();
    for (index, row) in lines.enumerate() {
        let parts: Vec<_> = row.splitn(4, '\t').collect();
        if parts.len() != 4 {
            continue;
        }
        let mime = parts[3].to_ascii_lowercase();
        if !mime.starts_with("video/mp4")
            || (adaptive && (parts[2] == "1" || !mime.contains("avc1")))
        {
            continue;
        }
        let Ok(height) = parts[0].parse::<u32>() else {
            continue;
        };
        if height == 0 {
            continue;
        }
        let bitrate = parts[1].parse::<u64>().unwrap_or_default();
        let best = rungs.entry(height).or_insert((bitrate, index));
        if bitrate > best.0 {
            *best = (bitrate, index);
        }
    }
    Some(
        rungs
            .values()
            .rev()
            .map(|r| r.1.to_string())
            .collect::<Vec<_>>()
            .join(","),
    )
}

#[cfg(test)]
mod tests {
    use super::*;
    #[test]
    fn privacy() {
        let a = url("dQw4w9WgXcQ\nnormal\nsponsor\n&x=foo").unwrap();
        assert!(!a.contains("dQw4"));
        assert!(a.contains("/5f6b?"));
        assert!(!a.contains("foo"));
        assert!(url("../\nalt\nsponsor").is_none());
    }
    #[test]
    fn filters_prefix_collisions_and_invalid_ranges() {
        let input = r#"abcdefghijk
[{"videoID":"other","segments":[{"actionType":"skip","segment":[0,2],"category":"sponsor"}]},{"videoID":"abcdefghijk","segments":[{"actionType":"skip","segment":[10,15],"category":"sponsor"},{"actionType":"mute","segment":[1,10],"category":"intro"},{"actionType":"skip","segment":[1.2,7],"category":"intro"},{"actionType":"skip","segment":[15,5],"category":"sponsor"}]}]"#;
        assert_eq!(
            segments(input).unwrap(),
            "1200,7000,intro\n10000,15000,sponsor"
        );
        assert!(segments("abcdefghijk\n[").is_none());
    }
    #[test]
    fn sheet_selection() {
        assert_eq!(storyboard("https://i.ytimg.com/sb/a/L$L/$N.jpg?rs=x|48#27#100#10#10#0#default#aa|160#90#101#5#5#2000#M$M#sig").unwrap(),"160,90,101,5,5,2000\nhttps://i.ytimg.com/sb/a/L1/M$M.jpg?rs=x&sigh=sig");
        assert!(storyboard("https://evil.invalid/|1#1#1#1#1#1#M$M#aa").is_none());
        assert!(storyboard("https://i.ytimg.com/|999999#1#1#1#1#1#M$M#aa").is_none());
    }
    #[test]
    fn dubs() {
        assert_eq!(
            audio("en-US\nben\nfr (original)\nen (dubbed-auto)").unwrap(),
            "2"
        );
        assert_eq!(
            audio("zh-HK\nzh-CN\nzh-HK (dubbed)\nfr (original)").unwrap(),
            "1"
        );
        assert_eq!(audio("en\nben\nes (original)").unwrap(), "1");
        assert!(audio("en\nben").is_none());
    }
    #[test]
    fn quality_ladder() {
        let items="adaptive\n720\t25\t0\tvideo/mp4 avc1\n720\t29\t0\tvideo/mp4 avc1\n1080\t30\t0\tvideo/mp4 avc1\n2160\t99\t0\tvideo/webm vp9\n1440\t44\t1\tvideo/mp4 avc1";
        assert_eq!(downloads(items).unwrap(), "2,1");
    }
}
