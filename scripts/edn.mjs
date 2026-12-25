// Zero-dependency EDN subset parser/serializer for CV data interchange.
// Handles maps (including #:ns{}), vectors, lists, sets, keywords, strings,
// integers, floats, booleans, nil, commas as whitespace, and ; comments.

function skipWs(src, i) {
  while (i < src.length) {
    const ch = src[i];
    if (ch === " " || ch === "\t" || ch === "\n" || ch === "\r" || ch === ",") {
      i += 1;
    } else if (ch === ";") {
      while (i < src.length && src[i] !== "\n") i += 1;
    } else {
      break;
    }
  }
  return i;
}

function parseString(src, i) {
  let out = "";
  i += 1; // skip opening "
  while (i < src.length && src[i] !== '"') {
    if (src[i] === "\\") {
      const next = src[i + 1];
      if (next === "n") out += "\n";
      else if (next === "r") out += "\r";
      else if (next === "t") out += "\t";
      else if (next === '"') out += '"';
      else if (next === "\\") out += "\\";
      else if (next === "u") {
        out += String.fromCharCode(parseInt(src.slice(i + 2, i + 6), 16));
        i += 4;
      } else out += next;
      i += 2;
    } else {
      out += src[i];
      i += 1;
    }
  }
  if (src[i] !== '"') throw new Error("Unterminated EDN string");
  return [out, i + 1];
}

function parseToken(src, i) {
  const start = i;
  while (i < src.length && !/[\s,()[\]{}"`;]/.test(src[i])) i += 1;
  return [src.slice(start, i), i];
}

function applyNs(key, ns) {
  if (!ns || typeof key !== "string" || key.includes("/")) return key;
  return `${ns}/${key}`;
}

function parseMap(src, i, ns = null) {
  const obj = {};
  i += 1; // skip {
  while (true) {
    i = skipWs(src, i);
    if (i >= src.length) throw new Error("Unterminated EDN map");
    if (src[i] === "}") return [obj, i + 1];
    let key;
    [key, i] = parseValue(src, i);
    let val;
    [val, i] = parseValue(src, i);
    obj[applyNs(key, ns)] = val;
  }
}

function parseSeq(src, i, closeChar) {
  const arr = [];
  i += 1;
  while (true) {
    i = skipWs(src, i);
    if (i >= src.length) throw new Error(`Unterminated EDN sequence (${closeChar})`);
    if (src[i] === closeChar) return [arr, i + 1];
    let val;
    [val, i] = parseValue(src, i);
    arr.push(val);
  }
}

function parseValue(src, i) {
  i = skipWs(src, i);
  const ch = src[i];
  if (ch === '"') return parseString(src, i);
  if (ch === "{") return parseMap(src, i);
  if (ch === "[") return parseSeq(src, i, "]");
  if (ch === "(") return parseSeq(src, i, ")");
  if (ch === "#") {
    if (src[i + 1] === "{") return parseSeq(src, i + 1, "}");
    if (src[i + 1] === ":") {
      const [ns, next] = parseToken(src, i + 2);
      const mapStart = skipWs(src, next);
      if (src[mapStart] !== "{") throw new Error(`Expected map after #:${ns}`);
      return parseMap(src, mapStart, ns);
    }
    throw new Error(`Unsupported EDN reader macro at index ${i}`);
  }
  const [tok, next] = parseToken(src, i);
  if (!tok) throw new Error(`Unexpected EDN character '${ch}' at index ${i}`);
  if (tok === "nil") return [null, next];
  if (tok === "true") return [true, next];
  if (tok === "false") return [false, next];
  if (tok.startsWith(":")) return [tok.slice(1), next];
  if (/^-?\d+(\.\d+)?([eE][+-]?\d+)?$/.test(tok)) return [Number(tok), next];
  return [tok, next];
}

export function parseEdn(src) {
  const [val, next] = parseValue(String(src), 0);
  const end = skipWs(String(src), next);
  if (end < String(src).length) {
    throw new Error(`Trailing content in EDN at index ${end}`);
  }
  return val;
}

const STRING_KEY_PARENTS = new Set(["companies", "entries"]);

function isSafeKeyword(k) {
  if (/^[0-9a-f]{32,}$/.test(k) || /\s/.test(k)) return false;
  return /^[a-zA-Z0-9*+!_?\-./]+$/.test(k);
}

function formatKey(k, parentKey) {
  if (STRING_KEY_PARENTS.has(parentKey) || !isSafeKeyword(k)) {
    return JSON.stringify(k);
  }
  return `:${k}`;
}

export function toEdn(value, indent = 0, parentKey = null) {
  if (value === null || value === undefined) return "nil";
  if (typeof value === "boolean") return value ? "true" : "false";
  if (typeof value === "number") return Number.isFinite(value) ? String(value) : "nil";
  if (typeof value === "string") return JSON.stringify(value);
  const pad = " ".repeat(indent);
  const inner = " ".repeat(indent + 1);
  if (Array.isArray(value)) {
    if (value.length === 0) return "[]";
    const scalar = value.every((v) => v === null || typeof v !== "object");
    if (scalar && value.length <= 16) {
      return `[${value.map((v) => toEdn(v, indent + 1, parentKey)).join(" ")}]`;
    }
    return `[\n${value.map((v) => `${inner}${toEdn(v, indent + 1, parentKey)}`).join("\n")}\n${pad}]`;
  }
  const entries = Object.entries(value);
  if (entries.length === 0) return "{}";
  const body = entries
    .map(([k, v]) => `${inner}${formatKey(k, parentKey)} ${toEdn(v, indent + 1, k)}`)
    .join("\n");
  return `{\n${body}\n${pad}}`;
}
