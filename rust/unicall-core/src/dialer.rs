//! High-speed T9 matching, phone normalization, display formatting, and call duration formatting.

pub fn normalize_phone(raw: &str) -> String {
    let mut out = String::with_capacity(raw.len());
    for (i, ch) in raw.chars().enumerate() {
        if ch.is_ascii_digit() || (ch == '+' && i == 0) || ch == '*' || ch == '#' {
            out.push(ch);
        }
    }
    out
}

pub fn name_to_t9(name: &str) -> String {
    let mut out = String::with_capacity(name.len());
    for ch in name.chars() {
        let lower = ch.to_ascii_lowercase();
        let mapped = match lower {
            'a' | 'b' | 'c' => '2',
            'd' | 'e' | 'f' => '3',
            'g' | 'h' | 'i' => '4',
            'j' | 'k' | 'l' => '5',
            'm' | 'n' | 'o' => '6',
            'p' | 'q' | 'r' | 's' => '7',
            't' | 'u' | 'v' => '8',
            'w' | 'x' | 'y' | 'z' => '9',
            '0'..='9' => lower,
            ' ' => ' ',
            _ => continue,
        };
        out.push(mapped);
    }
    out
}

/// Scores a contact against a text OR numeric T9 query. Returns `-1` when no match.
pub fn score_contact_match(name: &str, number: &str, query: &str) -> i32 {
    let q = query.trim().to_ascii_lowercase();
    if q.is_empty() {
        return 0;
    }
    let norm_num = normalize_phone(number);
    let norm_q = normalize_phone(&q);

    // Direct phone number match
    if !norm_q.is_empty() && norm_q.len() == q.len() {
        if norm_num.starts_with(&norm_q) {
            return 950;
        }
        if norm_num.contains(&norm_q) {
            return 850;
        }
        // T9 match against name
        let t9 = name_to_t9(name).replace(' ', "");
        if t9.starts_with(&norm_q) {
            return 780;
        }
        if t9.contains(&norm_q) {
            return 620;
        }
        // Word-start T9 match
        let t9_full = name_to_t9(name);
        for word in t9_full.split(' ') {
            if word.starts_with(&norm_q) {
                return 740;
            }
        }
        return -1;
    }

    // Textual match against name or number
    let ln = name.to_ascii_lowercase();
    if ln == q {
        return 1000;
    }
    if ln.starts_with(&q) {
        return 820;
    }
    if let Some(idx) = ln.find(&q) {
        return 600 - (idx as i32 * 4);
    }
    if norm_num.contains(&q) {
        return 450;
    }
    -1
}

pub fn format_phone_display(raw: &str) -> String {
    let norm = normalize_phone(raw);
    let len = norm.len();
    if len == 10 && norm.chars().all(|c| c.is_ascii_digit()) {
        return format!("{} {} {}", &norm[0..3], &norm[3..6], &norm[6..10]);
    }
    if len == 13 && norm.starts_with("+91") {
        return format!("{} {} {}", &norm[0..3], &norm[3..8], &norm[8..13]);
    }
    if len == 12 && norm.starts_with("+1") {
        return format!("{} ({}) {}-{}", &norm[0..2], &norm[2..5], &norm[5..8], &norm[8..12]);
    }
    if raw.trim().is_empty() {
        norm
    } else {
        raw.trim().to_string()
    }
}

pub fn format_call_duration(seconds: i64) -> String {
    let s = seconds.max(0);
    let h = s / 3600;
    let m = (s % 3600) / 60;
    let rem = s % 60;
    if h > 0 {
        format!("{h}:{m:02}:{rem:02}")
    } else {
        format!("{m:02}:{rem:02}")
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn t9_matches_contact_name() {
        assert_eq!(name_to_t9("Smarak"), "762725");
        assert!(score_contact_match("Smarak Das", "+919876543210", "7627") > 0);
        assert!(score_contact_match("Smarak Das", "+919876543210", "9876") > 0);
        assert_eq!(score_contact_match("Smarak Das", "+919876543210", "111"), -1);
    }

    #[test]
    fn formats_phone_and_duration() {
        assert_eq!(format_phone_display("9876543210"), "987 654 3210");
        assert_eq!(format_call_duration(65), "01:05");
        assert_eq!(format_call_duration(3665), "1:01:05");
    }
}
