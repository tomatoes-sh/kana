import fs from 'node:fs';
import path from 'node:path';
import zlib from 'node:zlib';
import {
  HIRAGANA_CHARS,
  KATAKANA_CHARS,
  CONFUSION_CLUSTERS,
  PATH_UNITS,
  PATH_SECTIONS,
  UNIT_META_BY_ID,
  VERIFIED_KANA_WORDS,
} from '../../kana/src/data/kanaCatalog.ts';
import {
  ALL_KANJI,
  ALL_GRAMMAR,
  ALL_JLPT_VOCAB,
  ALL_JLPT_PASSAGES,
  JLPT_UNITS,
  JLPT_TRACKS,
} from '../../kana/src/data/jlptCurriculum.ts';
import { ANIMAL_CAST } from '../../kana/src/data/animalCast.ts';

const root = path.resolve('c:/Users/gpart/Downloads/antigravity');
const srcKana = path.join(root, 'kana');
const dstApp = path.join(root, 'kana-app');
const outDir = path.join(dstApp, 'app/src/main/assets/curriculum');
fs.mkdirSync(outDir, { recursive: true });

function scrubCopy(obj) {
  if (typeof obj === 'string') {
    return obj
      .replace(/\s*[—–]\s*/g, ', ')
      .replace(/\s+--\s+/g, ', ')
      .replace(/—|–/g, '-');
  }
  if (Array.isArray(obj)) return obj.map(scrubCopy);
  if (obj && typeof obj === 'object') {
    const out = {};
    for (const [k, v] of Object.entries(obj)) {
      if (v !== undefined) out[k] = scrubCopy(v);
    }
    return out;
  }
  return obj;
}

const kanaCatalog = scrubCopy({
  hiragana: HIRAGANA_CHARS,
  katakana: KATAKANA_CHARS,
  clusters: CONFUSION_CLUSTERS,
  pathSections: PATH_SECTIONS,
  pathUnits: PATH_UNITS,
  unitMeta: Object.values(UNIT_META_BY_ID),
  words: VERIFIED_KANA_WORDS,
});

const jlptCurriculum = scrubCopy({
  tracks: JLPT_TRACKS,
  units: JLPT_UNITS,
  kanji: ALL_KANJI,
  grammar: ALL_GRAMMAR,
  vocab: ALL_JLPT_VOCAB.map(({ imageFilename, ...rest }) => rest),
  passages: ALL_JLPT_PASSAGES,
});

const companions = scrubCopy(ANIMAL_CAST);

fs.writeFileSync(path.join(outDir, 'kana_catalog.json'), JSON.stringify(kanaCatalog));
fs.writeFileSync(path.join(outDir, 'jlpt_curriculum.json'), JSON.stringify(jlptCurriculum));
fs.writeFileSync(path.join(outDir, 'companions.json'), JSON.stringify(companions));

const coreRaw = JSON.parse(
  fs.readFileSync(path.join(srcKana, 'public/decks/core2k6k.json'), 'utf8'),
);
const coreClean = coreRaw.map((c) => ({
  id: c.id,
  v: c.v,
  c: c.c,
  k: c.k,
  f: c.f,
  ka: c.ka,
  en: scrubCopy(c.en),
  va: c.va || '',
  pos: c.pos || 'Noun',
  ex: c.ex || '',
  rd: c.rd || '',
  sk: c.sk || '',
  se: scrubCopy(c.se || ''),
  sa: c.sa || '',
  nt: c.nt || '',
}));
const coreGz = zlib.gzipSync(Buffer.from(JSON.stringify(coreClean), 'utf8'), { level: 9 });
fs.writeFileSync(path.join(outDir, 'core2k6k.json.gz'), coreGz);

for (const fname of ['kana_catalog.json', 'jlpt_curriculum.json', 'companions.json']) {
  const txt = fs.readFileSync(path.join(outDir, fname), 'utf8');
  if (/[—–]/.test(txt)) {
    throw new Error(`Em/en dash leaked in ${fname}`);
  }
}

console.log(
  JSON.stringify(
    {
      hiragana: kanaCatalog.hiragana.length,
      katakana: kanaCatalog.katakana.length,
      clusters: kanaCatalog.clusters.length,
      kanaUnits: kanaCatalog.pathUnits.length,
      kanaWords: kanaCatalog.words.length,
      jlptUnits: jlptCurriculum.units.length,
      kanji: jlptCurriculum.kanji.length,
      grammar: jlptCurriculum.grammar.length,
      vocab: jlptCurriculum.vocab.length,
      passages: jlptCurriculum.passages.length,
      companions: companions.length,
      core2k6k: coreClean.length,
      coreGzKb: Math.round(coreGz.length / 1024),
    },
    null,
    2,
  ),
);
