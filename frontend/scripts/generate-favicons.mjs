/**
 * Favicon generator — Project Kanban brand mark.
 *
 * Recreates the app logo (indigo -> violet gradient rounded square with three
 * white kanban bars) as:
 *   public/favicon.svg          (crisp vector, modern browsers)
 *   public/favicon-16.png       (16x16 raster)
 *   public/favicon-32.png       (32x32 raster)
 *   public/favicon.ico          (ICO container with 16+32 PNG entries)
 *
 * Pure Node (no image libraries): rasterizes with 4x4 supersampling and
 * encodes PNG via zlib + ICO manually.
 *
 * Usage:  node scripts/generate-favicons.mjs   (from the frontend/ folder)
 */
import { deflateSync } from 'node:zlib'
import { mkdirSync, writeFileSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'

const OUT_DIR = join(dirname(fileURLToPath(import.meta.url)), '..', 'public')

// ---------------- PNG encoding ----------------
const CRC_TABLE = (() => {
  const t = new Int32Array(256)
  for (let n = 0; n < 256; n++) {
    let c = n
    for (let k = 0; k < 8; k++) c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1
    t[n] = c
  }
  return t
})()

function crc32(buf) {
  let c = 0xffffffff
  for (let i = 0; i < buf.length; i++) c = CRC_TABLE[(c ^ buf[i]) & 0xff] ^ (c >>> 8)
  return (c ^ 0xffffffff) >>> 0
}

function chunk(type, data) {
  const len = Buffer.alloc(4)
  len.writeUInt32BE(data.length)
  const typeBuf = Buffer.from(type, 'ascii')
  const crc = Buffer.alloc(4)
  crc.writeUInt32BE(crc32(Buffer.concat([typeBuf, data])))
  return Buffer.concat([len, typeBuf, data, crc])
}

function encodePng(width, height, rgba) {
  const sig = Buffer.from([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a])
  const ihdr = Buffer.alloc(13)
  ihdr.writeUInt32BE(width, 0)
  ihdr.writeUInt32BE(height, 4)
  ihdr[8] = 8 // bit depth
  ihdr[9] = 6 // color type RGBA
  const stride = width * 4
  const raw = Buffer.alloc((stride + 1) * height)
  for (let y = 0; y < height; y++) {
    raw[y * (stride + 1)] = 0 // filter: none
    rgba.copy(raw, y * (stride + 1) + 1, y * stride, (y + 1) * stride)
  }
  return Buffer.concat([
    sig,
    chunk('IHDR', ihdr),
    chunk('IDAT', deflateSync(raw, { level: 9 })),
    chunk('IEND', Buffer.alloc(0))
  ])
}

// ---------------- logo rasterization ----------------
const GRADIENT_FROM = [0x63, 0x66, 0xf1] // #6366F1
const GRADIENT_TO = [0x8b, 0x5c, 0xf6] // #8B5CF6

/** Signed distance to a rounded rectangle (negative inside). */
function roundedRectSDF(px, py, x0, y0, x1, y1, r) {
  const cx = Math.max(x0 + r, Math.min(px, x1 - r))
  const cy = Math.max(y0 + r, Math.min(py, y1 - r))
  return Math.hypot(px - cx, py - cy) - r
}

function sample(x, y, size) {
  const bgRadius = 0.28 * size // matches the 9px radius at 32
  if (roundedRectSDF(x, y, 0, 0, size, size, bgRadius) > 0.5) return null

  const t = Math.min(1, (x + y) / (2 * size))
  const r = GRADIENT_FROM[0] + (GRADIENT_TO[0] - GRADIENT_FROM[0]) * t
  const g = GRADIENT_FROM[1] + (GRADIENT_TO[1] - GRADIENT_FROM[1]) * t
  const b = GRADIENT_FROM[2] + (GRADIENT_TO[2] - GRADIENT_FROM[2]) * t

  const barW = 0.11 * size
  const y0 = 0.31 * size
  const y1 = 0.69 * size
  for (const cx of [0.2, 0.4, 0.6]) {
    const x0 = cx * size - barW / 2
    if (roundedRectSDF(x, y, x0, y0, x0 + barW, y1, barW / 2) <= 0.5) {
      return [255, 255, 255] // white bar
    }
  }
  return [r, g, b]
}

function rasterize(size) {
  const ss = 4 // 4x4 supersampling
  const rgba = Buffer.alloc(size * size * 4)
  for (let y = 0; y < size; y++) {
    for (let x = 0; x < size; x++) {
      let r = 0, g = 0, b = 0, a = 0
      for (let sy = 0; sy < ss; sy++) {
        for (let sx = 0; sx < ss; sx++) {
          const px = x + (sx + 0.5) / ss
          const py = y + (sy + 0.5) / ss
          const c = sample(px, py, size)
          if (!c) continue
          r += c[0]; g += c[1]; b += c[2]; a++
        }
      }
      const idx = (y * size + x) * 4
      const n = ss * ss
      const alpha = Math.round((a / n) * 255)
      if (alpha > 0) {
        rgba[idx] = Math.round(r / a)
        rgba[idx + 1] = Math.round(g / a)
        rgba[idx + 2] = Math.round(b / a)
      }
      rgba[idx + 3] = alpha
    }
  }
  return rgba
}

// ---------------- ICO container (PNG-compressed entries) ----------------
function encodeIco(entries) {
  // entries: [{ size, png }]
  const header = Buffer.alloc(6)
  header.writeUInt16LE(0, 0) // reserved
  header.writeUInt16LE(1, 2) // type: icon
  header.writeUInt16LE(entries.length, 4)

  const dir = Buffer.alloc(16 * entries.length)
  let offset = 6 + dir.length
  const blobs = []
  entries.forEach(({ size, png }, i) => {
    const e = i * 16
    dir[e] = size // width (16/32 fit in one byte)
    dir[e + 1] = size // height
    dir[e + 2] = 0 // palette
    dir[e + 3] = 0 // reserved
    dir.writeUInt16LE(1, e + 4) // planes
    dir.writeUInt16LE(32, e + 6) // bpp
    dir.writeUInt32LE(png.length, e + 8)
    dir.writeUInt32LE(offset, e + 12)
    offset += png.length
    blobs.push(png)
  })
  return Buffer.concat([header, dir, ...blobs])
}

// ---------------- SVG ----------------
const svg = `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 32 32">
  <defs>
    <linearGradient id="g" x1="0" y1="0" x2="32" y2="32" gradientUnits="userSpaceOnUse">
      <stop offset="0" stop-color="#6366F1"/>
      <stop offset="1" stop-color="#8B5CF6"/>
    </linearGradient>
  </defs>
  <rect width="32" height="32" rx="9" fill="url(#g)"/>
  <rect x="4.64" y="9.92" width="3.52" height="12.16" rx="1.76" fill="#FFFFFF"/>
  <rect x="11.04" y="9.92" width="3.52" height="12.16" rx="1.76" fill="#FFFFFF"/>
  <rect x="17.44" y="9.92" width="3.52" height="12.16" rx="1.76" fill="#FFFFFF"/>
</svg>
`

// ---------------- generate ----------------
mkdirSync(OUT_DIR, { recursive: true })

const png16 = encodePng(16, 16, rasterize(16))
const png32 = encodePng(32, 32, rasterize(32))
const ico = encodeIco([
  { size: 16, png: png16 },
  { size: 32, png: png32 }
])

writeFileSync(join(OUT_DIR, 'favicon.svg'), svg)
writeFileSync(join(OUT_DIR, 'favicon-16.png'), png16)
writeFileSync(join(OUT_DIR, 'favicon-32.png'), png32)
writeFileSync(join(OUT_DIR, 'favicon.ico'), ico)

console.log('Generated:')
console.log('  public/favicon.svg     ', svg.length, 'bytes')
console.log('  public/favicon-16.png  ', png16.length, 'bytes')
console.log('  public/favicon-32.png  ', png32.length, 'bytes')
console.log('  public/favicon.ico     ', ico.length, 'bytes (16+32 PNG entries)')
