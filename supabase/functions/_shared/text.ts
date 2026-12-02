import { z } from "npm:zod@3";

// 앱이 글자를 다듬는 Kotlin trim()의 공백(Char.isWhitespace)이다.
// JavaScript의 trim()과 \s는 U+FEFF를 공백으로 보고 U+001C~U+001F를 보지 않아 앱과 다르므로 쓰지 않는다.
const WHITESPACE = "\\u0009-\\u000D\\u001C-\\u0020\\u00A0\\u1680\\u2000-\\u200A\\u2028\\u2029\\u202F\\u205F\\u3000";
const EDGE_WHITESPACE = new RegExp(`^[${WHITESPACE}]+|[${WHITESPACE}]+$`, "g");

export function trimText(value: string): string {
  return value.replace(EDGE_WHITESPACE, "");
}

export function trimmedString() {
  return z.string().transform(trimText);
}
