// Minimal ZIP writer/reader, no dependencies.
// - New files are stored uncompressed (models and images are compressed already).
// - Entries of an existing ZIP (e.g. Sketchfab's glTF archive) are copied as-is,
//   compressed bytes and CRC included, so nothing has to be inflated in the browser.
// Classic script (works from file://); exposes globalThis.Zip.
(function () {
  'use strict';

  const CRC_TABLE = (() => {
    const t = new Uint32Array(256);
    for (let n = 0; n < 256; n++) {
      let c = n;
      for (let k = 0; k < 8; k++) c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1;
      t[n] = c >>> 0;
    }
    return t;
  })();

  function crc32(bytes) {
    let c = 0xffffffff;
    for (let i = 0; i < bytes.length; i++) c = CRC_TABLE[(c ^ bytes[i]) & 0xff] ^ (c >>> 8);
    return (c ^ 0xffffffff) >>> 0;
  }

  function dosDateTime(d) {
    const time = (d.getHours() << 11) | (d.getMinutes() << 5) | (d.getSeconds() >> 1);
    const date = ((Math.max(d.getFullYear(), 1980) - 1980) << 9) | ((d.getMonth() + 1) << 5) | d.getDate();
    return { time, date };
  }

  // Path inside a ZIP that can never escape its folder: no "..", ".", empty or absolute parts.
  function safePath(name) {
    const parts = String(name).replace(/\\/g, '/').split('/')
      .filter(p => p.trim() && p !== '.' && p !== '..')
      .map(p => p.replace(/[:*?"<>|\u0000-\u001f]/g, '_'));
    return parts.length ? parts.join('/') : null;
  }

  class ZipWriter {
    constructor(now = new Date()) {
      this.parts = [];      // Uint8Array chunks of the file being built
      this.central = [];    // central directory records
      this.offset = 0;
      this.names = new Set();
      this.stamp = dosDateTime(now);
    }

    // "a/b.txt" -> "a/b (2).txt" if the name is taken (case-insensitive)
    unique(name) {
      let candidate = name, n = 2;
      const slash = name.lastIndexOf('/');
      const dot = name.lastIndexOf('.');
      const hasExt = dot > slash + 1;
      while (this.names.has(candidate.toLowerCase())) {
        candidate = hasExt ? `${name.slice(0, dot)} (${n})${name.slice(dot)}` : `${name} (${n})`;
        n++;
      }
      this.names.add(candidate.toLowerCase());
      return candidate;
    }

    _push(u8) { this.parts.push(u8); this.offset += u8.length; }

    _entry({ name, method, crc, compSize, size, data, time, date }) {
      const safe = safePath(name);
      if (!safe) return null;
      if (compSize > 0xfffffffe || size > 0xfffffffe || this.offset > 0xfffffffe) {
        throw new Error('ZIP is larger than 4 GB, which this exporter does not support.');
      }
      const finalName = this.unique(safe);
      const nameBytes = new TextEncoder().encode(finalName);
      const flags = 0x0800; // UTF-8 names
      const t = time ?? this.stamp.time, d = date ?? this.stamp.date;

      const local = new DataView(new ArrayBuffer(30));
      local.setUint32(0, 0x04034b50, true);
      local.setUint16(4, 20, true);
      local.setUint16(6, flags, true);
      local.setUint16(8, method, true);
      local.setUint16(10, t, true);
      local.setUint16(12, d, true);
      local.setUint32(14, crc, true);
      local.setUint32(18, compSize, true);
      local.setUint32(22, size, true);
      local.setUint16(26, nameBytes.length, true);
      local.setUint16(28, 0, true);

      const headerOffset = this.offset;
      this._push(new Uint8Array(local.buffer));
      this._push(nameBytes);
      this._push(data);

      const c = new DataView(new ArrayBuffer(46));
      c.setUint32(0, 0x02014b50, true);
      c.setUint16(4, 20, true);
      c.setUint16(6, 20, true);
      c.setUint16(8, flags, true);
      c.setUint16(10, method, true);
      c.setUint16(12, t, true);
      c.setUint16(14, d, true);
      c.setUint32(16, crc, true);
      c.setUint32(20, compSize, true);
      c.setUint32(24, size, true);
      c.setUint16(28, nameBytes.length, true);
      c.setUint32(42, headerOffset, true);
      this.central.push(new Uint8Array(c.buffer), nameBytes);
      return finalName;
    }

    /** Adds a file stored uncompressed. data: Uint8Array | ArrayBuffer | string */
    addFile(name, data) {
      const bytes = typeof data === 'string' ? new TextEncoder().encode(data)
        : data instanceof Uint8Array ? data : new Uint8Array(data);
      return this._entry({ name, method: 0, crc: crc32(bytes), compSize: bytes.length, size: bytes.length, data: bytes });
    }

    /** Copies every file entry of another ZIP (from readZip) without recompressing. */
    addEntriesFrom(entries, prefix = '') {
      for (const e of entries) {
        if (e.isDirectory) continue;
        this._entry({ ...e, name: prefix + e.name, data: e.raw });
      }
    }

    /** Returns the finished archive as a Blob. */
    finish() {
      const cdOffset = this.offset;
      let cdSize = 0;
      for (const p of this.central) cdSize += p.length;
      const count = this.central.length / 2;
      if (count > 0xffff) throw new Error('Too many files for a ZIP without ZIP64.');
      const end = new DataView(new ArrayBuffer(22));
      end.setUint32(0, 0x06054b50, true);
      end.setUint16(8, count, true);
      end.setUint16(10, count, true);
      end.setUint32(12, cdSize, true);
      end.setUint32(16, cdOffset, true);
      return new Blob([...this.parts, ...this.central, new Uint8Array(end.buffer)], { type: 'application/zip' });
    }
  }

  function isZip(buffer) {
    const b = new Uint8Array(buffer, 0, Math.min(4, buffer.byteLength));
    return b.length === 4 && b[0] === 0x50 && b[1] === 0x4b && b[2] === 0x03 && b[3] === 0x04;
  }

  /**
   * Reads the central directory of a ZIP. Returns entries with their raw (still
   * compressed) bytes, or null if the archive can't be copied (ZIP64, encrypted, damaged).
   */
  function readZip(buffer) {
    const v = new DataView(buffer);
    const u8 = new Uint8Array(buffer);
    let eocd = -1;
    for (let i = buffer.byteLength - 22; i >= Math.max(0, buffer.byteLength - 22 - 0xffff); i--) {
      if (v.getUint32(i, true) === 0x06054b50) { eocd = i; break; }
    }
    if (eocd < 0) return null;
    const count = v.getUint16(eocd + 10, true);
    let p = v.getUint32(eocd + 16, true);
    if (count === 0xffff || p === 0xffffffff) return null; // ZIP64
    const decoder = new TextDecoder();
    const entries = [];
    for (let i = 0; i < count; i++) {
      if (p + 46 > buffer.byteLength || v.getUint32(p, true) !== 0x02014b50) return null;
      const flags = v.getUint16(p + 8, true);
      const method = v.getUint16(p + 10, true);
      const time = v.getUint16(p + 12, true);
      const date = v.getUint16(p + 14, true);
      const crc = v.getUint32(p + 16, true);
      const compSize = v.getUint32(p + 20, true);
      const size = v.getUint32(p + 24, true);
      const nameLen = v.getUint16(p + 28, true);
      const extraLen = v.getUint16(p + 30, true);
      const commentLen = v.getUint16(p + 32, true);
      const localOffset = v.getUint32(p + 42, true);
      const name = decoder.decode(u8.subarray(p + 46, p + 46 + nameLen));
      p += 46 + nameLen + extraLen + commentLen;

      if (flags & 1) return null; // encrypted
      if (compSize === 0xffffffff || size === 0xffffffff || localOffset === 0xffffffff) return null;
      if (v.getUint32(localOffset, true) !== 0x04034b50) return null;
      const dataStart = localOffset + 30 + v.getUint16(localOffset + 26, true) + v.getUint16(localOffset + 28, true);
      if (dataStart + compSize > buffer.byteLength) return null;
      entries.push({
        name, method, crc, compSize, size, time, date,
        isDirectory: name.endsWith('/'),
        raw: u8.subarray(dataStart, dataStart + compSize),
      });
    }
    return entries;
  }

  globalThis.Zip = { ZipWriter, readZip, isZip, crc32, safePath };
})();
